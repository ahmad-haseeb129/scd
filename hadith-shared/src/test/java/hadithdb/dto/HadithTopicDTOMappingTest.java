package hadithdb.dto;

import static org.junit.jupiter.api.Assertions.*;
import static hadithdb.dto.SerializationTestUtils.roundTrip;

import java.util.function.Consumer;

import org.junit.jupiter.api.Test;

class HadithTopicDTOMappingTest {

    private HadithTopicDTO createRecord() {
        return new HadithTopicDTO(10, 11, 12);
    }

    @Test
    void copyConstructorPreservesEveryField() {
        HadithTopicDTO original = createRecord();
        HadithTopicDTO copy = new HadithTopicDTO(original);
        assertNotSame(original, copy);
        assertEquals(original.getId(), copy.getId(), "id");
        assertEquals(original.getHadithId(), copy.getHadithId(), "hadithId");
        assertEquals(original.getTopicId(), copy.getTopicId(), "topicId");
        assertTrue(original.hasSameState(copy));
    }

    @Test
    void modifyingCopyDoesNotModifyOriginal() {
        HadithTopicDTO original = createRecord();
        HadithTopicDTO copy = new HadithTopicDTO(original);
        copy.setId(99);
        assertEquals(10, original.getId());
        assertFalse(original.hasSameState(copy));
    }

    @Test
    void stateComparisonDetectsChangesToEveryField() {
        HadithTopicDTO original = createRecord();
        assertChanged(original, dto -> dto.setId(99));
        assertChanged(original, dto -> dto.setHadithId(100));
        assertChanged(original, dto -> dto.setTopicId(101));
    }

    private void assertChanged(HadithTopicDTO original, Consumer<HadithTopicDTO> change) {
        HadithTopicDTO copy = new HadithTopicDTO(original);
        change.accept(copy);
        assertFalse(original.hasSameState(copy));
        assertFalse(copy.hasSameState(original));
        assertTrue(original.hasSameState(createRecord()));
    }

    @Test
    void mappingPreservesZeroIdentifiers() {
        HadithTopicDTO original = new HadithTopicDTO(0, 0, 0);
        HadithTopicDTO copy = new HadithTopicDTO(original);
        assertTrue(original.hasSameState(copy));
        assertEquals(0, copy.getId());
        copy.setId(1);
        assertFalse(original.hasSameState(copy));
    }

    @Test
    void mappingHandlesNullArguments() {
        assertFalse(createRecord().hasSameState(null));
        assertThrows(NullPointerException.class, () -> new HadithTopicDTO(null));
    }

    @Test
    void snapshotPreservesStateAfterSerialization() throws Exception {
        HadithTopicDTO original = createRecord();
        HadithTopicDTO snapshot = new HadithTopicDTO(original);
        HadithTopicDTO restored = roundTrip(snapshot, HadithTopicDTO.class);
        assertNotSame(snapshot, restored);
        assertTrue(snapshot.hasSameState(restored));
        assertTrue(original.hasSameState(restored));
    }
}
