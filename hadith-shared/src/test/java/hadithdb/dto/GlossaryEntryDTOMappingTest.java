package hadithdb.dto;

import static org.junit.jupiter.api.Assertions.*;
import static hadithdb.dto.SerializationTestUtils.roundTrip;

import java.util.function.Consumer;

import org.junit.jupiter.api.Test;

class GlossaryEntryDTOMappingTest {

    private GlossaryEntryDTO createRecord() {
        return new GlossaryEntryDTO(10, 11, 12, "  نص arabicTerm اردو  ", "  نص urduMeaning اردو  ", "  نص urduExplanation اردو  ");
    }

    @Test
    void copyConstructorPreservesEveryField() {
        GlossaryEntryDTO original = createRecord();
        GlossaryEntryDTO copy = new GlossaryEntryDTO(original);
        assertNotSame(original, copy);
        assertEquals(original.getId(), copy.getId(), "id");
        assertEquals(original.getBookId(), copy.getBookId(), "bookId");
        assertEquals(original.getChapterId(), copy.getChapterId(), "chapterId");
        assertEquals(original.getArabicTerm(), copy.getArabicTerm(), "arabicTerm");
        assertEquals(original.getUrduMeaning(), copy.getUrduMeaning(), "urduMeaning");
        assertEquals(original.getUrduExplanation(), copy.getUrduExplanation(), "urduExplanation");
        assertTrue(original.hasSameState(copy));
    }

    @Test
    void modifyingCopyDoesNotModifyOriginal() {
        GlossaryEntryDTO original = createRecord();
        GlossaryEntryDTO copy = new GlossaryEntryDTO(original);
        copy.setId(99);
        assertEquals(10, original.getId());
        assertFalse(original.hasSameState(copy));
    }

    @Test
    void stateComparisonDetectsChangesToEveryField() {
        GlossaryEntryDTO original = createRecord();
        assertChanged(original, dto -> dto.setId(99));
        assertChanged(original, dto -> dto.setBookId(100));
        assertChanged(original, dto -> dto.setChapterId(101));
        assertChanged(original, dto -> dto.setArabicTerm("Changed arabicTerm"));
        assertChanged(original, dto -> dto.setUrduMeaning("Changed urduMeaning"));
        assertChanged(original, dto -> dto.setUrduExplanation("Changed urduExplanation"));
    }

    private void assertChanged(GlossaryEntryDTO original, Consumer<GlossaryEntryDTO> change) {
        GlossaryEntryDTO copy = new GlossaryEntryDTO(original);
        change.accept(copy);
        assertFalse(original.hasSameState(copy));
        assertFalse(copy.hasSameState(original));
        assertTrue(original.hasSameState(createRecord()));
    }

    @Test
    void mappingPreservesNullValues() {
        GlossaryEntryDTO original = createRecord();
        original.setArabicTerm(null);
        original.setUrduMeaning(null);
        original.setUrduExplanation(null);
        GlossaryEntryDTO copy = new GlossaryEntryDTO(original);
        assertNull(copy.getArabicTerm());
        assertNull(copy.getUrduMeaning());
        assertNull(copy.getUrduExplanation());
        assertTrue(original.hasSameState(copy));
        copy.setArabicTerm("");
        assertFalse(original.hasSameState(copy));
    }

    @Test
    void mappingHandlesNullArguments() {
        assertFalse(createRecord().hasSameState(null));
        assertThrows(NullPointerException.class, () -> new GlossaryEntryDTO(null));
    }

    @Test
    void snapshotPreservesStateAfterSerialization() throws Exception {
        GlossaryEntryDTO original = createRecord();
        GlossaryEntryDTO snapshot = new GlossaryEntryDTO(original);
        GlossaryEntryDTO restored = roundTrip(snapshot, GlossaryEntryDTO.class);
        assertNotSame(snapshot, restored);
        assertTrue(snapshot.hasSameState(restored));
        assertTrue(original.hasSameState(restored));
    }
}
