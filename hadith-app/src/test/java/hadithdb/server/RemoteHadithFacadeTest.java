package hadithdb.server;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import hadithdb.dto.ContractVersionDTO;
import hadithdb.dto.DeletionPreviewDTO;
import hadithdb.dto.DeletionTarget;
import hadithdb.dto.FailureCode;
import hadithdb.dto.FailureDTO;
import hadithdb.dto.HadithFilterCriteria;
import hadithdb.dto.HadithSummaryDTO;
import hadithdb.dto.SearchResultDTO;
import hadithdb.dto.TopicDTO;
import hadithdb.remote.RemoteBusinessException;

/** WP-02: the remote facade, called directly (no registry), over the real BLL and a stub DAL. */
class RemoteHadithFacadeTest {

    private StubServerDAL dal;
    private StubServerBLL business;
    private StubServerBLL.MovableClock clock;
    private RemoteHadithFacade facade;
    private ExecutorService pool;

    @BeforeEach
    void setUp() {
        dal = new StubServerDAL();
        business = new StubServerBLL(dal);
        clock = new StubServerBLL.MovableClock();
        facade = new RemoteHadithFacade(business, new FailureTranslator(), clock);
    }

    @AfterEach
    void tearDown() {
        if (pool != null) {
            pool.shutdownNow();
        }
    }

    private int storedTopic(String name) {
        return dal.insertTopic(new TopicDTO(0, name, "About " + name));
    }

    private static FailureDTO failureOf(Executable call) {
        RemoteBusinessException e = assertThrows(RemoteBusinessException.class, call::run);
        assertNotNull(e.getFailure());
        return e.getFailure();
    }

    @FunctionalInterface
    private interface Executable {
        void run() throws Exception;
    }

    // ---------------------------------------------------------------- delegation and mapping

    @Test
    void contractVersionIsTheSharedCurrentVersion() throws Exception {
        assertEquals(ContractVersionDTO.CURRENT_VERSION, facade.getContractVersion().getVersion());
    }

    @Test
    void createDelegatesToTheBusinessLayerAndReturnsTheNewId() throws Exception {
        int id = facade.createTopic(new TopicDTO(0, "Prayer", "Salah"));
        assertTrue(id > 0);
        assertEquals("Prayer", facade.getTopic(id).getName());
        assertEquals(1, facade.listTopics().size());
    }

    @Test
    void createRefusesARecordThatAlreadyHasAnId() {
        FailureDTO failure = failureOf(() -> facade.createTopic(new TopicDTO(5, "Prayer", null)));
        assertEquals(FailureCode.VALIDATION_ERROR, failure.getCode());
        assertEquals("id", failure.getField());
        assertTrue(dal.topics.isEmpty());
    }

    @Test
    void businessValidationArrivesAsAValidationFailureNamingTheField() {
        FailureDTO failure = failureOf(() -> facade.createTopic(new TopicDTO(0, "   ", null)));
        assertEquals(FailureCode.VALIDATION_ERROR, failure.getCode());
        assertEquals("Name", failure.getField());
    }

    @Test
    void missingInputIsAValidationFailureNotACrash() {
        assertEquals(FailureCode.VALIDATION_ERROR, failureOf(() -> facade.createTopic(null)).getCode());
        assertEquals(FailureCode.VALIDATION_ERROR, failureOf(() -> facade.updateTopic(null, null)).getCode());
        assertEquals(FailureCode.VALIDATION_ERROR, failureOf(() -> facade.filterHadith(null)).getCode());
    }

    @Test
    void databaseFailureIsAGenericServerErrorWithNoInternals() {
        dal.databaseDown = true;
        FailureDTO failure = failureOf(() -> facade.listTopics());
        assertEquals(FailureCode.SERVER_ERROR, failure.getCode());
        assertFalse(failure.getMessage().contains("jdbc"));
        assertFalse(failure.getMessage().contains("root"));
    }

    // ---------------------------------------------------------------- conflict-checked updates

    @Test
    void updateSavesWhenTheStoredRecordIsStillAsTheClientSawIt() throws Exception {
        int id = storedTopic("Fasting");
        TopicDTO seen = facade.getTopic(id);
        facade.updateTopic(seen, new TopicDTO(id, "Fasting (Sawm)", seen.getDescription()));
        assertEquals("Fasting (Sawm)", dal.topics.get(id).getName());
    }

    @Test
    void updateFailsWithConflictWhenSomeoneElseChangedTheRecordFirst() throws Exception {
        int id = storedTopic("Charity");
        TopicDTO seenByA = facade.getTopic(id);
        TopicDTO seenByB = facade.getTopic(id);
        facade.updateTopic(seenByA, new TopicDTO(id, "Charity (Zakat)", seenByA.getDescription()));

        FailureDTO failure = failureOf(() -> facade.updateTopic(seenByB, new TopicDTO(id, "Alms", null)));
        assertEquals(FailureCode.CONFLICT, failure.getCode());
        assertEquals("Charity (Zakat)", dal.topics.get(id).getName(), "the newer change must survive");
    }

    @Test
    void updateOfADeletedRecordIsNotFound() throws Exception {
        int id = storedTopic("Hajj");
        TopicDTO seen = facade.getTopic(id);
        dal.topics.remove(id);
        assertEquals(FailureCode.NOT_FOUND,
                failureOf(() -> facade.updateTopic(seen, new TopicDTO(id, "Pilgrimage", null))).getCode());
    }

    @Test
    void updateRefusesWhenExpectedAndUpdatedAreDifferentRecords() throws Exception {
        int a = storedTopic("A");
        int b = storedTopic("B");
        TopicDTO seen = facade.getTopic(a);
        FailureDTO failure = failureOf(() -> facade.updateTopic(seen, new TopicDTO(b, "B2", null)));
        assertEquals(FailureCode.VALIDATION_ERROR, failure.getCode());
        assertEquals("B", dal.topics.get(b).getName());
    }

    @Test
    void ofManySimultaneousUpdatesFromTheSameVersionExactlyOneWins() throws Exception {
        int id = storedTopic("Patience");
        TopicDTO seen = facade.getTopic(id);
        dal.writeDelayMillis = 5; // widen the window a check-then-save race would need
        int clients = 8;
        pool = Executors.newFixedThreadPool(clients);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Boolean>> results = new ArrayList<>();
        for (int i = 0; i < clients; i++) {
            String name = "Patience " + i;
            results.add(pool.submit(() -> {
                start.await();
                try {
                    facade.updateTopic(seen, new TopicDTO(id, name, seen.getDescription()));
                    return true;
                } catch (RemoteBusinessException e) {
                    assertEquals(FailureCode.CONFLICT, e.getFailure().getCode());
                    return false;
                }
            }));
        }
        start.countDown();
        int wins = 0;
        for (Future<Boolean> result : results) {
            if (result.get(10, TimeUnit.SECONDS)) {
                wins++;
            }
        }
        assertEquals(1, wins);
        assertEquals(1, dal.updateCalls.get());
    }

    // ---------------------------------------------------------------- two-step deletion

    @Test
    void previewReportsTheImpactAndDeletesNothing() throws Exception {
        int id = storedTopic("Manners");
        dal.topicLinks = 3;
        DeletionPreviewDTO preview = facade.previewDeletion(DeletionTarget.TOPIC, id);
        assertEquals(3, preview.getImpact().getHadithAssociations());
        assertEquals(id, preview.getRecordId());
        assertNotNull(preview.getConfirmationToken());
        assertTrue(dal.topics.containsKey(id));
        assertEquals(0, dal.deleteCalls.get());
    }

    @Test
    void confirmDeletesWithTheTokenFromThePreview() throws Exception {
        int id = storedTopic("Manners");
        DeletionPreviewDTO preview = facade.previewDeletion(DeletionTarget.TOPIC, id);
        facade.confirmDeletion(preview.getConfirmationToken());
        assertFalse(dal.topics.containsKey(id));
    }

    @Test
    void aTokenCanBeUsedOnlyOnce() throws Exception {
        int id = storedTopic("Manners");
        String token = facade.previewDeletion(DeletionTarget.TOPIC, id).getConfirmationToken();
        facade.confirmDeletion(token);
        FailureDTO failure = failureOf(() -> facade.confirmDeletion(token));
        assertEquals(FailureCode.VALIDATION_ERROR, failure.getCode());
        assertEquals("confirmationToken", failure.getField());
    }

    @Test
    void anUnknownOrExpiredTokenDeletesNothing() throws Exception {
        int id = storedTopic("Manners");
        String token = facade.previewDeletion(DeletionTarget.TOPIC, id).getConfirmationToken();
        assertEquals(FailureCode.VALIDATION_ERROR, failureOf(() -> facade.confirmDeletion("made-up")).getCode());
        clock.advance(RemoteHadithFacade.DELETION_TOKEN_LIFETIME.plusSeconds(1));
        assertEquals(FailureCode.VALIDATION_ERROR, failureOf(() -> facade.confirmDeletion(token)).getCode());
        assertTrue(dal.topics.containsKey(id));
    }

    @Test
    void confirmFailsWithLinksChangedWhenTheImpactChangedSinceThePreview() throws Exception {
        int id = storedTopic("Manners");
        dal.topicLinks = 2;
        String token = facade.previewDeletion(DeletionTarget.TOPIC, id).getConfirmationToken();
        dal.topicLinks = 5; // another client linked more Hadith meanwhile
        assertEquals(FailureCode.LINKS_CHANGED, failureOf(() -> facade.confirmDeletion(token)).getCode());
        assertTrue(dal.topics.containsKey(id));
    }

    @Test
    void previewOfAMissingRecordIsNotFound() {
        assertEquals(FailureCode.NOT_FOUND, failureOf(() -> facade.previewDeletion(DeletionTarget.TOPIC, 99)).getCode());
        assertEquals(FailureCode.NOT_FOUND, failureOf(() -> facade.previewDeletion(DeletionTarget.TOPIC, -1)).getCode());
    }

    @Test
    void previewWithoutATargetIsAValidationFailure() {
        assertEquals(FailureCode.VALIDATION_ERROR, failureOf(() -> facade.previewDeletion(null, 1)).getCode());
    }

    @Test
    void confirmOfARecordDeletedMeanwhileIsNotFound() throws Exception {
        int id = storedTopic("Manners");
        String token = facade.previewDeletion(DeletionTarget.TOPIC, id).getConfirmationToken();
        dal.topics.remove(id);
        assertEquals(FailureCode.NOT_FOUND, failureOf(() -> facade.confirmDeletion(token)).getCode());
    }

    // ---------------------------------------------------------------- search contexts

    @Test
    void searchResultsAreRememberedAndFilteredWithoutBeingSentBack() throws Exception {
        SearchResultDTO result = facade.searchText("mercy");
        assertEquals("mercy", business.search.lastQuery);
        assertNotNull(result.getContextId());
        assertEquals(List.of(3, 1, 2), ids(result.getRows()));

        List<HadithSummaryDTO> filtered =
                facade.filterSearchResults(result.getContextId(), HadithFilterCriteria.builder().build(), true);
        assertEquals(List.of(3, 1, 2), ids(business.filter.receivedRows), "original rows and order are used");
        assertTrue(business.filter.receivedOriginalOrder);
        assertEquals(List.of(3), ids(filtered));
    }

    @Test
    void anExpiredSearchContextAsksTheClientToSearchAgain() throws Exception {
        String context = facade.searchText("mercy").getContextId();
        clock.advance(RemoteHadithFacade.SEARCH_CONTEXT_LIFETIME.plus(Duration.ofSeconds(1)));
        FailureDTO failure = failureOf(() ->
                facade.filterSearchResults(context, HadithFilterCriteria.builder().build(), true));
        assertEquals(FailureCode.NOT_FOUND, failure.getCode());
        assertEquals(RemoteHadithFacade.SEARCH_EXPIRED_MESSAGE, failure.getMessage());
    }

    @Test
    void eachSearchGetsItsOwnContext() throws Exception {
        assertFalse(facade.searchText("a").getContextId().equals(facade.searchText("b").getContextId()));
    }

    private static List<Integer> ids(List<HadithSummaryDTO> rows) {
        List<Integer> ids = new ArrayList<>();
        for (HadithSummaryDTO row : rows) {
            ids.add(row.getHadithId());
        }
        return ids;
    }

    // ---------------------------------------------------------------- Hadith of the Day

    @Test
    void clientsAskingAtTheSameMomentGetTheSameDailyHadith() throws Exception {
        dal.writeDelayMillis = 5;
        int clients = 8;
        pool = Executors.newFixedThreadPool(clients);
        CountDownLatch start = new CountDownLatch(1);
        List<Callable<Integer>> asks = new ArrayList<>();
        for (int i = 0; i < clients; i++) {
            asks.add(() -> {
                start.await();
                return facade.getDailyHadith().getHadith().getId();
            });
        }
        List<Future<Integer>> futures = new ArrayList<>();
        for (Callable<Integer> ask : asks) {
            futures.add(pool.submit(ask));
        }
        start.countDown();
        Set<Integer> seen = new HashSet<>();
        for (Future<Integer> future : futures) {
            seen.add(future.get(10, TimeUnit.SECONDS));
        }
        assertEquals(1, seen.size(), "every client must see one daily Hadith, got " + seen);
        assertEquals(1, dal.daily.size());
    }

    @Test
    void serverDateComesFromTheServerClock() throws Exception {
        assertEquals(StubServerBLL.TODAY, facade.getServerDate());
    }

    @Test
    void aRemoteBusinessExceptionPassesThroughUnchanged() {
        FailureTranslator translator = new FailureTranslator();
        RemoteBusinessException original = new RemoteBusinessException(new FailureDTO(FailureCode.CONFLICT, "x"));
        assertSame(original.getFailure(), translator.toFailure(original));
    }
}
