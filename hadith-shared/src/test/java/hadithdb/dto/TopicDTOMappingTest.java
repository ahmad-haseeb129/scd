package hadithdb.dto;

import static org.junit.jupiter.api.Assertions.*;
import static hadithdb.dto.SerializationTestUtils.roundTrip;

import java.util.function.Consumer;

import org.junit.jupiter.api.Test;

class TopicDTOMappingTest {

    private TopicDTO createRecord() {
        return new TopicDTO(10, "  نص name اردو  ", "  نص description اردو  ");
    }

    @Test
    void copyConstructorPreservesEveryField() {
        TopicDTO original = createRecord();
        TopicDTO copy = new TopicDTO(original);
        assertNotSame(original, copy);
        assertEquals(original.getId(), copy.getId(), "id");
        assertEquals(original.getName(), copy.getName(), "name");
        assertEquals(original.getDescription(), copy.getDescription(), "description");
        assertTrue(original.hasSameState(copy));
    }

    @Test
    void modifyingCopyDoesNotModifyOriginal() {
        TopicDTO original = createRecord();
        TopicDTO copy = new TopicDTO(original);
        copy.setId(99);
        assertEquals(10, original.getId());
        assertFalse(original.hasSameState(copy));
    }

    @Test
    void stateComparisonDetectsChangesToEveryField() {
        TopicDTO original = createRecord();
        assertChanged(original, dto -> dto.setId(99));
        assertChanged(original, dto -> dto.setName("Changed name"));
        assertChanged(original, dto -> dto.setDescription("Changed description"));
    }

    private void assertChanged(TopicDTO original, Consumer<TopicDTO> change) {
        TopicDTO copy = new TopicDTO(original);
        change.accept(copy);
        assertFalse(original.hasSameState(copy));
        assertFalse(copy.hasSameState(original));
        assertTrue(original.hasSameState(createRecord()));
    }

    @Test
    void mappingPreservesNullValues() {
        TopicDTO original = createRecord();
        original.setName(null);
        original.setDescription(null);
        TopicDTO copy = new TopicDTO(original);
        assertNull(copy.getName());
        assertNull(copy.getDescription());
        assertTrue(original.hasSameState(copy));
        copy.setName("");
        assertFalse(original.hasSameState(copy));
    }

    @Test
    void mappingHandlesNullArguments() {
        assertFalse(createRecord().hasSameState(null));
        assertThrows(NullPointerException.class, () -> new TopicDTO(null));
    }

    @Test
    void snapshotPreservesStateAfterSerialization() throws Exception {
        TopicDTO original = createRecord();
        TopicDTO snapshot = new TopicDTO(original);
        TopicDTO restored = roundTrip(snapshot, TopicDTO.class);
        assertNotSame(snapshot, restored);
        assertTrue(snapshot.hasSameState(restored));
        assertTrue(original.hasSameState(restored));
    }
}
