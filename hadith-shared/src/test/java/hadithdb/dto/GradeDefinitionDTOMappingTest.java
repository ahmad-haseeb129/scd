package hadithdb.dto;

import static org.junit.jupiter.api.Assertions.*;
import static hadithdb.dto.SerializationTestUtils.roundTrip;

import java.util.function.Consumer;

import org.junit.jupiter.api.Test;

class GradeDefinitionDTOMappingTest {

    private GradeDefinitionDTO createRecord() {
        return new GradeDefinitionDTO(10, "  نص label اردو  ", "  نص urduExplanation اردو  ");
    }

    @Test
    void copyConstructorPreservesEveryField() {
        GradeDefinitionDTO original = createRecord();
        GradeDefinitionDTO copy = new GradeDefinitionDTO(original);
        assertNotSame(original, copy);
        assertEquals(original.getId(), copy.getId(), "id");
        assertEquals(original.getLabel(), copy.getLabel(), "label");
        assertEquals(original.getUrduExplanation(), copy.getUrduExplanation(), "urduExplanation");
        assertTrue(original.hasSameState(copy));
    }

    @Test
    void modifyingCopyDoesNotModifyOriginal() {
        GradeDefinitionDTO original = createRecord();
        GradeDefinitionDTO copy = new GradeDefinitionDTO(original);
        copy.setId(99);
        assertEquals(10, original.getId());
        assertFalse(original.hasSameState(copy));
    }

    @Test
    void stateComparisonDetectsChangesToEveryField() {
        GradeDefinitionDTO original = createRecord();
        assertChanged(original, dto -> dto.setId(99));
        assertChanged(original, dto -> dto.setLabel("Changed label"));
        assertChanged(original, dto -> dto.setUrduExplanation("Changed urduExplanation"));
    }

    private void assertChanged(GradeDefinitionDTO original, Consumer<GradeDefinitionDTO> change) {
        GradeDefinitionDTO copy = new GradeDefinitionDTO(original);
        change.accept(copy);
        assertFalse(original.hasSameState(copy));
        assertFalse(copy.hasSameState(original));
        assertTrue(original.hasSameState(createRecord()));
    }

    @Test
    void mappingPreservesNullValues() {
        GradeDefinitionDTO original = createRecord();
        original.setLabel(null);
        original.setUrduExplanation(null);
        GradeDefinitionDTO copy = new GradeDefinitionDTO(original);
        assertNull(copy.getLabel());
        assertNull(copy.getUrduExplanation());
        assertTrue(original.hasSameState(copy));
        copy.setLabel("");
        assertFalse(original.hasSameState(copy));
    }

    @Test
    void mappingHandlesNullArguments() {
        assertFalse(createRecord().hasSameState(null));
        assertThrows(NullPointerException.class, () -> new GradeDefinitionDTO(null));
    }

    @Test
    void snapshotPreservesStateAfterSerialization() throws Exception {
        GradeDefinitionDTO original = createRecord();
        GradeDefinitionDTO snapshot = new GradeDefinitionDTO(original);
        GradeDefinitionDTO restored = roundTrip(snapshot, GradeDefinitionDTO.class);
        assertNotSame(snapshot, restored);
        assertTrue(snapshot.hasSameState(restored));
        assertTrue(original.hasSameState(restored));
    }
}
