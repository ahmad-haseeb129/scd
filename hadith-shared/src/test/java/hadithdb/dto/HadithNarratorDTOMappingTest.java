package hadithdb.dto;

import static org.junit.jupiter.api.Assertions.*;
import static hadithdb.dto.SerializationTestUtils.roundTrip;

import java.util.function.Consumer;

import org.junit.jupiter.api.Test;

class HadithNarratorDTOMappingTest {

    private HadithNarratorDTO createRecord() {
        return new HadithNarratorDTO(10, 11, 12, Integer.valueOf(2));
    }

    @Test
    void copyConstructorPreservesEveryField() {
        HadithNarratorDTO original = createRecord();
        HadithNarratorDTO copy = new HadithNarratorDTO(original);
        assertNotSame(original, copy);
        assertEquals(original.getId(), copy.getId(), "id");
        assertEquals(original.getHadithId(), copy.getHadithId(), "hadithId");
        assertEquals(original.getNarratorId(), copy.getNarratorId(), "narratorId");
        assertEquals(original.getTransmissionOrder(), copy.getTransmissionOrder(), "transmissionOrder");
        assertTrue(original.hasSameState(copy));
    }

    @Test
    void modifyingCopyDoesNotModifyOriginal() {
        HadithNarratorDTO original = createRecord();
        HadithNarratorDTO copy = new HadithNarratorDTO(original);
        copy.setId(99);
        assertEquals(10, original.getId());
        assertFalse(original.hasSameState(copy));
    }

    @Test
    void stateComparisonDetectsChangesToEveryField() {
        HadithNarratorDTO original = createRecord();
        assertChanged(original, dto -> dto.setId(99));
        assertChanged(original, dto -> dto.setHadithId(100));
        assertChanged(original, dto -> dto.setNarratorId(101));
        assertChanged(original, dto -> dto.setTransmissionOrder(Integer.valueOf(1000)));
    }

    private void assertChanged(HadithNarratorDTO original, Consumer<HadithNarratorDTO> change) {
        HadithNarratorDTO copy = new HadithNarratorDTO(original);
        change.accept(copy);
        assertFalse(original.hasSameState(copy));
        assertFalse(copy.hasSameState(original));
        assertTrue(original.hasSameState(createRecord()));
    }

    @Test
    void mappingPreservesNullValues() {
        HadithNarratorDTO original = createRecord();
        original.setTransmissionOrder(null);
        HadithNarratorDTO copy = new HadithNarratorDTO(original);
        assertNull(copy.getTransmissionOrder());
        assertTrue(original.hasSameState(copy));
        copy.setTransmissionOrder(Integer.valueOf(0));
        assertFalse(original.hasSameState(copy));
    }

    @Test
    void mappingHandlesNullArguments() {
        assertFalse(createRecord().hasSameState(null));
        assertThrows(NullPointerException.class, () -> new HadithNarratorDTO(null));
    }

    @Test
    void snapshotPreservesStateAfterSerialization() throws Exception {
        HadithNarratorDTO original = createRecord();
        HadithNarratorDTO snapshot = new HadithNarratorDTO(original);
        HadithNarratorDTO restored = roundTrip(snapshot, HadithNarratorDTO.class);
        assertNotSame(snapshot, restored);
        assertTrue(snapshot.hasSameState(restored));
        assertTrue(original.hasSameState(restored));
    }
}
