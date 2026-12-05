package hadithdb.dto;

import static org.junit.jupiter.api.Assertions.*;
import static hadithdb.dto.SerializationTestUtils.roundTrip;

import java.util.function.Consumer;

import org.junit.jupiter.api.Test;

class BookDTOMappingTest {

    private BookDTO createRecord() {
        return new BookDTO(10, 11, 12, "  نص title اردو  ", "  نص description اردو  ");
    }

    @Test
    void copyConstructorPreservesEveryField() {
        BookDTO original = createRecord();
        BookDTO copy = new BookDTO(original);
        assertNotSame(original, copy);
        assertEquals(original.getId(), copy.getId(), "id");
        assertEquals(original.getCollectionId(), copy.getCollectionId(), "collectionId");
        assertEquals(original.getBookNumber(), copy.getBookNumber(), "bookNumber");
        assertEquals(original.getTitle(), copy.getTitle(), "title");
        assertEquals(original.getDescription(), copy.getDescription(), "description");
        assertTrue(original.hasSameState(copy));
    }

    @Test
    void modifyingCopyDoesNotModifyOriginal() {
        BookDTO original = createRecord();
        BookDTO copy = new BookDTO(original);
        copy.setId(99);
        assertEquals(10, original.getId());
        assertFalse(original.hasSameState(copy));
    }

    @Test
    void stateComparisonDetectsChangesToEveryField() {
        BookDTO original = createRecord();
        assertChanged(original, dto -> dto.setId(99));
        assertChanged(original, dto -> dto.setCollectionId(100));
        assertChanged(original, dto -> dto.setBookNumber(101));
        assertChanged(original, dto -> dto.setTitle("Changed title"));
        assertChanged(original, dto -> dto.setDescription("Changed description"));
    }

    private void assertChanged(BookDTO original, Consumer<BookDTO> change) {
        BookDTO copy = new BookDTO(original);
        change.accept(copy);
        assertFalse(original.hasSameState(copy));
        assertFalse(copy.hasSameState(original));
        assertTrue(original.hasSameState(createRecord()));
    }

    @Test
    void mappingPreservesNullValues() {
        BookDTO original = createRecord();
        original.setTitle(null);
        original.setDescription(null);
        BookDTO copy = new BookDTO(original);
        assertNull(copy.getTitle());
        assertNull(copy.getDescription());
        assertTrue(original.hasSameState(copy));
        copy.setTitle("");
        assertFalse(original.hasSameState(copy));
    }

    @Test
    void mappingHandlesNullArguments() {
        assertFalse(createRecord().hasSameState(null));
        assertThrows(NullPointerException.class, () -> new BookDTO(null));
    }

    @Test
    void snapshotPreservesStateAfterSerialization() throws Exception {
        BookDTO original = createRecord();
        BookDTO snapshot = new BookDTO(original);
        BookDTO restored = roundTrip(snapshot, BookDTO.class);
        assertNotSame(snapshot, restored);
        assertTrue(snapshot.hasSameState(restored));
        assertTrue(original.hasSameState(restored));
    }
}
