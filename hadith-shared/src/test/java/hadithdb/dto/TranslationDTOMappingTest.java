package hadithdb.dto;

import static org.junit.jupiter.api.Assertions.*;
import static hadithdb.dto.SerializationTestUtils.roundTrip;

import java.util.function.Consumer;

import org.junit.jupiter.api.Test;

class TranslationDTOMappingTest {

    private TranslationDTO createRecord() {
        return new TranslationDTO(10, 11, "  نص language اردو  ", "  نص translatedText اردو  ", "  نص translator اردو  ");
    }

    @Test
    void copyConstructorPreservesEveryField() {
        TranslationDTO original = createRecord();
        TranslationDTO copy = new TranslationDTO(original);
        assertNotSame(original, copy);
        assertEquals(original.getId(), copy.getId(), "id");
        assertEquals(original.getHadithId(), copy.getHadithId(), "hadithId");
        assertEquals(original.getLanguage(), copy.getLanguage(), "language");
        assertEquals(original.getTranslatedText(), copy.getTranslatedText(), "translatedText");
        assertEquals(original.getTranslator(), copy.getTranslator(), "translator");
        assertTrue(original.hasSameState(copy));
    }

    @Test
    void modifyingCopyDoesNotModifyOriginal() {
        TranslationDTO original = createRecord();
        TranslationDTO copy = new TranslationDTO(original);
        copy.setId(99);
        assertEquals(10, original.getId());
        assertFalse(original.hasSameState(copy));
    }

    @Test
    void stateComparisonDetectsChangesToEveryField() {
        TranslationDTO original = createRecord();
        assertChanged(original, dto -> dto.setId(99));
        assertChanged(original, dto -> dto.setHadithId(100));
        assertChanged(original, dto -> dto.setLanguage("Changed language"));
        assertChanged(original, dto -> dto.setTranslatedText("Changed translatedText"));
        assertChanged(original, dto -> dto.setTranslator("Changed translator"));
    }

    private void assertChanged(TranslationDTO original, Consumer<TranslationDTO> change) {
        TranslationDTO copy = new TranslationDTO(original);
        change.accept(copy);
        assertFalse(original.hasSameState(copy));
        assertFalse(copy.hasSameState(original));
        assertTrue(original.hasSameState(createRecord()));
    }

    @Test
    void mappingPreservesNullValues() {
        TranslationDTO original = createRecord();
        original.setLanguage(null);
        original.setTranslatedText(null);
        original.setTranslator(null);
        TranslationDTO copy = new TranslationDTO(original);
        assertNull(copy.getLanguage());
        assertNull(copy.getTranslatedText());
        assertNull(copy.getTranslator());
        assertTrue(original.hasSameState(copy));
        copy.setLanguage("");
        assertFalse(original.hasSameState(copy));
    }

    @Test
    void mappingHandlesNullArguments() {
        assertFalse(createRecord().hasSameState(null));
        assertThrows(NullPointerException.class, () -> new TranslationDTO(null));
    }

    @Test
    void snapshotPreservesStateAfterSerialization() throws Exception {
        TranslationDTO original = createRecord();
        TranslationDTO snapshot = new TranslationDTO(original);
        TranslationDTO restored = roundTrip(snapshot, TranslationDTO.class);
        assertNotSame(snapshot, restored);
        assertTrue(snapshot.hasSameState(restored));
        assertTrue(original.hasSameState(restored));
    }
}
