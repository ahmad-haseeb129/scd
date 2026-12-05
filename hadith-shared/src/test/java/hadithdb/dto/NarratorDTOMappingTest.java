package hadithdb.dto;

import static org.junit.jupiter.api.Assertions.*;
import static hadithdb.dto.SerializationTestUtils.roundTrip;

import java.util.function.Consumer;

import org.junit.jupiter.api.Test;

class NarratorDTOMappingTest {

    private NarratorDTO createRecord() {
        return new NarratorDTO(10, "  نص displayName اردو  ", "  نص arabicName اردو  ", "  نص urduName اردو  ", "  نص alternativeNames اردو  ", "  نص notes اردو  ");
    }

    @Test
    void copyConstructorPreservesEveryField() {
        NarratorDTO original = createRecord();
        NarratorDTO copy = new NarratorDTO(original);
        assertNotSame(original, copy);
        assertEquals(original.getId(), copy.getId(), "id");
        assertEquals(original.getDisplayName(), copy.getDisplayName(), "displayName");
        assertEquals(original.getArabicName(), copy.getArabicName(), "arabicName");
        assertEquals(original.getUrduName(), copy.getUrduName(), "urduName");
        assertEquals(original.getAlternativeNames(), copy.getAlternativeNames(), "alternativeNames");
        assertEquals(original.getNotes(), copy.getNotes(), "notes");
        assertTrue(original.hasSameState(copy));
    }

    @Test
    void modifyingCopyDoesNotModifyOriginal() {
        NarratorDTO original = createRecord();
        NarratorDTO copy = new NarratorDTO(original);
        copy.setId(99);
        assertEquals(10, original.getId());
        assertFalse(original.hasSameState(copy));
    }

    @Test
    void stateComparisonDetectsChangesToEveryField() {
        NarratorDTO original = createRecord();
        assertChanged(original, dto -> dto.setId(99));
        assertChanged(original, dto -> dto.setDisplayName("Changed displayName"));
        assertChanged(original, dto -> dto.setArabicName("Changed arabicName"));
        assertChanged(original, dto -> dto.setUrduName("Changed urduName"));
        assertChanged(original, dto -> dto.setAlternativeNames("Changed alternativeNames"));
        assertChanged(original, dto -> dto.setNotes("Changed notes"));
    }

    private void assertChanged(NarratorDTO original, Consumer<NarratorDTO> change) {
        NarratorDTO copy = new NarratorDTO(original);
        change.accept(copy);
        assertFalse(original.hasSameState(copy));
        assertFalse(copy.hasSameState(original));
        assertTrue(original.hasSameState(createRecord()));
    }

    @Test
    void mappingPreservesNullValues() {
        NarratorDTO original = createRecord();
        original.setDisplayName(null);
        original.setArabicName(null);
        original.setUrduName(null);
        original.setAlternativeNames(null);
        original.setNotes(null);
        NarratorDTO copy = new NarratorDTO(original);
        assertNull(copy.getDisplayName());
        assertNull(copy.getArabicName());
        assertNull(copy.getUrduName());
        assertNull(copy.getAlternativeNames());
        assertNull(copy.getNotes());
        assertTrue(original.hasSameState(copy));
        copy.setDisplayName("");
        assertFalse(original.hasSameState(copy));
    }

    @Test
    void mappingHandlesNullArguments() {
        assertFalse(createRecord().hasSameState(null));
        assertThrows(NullPointerException.class, () -> new NarratorDTO(null));
    }

    @Test
    void snapshotPreservesStateAfterSerialization() throws Exception {
        NarratorDTO original = createRecord();
        NarratorDTO snapshot = new NarratorDTO(original);
        NarratorDTO restored = roundTrip(snapshot, NarratorDTO.class);
        assertNotSame(snapshot, restored);
        assertTrue(snapshot.hasSameState(restored));
        assertTrue(original.hasSameState(restored));
    }
}
