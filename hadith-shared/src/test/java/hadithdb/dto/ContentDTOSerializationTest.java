package hadithdb.dto;

import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.ObjectStreamClass;
import java.io.Serializable;

import org.junit.jupiter.api.Test;

class ContentDTOSerializationTest {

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
    void hadithDTOPreservesAllFields() throws Exception {

        HadithDTO original = new HadithDTO(
                1,
                2,
                "001A",
                "نص الحديث",
                "Book 1, Chapter 2",
                "سند الحديث",
                "متن الحديث",
                "Additional notes"
        );

        HadithDTO restored =
                roundTrip(original, HadithDTO.class);

        assertNotSame(original, restored);

        assertEquals(original.getId(), restored.getId());
        assertEquals(original.getChapterId(),
                restored.getChapterId());
        assertEquals(original.getHadithNumber(),
                restored.getHadithNumber());
        assertEquals(original.getArabicText(),
                restored.getArabicText());
        assertEquals(original.getSourceReference(),
                restored.getSourceReference());
        assertEquals(original.getIsnad(), restored.getIsnad());
        assertEquals(original.getMatn(), restored.getMatn());
        assertEquals(original.getNotes(), restored.getNotes());
    }

    @Test
    void hadithDTOPreservesNullFields() throws Exception {

        HadithDTO original = new HadithDTO(
                1, 2, "001", "نص الحديث",
                null, null, null, null
        );

        HadithDTO restored =
                roundTrip(original, HadithDTO.class);

        assertEquals(1, restored.getId());
        assertEquals(2, restored.getChapterId());
        assertEquals("001", restored.getHadithNumber());
        assertEquals("نص الحديث", restored.getArabicText());

        assertNull(restored.getSourceReference());
        assertNull(restored.getIsnad());
        assertNull(restored.getMatn());
        assertNull(restored.getNotes());
    }

    @Test
    void translationDTOPreservesAllFields() throws Exception {

        TranslationDTO original = new TranslationDTO(
                3,
                1,
                "Urdu",
                "حدیث کا اردو ترجمہ",
                "Translator Name"
        );

        TranslationDTO restored =
                roundTrip(original, TranslationDTO.class);

        assertNotSame(original, restored);

        assertEquals(original.getId(), restored.getId());
        assertEquals(original.getHadithId(),
                restored.getHadithId());
        assertEquals(original.getLanguage(),
                restored.getLanguage());
        assertEquals(original.getTranslatedText(),
                restored.getTranslatedText());
        assertEquals(original.getTranslator(),
                restored.getTranslator());
    }

    @Test
    void translationDTOPreservesNullTranslator()
            throws Exception {

        TranslationDTO original = new TranslationDTO(
                3,
                1,
                "English",
                "English translation",
                null
        );

        TranslationDTO restored =
                roundTrip(original, TranslationDTO.class);

        assertEquals(3, restored.getId());
        assertEquals(1, restored.getHadithId());
        assertEquals("English", restored.getLanguage());
        assertEquals("English translation",
                restored.getTranslatedText());

        assertNull(restored.getTranslator());
    }

    @Test
    void glossaryDTOPreservesBookLevelEntry()
            throws Exception {

        GlossaryEntryDTO original = new GlossaryEntryDTO(
                4,
                2,
                0,
                "علم",
                "علم",
                "کسی چیز کا علم ہونا"
        );

        GlossaryEntryDTO restored =
                roundTrip(original, GlossaryEntryDTO.class);

        assertNotSame(original, restored);

        assertEquals(original.getId(), restored.getId());
        assertEquals(original.getBookId(),
                restored.getBookId());
        assertEquals(0, restored.getChapterId());
        assertEquals(original.getArabicTerm(),
                restored.getArabicTerm());
        assertEquals(original.getUrduMeaning(),
                restored.getUrduMeaning());
        assertEquals(original.getUrduExplanation(),
                restored.getUrduExplanation());
    }

    @Test
    void glossaryDTOPreservesChapterLevelEntry()
            throws Exception {

        GlossaryEntryDTO original = new GlossaryEntryDTO(
                5,
                0,
                3,
                "صبر",
                "صبر",
                null
        );

        GlossaryEntryDTO restored =
                roundTrip(original, GlossaryEntryDTO.class);

        assertEquals(5, restored.getId());
        assertEquals(0, restored.getBookId());
        assertEquals(3, restored.getChapterId());
        assertEquals("صبر", restored.getArabicTerm());
        assertEquals("صبر", restored.getUrduMeaning());

        assertNull(restored.getUrduExplanation());
    }

    @Test
    void contentDTOsHaveExpectedSerialVersionUID() {

        assertEquals(1L, ObjectStreamClass
                .lookup(HadithDTO.class)
                .getSerialVersionUID());

        assertEquals(1L, ObjectStreamClass
                .lookup(TranslationDTO.class)
                .getSerialVersionUID());

        assertEquals(1L, ObjectStreamClass
                .lookup(GlossaryEntryDTO.class)
                .getSerialVersionUID());
    }
}