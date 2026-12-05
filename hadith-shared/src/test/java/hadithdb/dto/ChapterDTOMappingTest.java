package hadithdb.dto;

import static org.junit.jupiter.api.Assertions.*;
import static hadithdb.dto.SerializationTestUtils.roundTrip;

import java.util.function.Consumer;

import org.junit.jupiter.api.Test;

class ChapterDTOMappingTest {

    private ChapterDTO createRecord() {
        return new ChapterDTO(10, 11, 12, "  نص title اردو  ", "  نص description اردو  ");
    }

    @Test
    void copyConstructorPreservesEveryField() {
        ChapterDTO original = createRecord();
        ChapterDTO copy = new ChapterDTO(original);
        assertNotSame(original, copy);
        assertEquals(original.getId(), copy.getId(), "id");
        assertEquals(original.getBookId(), copy.getBookId(), "bookId");
        assertEquals(original.getChapterNumber(), copy.getChapterNumber(), "chapterNumber");
        assertEquals(original.getTitle(), copy.getTitle(), "title");
        assertEquals(original.getDescription(), copy.getDescription(), "description");
        assertTrue(original.hasSameState(copy));
    }

    @Test
    void modifyingCopyDoesNotModifyOriginal() {
        ChapterDTO original = createRecord();
        ChapterDTO copy = new ChapterDTO(original);
        copy.setId(99);
        assertEquals(10, original.getId());
        assertFalse(original.hasSameState(copy));
    }

    @Test
    void stateComparisonDetectsChangesToEveryField() {
        ChapterDTO original = createRecord();
        assertChanged(original, dto -> dto.setId(99));
        assertChanged(original, dto -> dto.setBookId(100));
        assertChanged(original, dto -> dto.setChapterNumber(101));
        assertChanged(original, dto -> dto.setTitle("Changed title"));
        assertChanged(original, dto -> dto.setDescription("Changed description"));
    }

    private void assertChanged(ChapterDTO original, Consumer<ChapterDTO> change) {
        ChapterDTO copy = new ChapterDTO(original);
        change.accept(copy);
        assertFalse(original.hasSameState(copy));
        assertFalse(copy.hasSameState(original));
        assertTrue(original.hasSameState(createRecord()));
    }

    @Test
    void mappingPreservesNullValues() {
        ChapterDTO original = createRecord();
        original.setTitle(null);
        original.setDescription(null);
        ChapterDTO copy = new ChapterDTO(original);
        assertNull(copy.getTitle());
        assertNull(copy.getDescription());
        assertTrue(original.hasSameState(copy));
        copy.setTitle("");
        assertFalse(original.hasSameState(copy));
    }

    @Test
    void mappingHandlesNullArguments() {
        assertFalse(createRecord().hasSameState(null));
        assertThrows(NullPointerException.class, () -> new ChapterDTO(null));
    }

    @Test
    void snapshotPreservesStateAfterSerialization() throws Exception {
        ChapterDTO original = createRecord();
        ChapterDTO snapshot = new ChapterDTO(original);
        ChapterDTO restored = roundTrip(snapshot, ChapterDTO.class);
        assertNotSame(snapshot, restored);
        assertTrue(snapshot.hasSameState(restored));
        assertTrue(original.hasSameState(restored));
    }
}
