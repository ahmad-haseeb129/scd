package hadithdb.dto;

import static org.junit.jupiter.api.Assertions.*;
import static hadithdb.dto.SerializationTestUtils.roundTrip;

import java.util.function.Consumer;

import org.junit.jupiter.api.Test;

class HadithGradeDTOMappingTest {

    private HadithGradeDTO createRecord() {
        return new HadithGradeDTO(10, 11, 12, "  نص gradingAuthority اردو  ", "  نص citation اردو  ");
    }

    @Test
    void copyConstructorPreservesEveryField() {
        HadithGradeDTO original = createRecord();
        HadithGradeDTO copy = new HadithGradeDTO(original);
        assertNotSame(original, copy);
        assertEquals(original.getId(), copy.getId(), "id");
        assertEquals(original.getHadithId(), copy.getHadithId(), "hadithId");
        assertEquals(original.getGradeId(), copy.getGradeId(), "gradeId");
        assertEquals(original.getGradingAuthority(), copy.getGradingAuthority(), "gradingAuthority");
        assertEquals(original.getCitation(), copy.getCitation(), "citation");
        assertTrue(original.hasSameState(copy));
    }

    @Test
    void modifyingCopyDoesNotModifyOriginal() {
        HadithGradeDTO original = createRecord();
        HadithGradeDTO copy = new HadithGradeDTO(original);
        copy.setId(99);
        assertEquals(10, original.getId());
        assertFalse(original.hasSameState(copy));
    }

    @Test
    void stateComparisonDetectsChangesToEveryField() {
        HadithGradeDTO original = createRecord();
        assertChanged(original, dto -> dto.setId(99));
        assertChanged(original, dto -> dto.setHadithId(100));
        assertChanged(original, dto -> dto.setGradeId(101));
        assertChanged(original, dto -> dto.setGradingAuthority("Changed gradingAuthority"));
        assertChanged(original, dto -> dto.setCitation("Changed citation"));
    }

    private void assertChanged(HadithGradeDTO original, Consumer<HadithGradeDTO> change) {
        HadithGradeDTO copy = new HadithGradeDTO(original);
        change.accept(copy);
        assertFalse(original.hasSameState(copy));
        assertFalse(copy.hasSameState(original));
        assertTrue(original.hasSameState(createRecord()));
    }

    @Test
    void mappingPreservesNullValues() {
        HadithGradeDTO original = createRecord();
        original.setGradingAuthority(null);
        original.setCitation(null);
        HadithGradeDTO copy = new HadithGradeDTO(original);
        assertNull(copy.getGradingAuthority());
        assertNull(copy.getCitation());
        assertTrue(original.hasSameState(copy));
        copy.setGradingAuthority("");
        assertFalse(original.hasSameState(copy));
    }

    @Test
    void mappingHandlesNullArguments() {
        assertFalse(createRecord().hasSameState(null));
        assertThrows(NullPointerException.class, () -> new HadithGradeDTO(null));
    }

    @Test
    void snapshotPreservesStateAfterSerialization() throws Exception {
        HadithGradeDTO original = createRecord();
        HadithGradeDTO snapshot = new HadithGradeDTO(original);
        HadithGradeDTO restored = roundTrip(snapshot, HadithGradeDTO.class);
        assertNotSame(snapshot, restored);
        assertTrue(snapshot.hasSameState(restored));
        assertTrue(original.hasSameState(restored));
    }
}
