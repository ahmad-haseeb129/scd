package hadithdb.dto;

import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.ObjectStreamClass;
import java.io.Serializable;

import org.junit.jupiter.api.Test;

class ReaderDTOSerializationTest {

    private <T extends Serializable> T roundTrip(
            T original, Class<T> type) throws Exception {

        ByteArrayOutputStream buffer =
                new ByteArrayOutputStream();

        try (ObjectOutputStream output =
                     new ObjectOutputStream(buffer)) {

            output.writeObject(original);
        }

        try (ObjectInputStream input =
                     new ObjectInputStream(
                             new ByteArrayInputStream(
                                     buffer.toByteArray()))) {

            return type.cast(input.readObject());
        }
    }

    @Test
    void deletionImpactPreservesAllFields() throws Exception {

        DeletionImpactDTO original =
                new DeletionImpactDTO(2, 5, 1, 25, 50);

        original.setHadithAssociations(3);

        DeletionImpactDTO restored =
                roundTrip(original, DeletionImpactDTO.class);

        assertNotSame(original, restored);

        assertEquals(2, restored.getBooks());
        assertEquals(5, restored.getChapters());
        assertEquals(1, restored.getGlossaryEntries());
        assertEquals(25, restored.getHadith());
        assertEquals(50, restored.getTranslations());
        assertEquals(3, restored.getHadithAssociations());

        assertFalse(restored.isEmpty());

        assertEquals(original.describe(),
                restored.describe());
    }

    @Test
    void deletionImpactPreservesEmptyState() throws Exception {

        DeletionImpactDTO restored =
                roundTrip(new DeletionImpactDTO(),
                        DeletionImpactDTO.class);

        assertEquals(0, restored.getBooks());
        assertEquals(0, restored.getChapters());
        assertEquals(0, restored.getGlossaryEntries());
        assertEquals(0, restored.getHadith());
        assertEquals(0, restored.getTranslations());
        assertEquals(0, restored.getHadithAssociations());

        assertTrue(restored.isEmpty());
        assertEquals("nothing else", restored.describe());
    }

    @Test
    void deletionImpactPreservesAssociationCount()
            throws Exception {

        DeletionImpactDTO original =
                new DeletionImpactDTO(1);

        DeletionImpactDTO restored =
                roundTrip(original, DeletionImpactDTO.class);

        assertEquals(1, restored.getHadithAssociations());
        assertFalse(restored.isEmpty());

        assertEquals("1 hadith association",
                restored.describe());
    }

    @Test
    void browseRowPreservesAllFields() throws Exception {

        BrowseRow original = new BrowseRow(
                4,
                "001A",
                "كتاب الإيمان",
                "ایمان"
        );

        BrowseRow restored =
                roundTrip(original, BrowseRow.class);

        assertNotSame(original, restored);

        assertEquals(4, restored.getId());
        assertEquals("001A", restored.getNumber());
        assertEquals("كتاب الإيمان", restored.getTitle());
        assertEquals("ایمان", restored.getDetail());
    }

    @Test
    void browseRowPreservesEmptyText() throws Exception {

        BrowseRow original =
                new BrowseRow(5, null, null);

        BrowseRow restored =
                roundTrip(original, BrowseRow.class);

        assertEquals(5, restored.getId());
        assertEquals("", restored.getNumber());
        assertEquals("", restored.getTitle());
        assertEquals("", restored.getDetail());
    }

    @Test
    void hadithSummaryPreservesAllFields() throws Exception {

        HadithSummaryDTO original =
                new HadithSummaryDTO(
                        6,
                        "001A",
                        "Ref",
                        "Book > Chapter",
                        "  نص الحديث  ",
                        "Arabic",
                        0.85,
                        "Arabic"
                );

        HadithSummaryDTO restored =
                roundTrip(original, HadithSummaryDTO.class);

        assertNotSame(original, restored);

        assertEquals(6, restored.getHadithId());
        assertEquals("001A", restored.getHadithNumber());
        assertEquals("Ref", restored.getSourceReference());
        assertEquals("Book > Chapter",
                restored.getLocation());

        assertEquals("  نص الحديث  ",
                restored.getPreview());

        assertEquals("Arabic", restored.getLanguage());

        assertEquals(Double.valueOf(0.85),
                restored.getScore());

        assertEquals("Arabic", restored.getMatchedIn());
    }

    @Test
    void hadithSummaryPreservesNullScoreAndEmptyText()
            throws Exception {

        HadithSummaryDTO original =
                new HadithSummaryDTO(
                        7,
                        null,
                        null,
                        null,
                        null,
                        null,
                        null,
                        null
                );

        HadithSummaryDTO restored =
                roundTrip(original, HadithSummaryDTO.class);

        assertEquals(7, restored.getHadithId());
        assertEquals("", restored.getHadithNumber());
        assertEquals("", restored.getSourceReference());
        assertEquals("", restored.getLocation());
        assertEquals("", restored.getPreview());
        assertEquals("", restored.getLanguage());
        assertEquals("", restored.getMatchedIn());

        assertNull(restored.getScore());
    }

    @Test
    void readerDTOsHaveExpectedSerialVersionUID() {

        assertEquals(1L, ObjectStreamClass
                .lookup(DeletionImpactDTO.class)
                .getSerialVersionUID());

        assertEquals(1L, ObjectStreamClass
                .lookup(BrowseRow.class)
                .getSerialVersionUID());

        assertEquals(1L, ObjectStreamClass
                .lookup(HadithSummaryDTO.class)
                .getSerialVersionUID());
    }
}