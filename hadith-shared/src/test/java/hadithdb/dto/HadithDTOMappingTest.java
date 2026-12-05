package hadithdb.dto;

import static org.junit.jupiter.api.Assertions.*;
import static hadithdb.dto.SerializationTestUtils.roundTrip;

import java.util.function.Consumer;

import org.junit.jupiter.api.Test;

class HadithDTOMappingTest {

    private HadithDTO createRecord() {
        return new HadithDTO(10, 11, "  نص hadithNumber اردو  ", "  نص arabicText اردو  ", "  نص sourceReference اردو  ", "  نص isnad اردو  ", "  نص matn اردو  ", "  نص notes اردو  ");
    }

    @Test
    void copyConstructorPreservesEveryField() {
        HadithDTO original = createRecord();
        HadithDTO copy = new HadithDTO(original);
        assertNotSame(original, copy);
        assertEquals(original.getId(), copy.getId(), "id");
        assertEquals(original.getChapterId(), copy.getChapterId(), "chapterId");
        assertEquals(original.getHadithNumber(), copy.getHadithNumber(), "hadithNumber");
        assertEquals(original.getArabicText(), copy.getArabicText(), "arabicText");
        assertEquals(original.getSourceReference(), copy.getSourceReference(), "sourceReference");
        assertEquals(original.getIsnad(), copy.getIsnad(), "isnad");
        assertEquals(original.getMatn(), copy.getMatn(), "matn");
        assertEquals(original.getNotes(), copy.getNotes(), "notes");
        assertTrue(original.hasSameState(copy));
    }

    @Test
    void modifyingCopyDoesNotModifyOriginal() {
        HadithDTO original = createRecord();
        HadithDTO copy = new HadithDTO(original);
        copy.setId(99);
        assertEquals(10, original.getId());
        assertFalse(original.hasSameState(copy));
    }

    @Test
    void stateComparisonDetectsChangesToEveryField() {
        HadithDTO original = createRecord();
        assertChanged(original, dto -> dto.setId(99));
        assertChanged(original, dto -> dto.setChapterId(100));
        assertChanged(original, dto -> dto.setHadithNumber("Changed hadithNumber"));
        assertChanged(original, dto -> dto.setArabicText("Changed arabicText"));
        assertChanged(original, dto -> dto.setSourceReference("Changed sourceReference"));
        assertChanged(original, dto -> dto.setIsnad("Changed isnad"));
        assertChanged(original, dto -> dto.setMatn("Changed matn"));
        assertChanged(original, dto -> dto.setNotes("Changed notes"));
    }

    private void assertChanged(HadithDTO original, Consumer<HadithDTO> change) {
        HadithDTO copy = new HadithDTO(original);
        change.accept(copy);
        assertFalse(original.hasSameState(copy));
        assertFalse(copy.hasSameState(original));
        assertTrue(original.hasSameState(createRecord()));
    }

    @Test
    void mappingPreservesNullValues() {
        HadithDTO original = createRecord();
        original.setHadithNumber(null);
        original.setArabicText(null);
        original.setSourceReference(null);
        original.setIsnad(null);
        original.setMatn(null);
        original.setNotes(null);
        HadithDTO copy = new HadithDTO(original);
        assertNull(copy.getHadithNumber());
        assertNull(copy.getArabicText());
        assertNull(copy.getSourceReference());
        assertNull(copy.getIsnad());
        assertNull(copy.getMatn());
        assertNull(copy.getNotes());
        assertTrue(original.hasSameState(copy));
        copy.setHadithNumber("");
        assertFalse(original.hasSameState(copy));
    }

    @Test
    void mappingHandlesNullArguments() {
        assertFalse(createRecord().hasSameState(null));
        assertThrows(NullPointerException.class, () -> new HadithDTO(null));
    }

    @Test
    void snapshotPreservesStateAfterSerialization() throws Exception {
        HadithDTO original = createRecord();
        HadithDTO snapshot = new HadithDTO(original);
        HadithDTO restored = roundTrip(snapshot, HadithDTO.class);
        assertNotSame(snapshot, restored);
        assertTrue(snapshot.hasSameState(restored));
        assertTrue(original.hasSameState(restored));
    }
}
