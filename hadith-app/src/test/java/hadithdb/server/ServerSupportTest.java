package hadithdb.server;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.Properties;

import org.junit.jupiter.api.Test;

import hadithdb.bll.ValidationException;
import hadithdb.dto.FailureCode;
import hadithdb.dto.FailureDTO;
import hadithdb.exception.ConfigurationException;
import hadithdb.exception.ConstraintViolationException;
import hadithdb.exception.DataAccessException;
import hadithdb.exception.LinksChangedException;
import hadithdb.exception.RecordNotFoundException;

/** WP-02: server configuration, failure translation, the expiring store and record locks. */
class ServerSupportTest {

    private static Properties props(String... pairs) {
        Properties p = new Properties();
        for (int i = 0; i < pairs.length; i += 2) {
            p.setProperty(pairs[i], pairs[i + 1]);
        }
        return p;
    }

    // ---------------------------------------------------------------- ServerConfig

    @Test
    void configHasSensibleDefaults() {
        ServerConfig config = ServerConfig.from(new Properties(), new Properties());
        assertEquals(1099, config.getRegistryPort());
        assertEquals("HadithService", config.getServiceName());
        assertNull(config.getServerHost());
        assertEquals(0, config.getObjectPort());
    }

    @Test
    void configReadsTheFileAndCommandLineOverridesWin() {
        Properties file = props(ServerConfig.REGISTRY_PORT, "2099", ServerConfig.SERVICE_NAME, "Hadith",
                ServerConfig.SERVER_HOST, "192.168.1.20", ServerConfig.OBJECT_PORT, "2100");
        ServerConfig config = ServerConfig.from(file, props(ServerConfig.REGISTRY_PORT, "3099"));
        assertEquals(3099, config.getRegistryPort());
        assertEquals("Hadith", config.getServiceName());
        assertEquals("192.168.1.20", config.getServerHost());
        assertEquals(2100, config.getObjectPort());
    }

    @Test
    void configRejectsBadValuesWithAClearMessage() {
        ConfigurationException notANumber = assertThrows(ConfigurationException.class,
                () -> ServerConfig.from(props(ServerConfig.REGISTRY_PORT, "abc"), null));
        assertTrue(notANumber.getMessage().contains(ServerConfig.REGISTRY_PORT));
        assertThrows(ConfigurationException.class,
                () -> ServerConfig.from(props(ServerConfig.REGISTRY_PORT, "70000"), null));
        assertThrows(ConfigurationException.class,
                () -> ServerConfig.from(props(ServerConfig.REGISTRY_PORT, "0"), null));
        assertThrows(ConfigurationException.class,
                () -> ServerConfig.from(props(ServerConfig.SERVICE_NAME, "Hadith Service"), null));
    }

    @Test
    void configDescriptionHasNoDatabaseSettings() {
        String text = ServerConfig.from(new Properties(), new Properties()).toString();
        assertFalse(text.contains("password"));
        assertFalse(text.contains("jdbc"));
    }

    // ---------------------------------------------------------------- FailureTranslator

    private final FailureTranslator translator = new FailureTranslator();

    @Test
    void validationKeepsItsMessageAndField() {
        FailureDTO f = translator.toFailure(new ValidationException("Name", "Name is required."));
        assertEquals(FailureCode.VALIDATION_ERROR, f.getCode());
        assertEquals("Name", f.getField());
        assertEquals("Name is required.", f.getMessage());
    }

    @Test
    void notFoundNamesTheKindOfRecordInWords() {
        FailureDTO f = translator.toFailure(new RecordNotFoundException("GradeDefinition", 4));
        assertEquals(FailureCode.NOT_FOUND, f.getCode());
        assertTrue(f.getMessage().contains("grade definition"), f.getMessage());
    }

    @Test
    void businessFailuresMapToTheirCodes() {
        assertEquals(FailureCode.LINKS_CHANGED, translator.toFailure(new LinksChangedException()).getCode());
        assertEquals(FailureCode.BUSINESS_RULE_VIOLATION,
                translator.toFailure(new ConstraintViolationException(new RuntimeException("dup"))).getCode());
    }

    @Test
    void databaseAndUnexpectedFailuresNeverLeakDetails() {
        FailureDTO db = translator.toFailure(
                new DataAccessException("Access denied for user 'root'@'localhost' (SELECT * FROM hadith)", null));
        assertEquals(FailureCode.SERVER_ERROR, db.getCode());
        assertEquals(FailureTranslator.DATABASE_MESSAGE, db.getMessage());

        FailureDTO bug = translator.toFailure(new NullPointerException("at hadithdb.dal.HadithDAO.java:42"));
        assertEquals(FailureCode.SERVER_ERROR, bug.getCode());
        assertEquals(FailureTranslator.SERVER_MESSAGE, bug.getMessage());
    }

    @Test
    void translateWrapsTheFailureForTheClient() {
        assertEquals(FailureCode.SERVER_ERROR,
                translator.translate("test", new IllegalStateException()).getFailure().getCode());
    }

    @Test
    void readableSplitsCamelCase() {
        assertEquals("hadith narrator", FailureTranslator.readable("HadithNarrator"));
        assertEquals("record", FailureTranslator.readable(null));
    }

    // ---------------------------------------------------------------- ExpiringStore

    @Test
    void storeReturnsWhatWasPut() {
        ExpiringStore<String> store = new ExpiringStore<>(Duration.ofMinutes(1), 10,
                new StubServerBLL.MovableClock());
        String id = store.put("value");
        assertEquals("value", store.get(id));
        assertEquals("value", store.get(id), "get does not consume");
        assertNull(store.get(null));
        assertNull(store.get("unknown"));
    }

    @Test
    void takeWorksOnce() {
        ExpiringStore<String> store = new ExpiringStore<>(Duration.ofMinutes(1), 10,
                new StubServerBLL.MovableClock());
        String id = store.put("value");
        assertEquals("value", store.take(id));
        assertNull(store.take(id));
    }

    @Test
    void entriesExpire() {
        StubServerBLL.MovableClock clock = new StubServerBLL.MovableClock();
        ExpiringStore<String> store = new ExpiringStore<>(Duration.ofMinutes(1), 10, clock);
        String id = store.put("value");
        clock.advance(Duration.ofSeconds(59));
        assertEquals("value", store.get(id));
        clock.advance(Duration.ofSeconds(1));
        assertNull(store.get(id));
        assertEquals(0, store.size());
    }

    @Test
    void theOldestEntryIsDroppedAtCapacity() {
        ExpiringStore<String> store = new ExpiringStore<>(Duration.ofMinutes(1), 2,
                new StubServerBLL.MovableClock());
        String first = store.put("1");
        String second = store.put("2");
        String third = store.put("3");
        assertNull(store.get(first));
        assertEquals("2", store.get(second));
        assertEquals("3", store.get(third));
        assertEquals(2, store.size());
    }

    @Test
    void storeRejectsNonsenseLimits() {
        assertThrows(IllegalArgumentException.class,
                () -> new ExpiringStore<String>(Duration.ZERO, 1, new StubServerBLL.MovableClock()));
        assertThrows(IllegalArgumentException.class,
                () -> new ExpiringStore<String>(Duration.ofMinutes(1), 0, new StubServerBLL.MovableClock()));
    }

    // ---------------------------------------------------------------- RecordLocks

    @Test
    void theSameRecordAlwaysGetsTheSameLock() {
        RecordLocks locks = new RecordLocks();
        assertSame(locks.of("TOPIC", 7), locks.of("TOPIC", 7));
    }
}
