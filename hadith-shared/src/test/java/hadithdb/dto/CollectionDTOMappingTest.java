package hadithdb.dto;

import static org.junit.jupiter.api.Assertions.*;
import static hadithdb.dto.SerializationTestUtils.roundTrip;

import java.util.function.Consumer;

import org.junit.jupiter.api.Test;

class CollectionDTOMappingTest {

    private CollectionDTO createRecord() {
        return new CollectionDTO(10, "  نص name اردو  ", "  نص compiler اردو  ", "  نص description اردو  ", "  نص edition اردو  ", "  نص publicationInfo اردو  ");
    }

    @Test
    void copyConstructorPreservesEveryField() {
        CollectionDTO original = createRecord();
        CollectionDTO copy = new CollectionDTO(original);
        assertNotSame(original, copy);
        assertEquals(original.getId(), copy.getId(), "id");
        assertEquals(original.getName(), copy.getName(), "name");
        assertEquals(original.getCompiler(), copy.getCompiler(), "compiler");
        assertEquals(original.getDescription(), copy.getDescription(), "description");
        assertEquals(original.getEdition(), copy.getEdition(), "edition");
        assertEquals(original.getPublicationInfo(), copy.getPublicationInfo(), "publicationInfo");
        assertTrue(original.hasSameState(copy));
    }

    @Test
    void modifyingCopyDoesNotModifyOriginal() {
        CollectionDTO original = createRecord();
        CollectionDTO copy = new CollectionDTO(original);
        copy.setId(99);
        assertEquals(10, original.getId());
        assertFalse(original.hasSameState(copy));
    }

    @Test
    void stateComparisonDetectsChangesToEveryField() {
        CollectionDTO original = createRecord();
        assertChanged(original, dto -> dto.setId(99));
        assertChanged(original, dto -> dto.setName("Changed name"));
        assertChanged(original, dto -> dto.setCompiler("Changed compiler"));
        assertChanged(original, dto -> dto.setDescription("Changed description"));
        assertChanged(original, dto -> dto.setEdition("Changed edition"));
        assertChanged(original, dto -> dto.setPublicationInfo("Changed publicationInfo"));
    }

    private void assertChanged(CollectionDTO original, Consumer<CollectionDTO> change) {
        CollectionDTO copy = new CollectionDTO(original);
        change.accept(copy);
        assertFalse(original.hasSameState(copy));
        assertFalse(copy.hasSameState(original));
        assertTrue(original.hasSameState(createRecord()));
    }

    @Test
    void mappingPreservesNullValues() {
        CollectionDTO original = createRecord();
        original.setName(null);
        original.setCompiler(null);
        original.setDescription(null);
        original.setEdition(null);
        original.setPublicationInfo(null);
        CollectionDTO copy = new CollectionDTO(original);
        assertNull(copy.getName());
        assertNull(copy.getCompiler());
        assertNull(copy.getDescription());
        assertNull(copy.getEdition());
        assertNull(copy.getPublicationInfo());
        assertTrue(original.hasSameState(copy));
        copy.setName("");
        assertFalse(original.hasSameState(copy));
    }

    @Test
    void mappingHandlesNullArguments() {
        assertFalse(createRecord().hasSameState(null));
        assertThrows(NullPointerException.class, () -> new CollectionDTO(null));
    }

    @Test
    void snapshotPreservesStateAfterSerialization() throws Exception {
        CollectionDTO original = createRecord();
        CollectionDTO snapshot = new CollectionDTO(original);
        CollectionDTO restored = roundTrip(snapshot, CollectionDTO.class);
        assertNotSame(snapshot, restored);
        assertTrue(snapshot.hasSameState(restored));
        assertTrue(original.hasSameState(restored));
    }
}
