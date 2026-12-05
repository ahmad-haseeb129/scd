package hadithdb.dto;

import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.ObjectStreamClass;
import java.io.Serializable;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

class CompositeDTOSerializationTest {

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

    private HadithDTO createHadith() {

        return new HadithDTO(
                1,
                2,
                "001A",
                "نص الحديث",
                "Book 1, Chapter 2",
                "سند الحديث",
                "متن الحديث",
                null
        );
    }

    private TranslationDTO createTranslation() {

        return new TranslationDTO(
                3,
                1,
                "Urdu",
                "حدیث کا اردو ترجمہ",
                null
        );
    }

    private HadithDetailsDTO createDetails() {

        return new HadithDetailsDTO(
                createHadith(),
                "Sahih al-Bukhari",
                "Book of Faith",
                "Chapter 1",
                List.of(createTranslation()),
                List.of("Narrator 1", "Narrator 2"),
                List.of("Faith", "Prayer"),
                List.of(
                        new HadithDetailsDTO.Grade(
                                "Sahih",
                                "Grading Authority",
                                "Reference 1")
                )
        );
    }

    private void assertHadithFields(
            HadithDTO original, HadithDTO restored) {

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
        assertEquals(original.getIsnad(),
                restored.getIsnad());
        assertEquals(original.getMatn(),
                restored.getMatn());
        assertEquals(original.getNotes(),
                restored.getNotes());
    }

    private void assertTranslationFields(
            TranslationDTO original,
            TranslationDTO restored) {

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
    void hadithDetailsPreservesCompleteObjectGraph()
            throws Exception {

        HadithDetailsDTO original = createDetails();

        HadithDetailsDTO restored =
                roundTrip(original, HadithDetailsDTO.class);

        assertNotSame(original, restored);

        assertHadithFields(original.getHadith(),
                restored.getHadith());

        assertEquals(original.getCollection(),
                restored.getCollection());
        assertEquals(original.getBook(),
                restored.getBook());
        assertEquals(original.getChapter(),
                restored.getChapter());

        assertEquals(1, restored.getTranslations().size());

        assertTranslationFields(
                original.getTranslations().get(0),
                restored.getTranslations().get(0));

        assertEquals(original.getNarrators(),
                restored.getNarrators());

        assertEquals(original.getTopics(),
                restored.getTopics());

        assertEquals(1, restored.getGrades().size());

        HadithDetailsDTO.Grade grade =
                restored.getGrades().get(0);

        assertNotSame(original.getGrades().get(0), grade);

        assertEquals("Sahih", grade.getLabel());
        assertEquals("Grading Authority",
                grade.getAuthority());
        assertEquals("Reference 1", grade.getCitation());
    }

    @Test
    void hadithDetailsPreservesEmptyCollections()
            throws Exception {

        HadithDetailsDTO original =
                new HadithDetailsDTO(
                        createHadith(),
                        "Collection",
                        "Book",
                        "Chapter",
                        List.of(),
                        List.of(),
                        List.of(),
                        List.of()
                );

        HadithDetailsDTO restored =
                roundTrip(original, HadithDetailsDTO.class);

        assertTrue(restored.getTranslations().isEmpty());
        assertTrue(restored.getNarrators().isEmpty());
        assertTrue(restored.getTopics().isEmpty());
        assertTrue(restored.getGrades().isEmpty());
    }

    @Test
    void hadithDetailsPreservesUnmodifiableCollections()
            throws Exception {

        HadithDetailsDTO restored =
                roundTrip(createDetails(),
                        HadithDetailsDTO.class);

        assertThrows(
                UnsupportedOperationException.class,
                () -> restored.getTranslations()
                        .add(createTranslation()));

        assertThrows(
                UnsupportedOperationException.class,
                () -> restored.getNarrators()
                        .add("Another narrator"));

        assertThrows(
                UnsupportedOperationException.class,
                () -> restored.getTopics()
                        .add("Another topic"));

        assertThrows(
                UnsupportedOperationException.class,
                () -> restored.getGrades().clear());
    }

    @Test
    void nestedGradePreservesNullCitation()
            throws Exception {

        HadithDetailsDTO.Grade original =
                new HadithDetailsDTO.Grade(
                        "صحیح",
                        "محدث",
                        null
                );

        HadithDetailsDTO.Grade restored =
                roundTrip(original,
                        HadithDetailsDTO.Grade.class);

        assertNotSame(original, restored);

        assertEquals("صحیح", restored.getLabel());
        assertEquals("محدث", restored.getAuthority());
        assertNull(restored.getCitation());
    }

    @Test
    void dailyHadithPreservesCompleteObjectGraph()
            throws Exception {

        DailyHadithViewDTO original =
                new DailyHadithViewDTO(
                        LocalDate.of(2024, 2, 29),
                        createHadith(),
                        List.of(createTranslation())
                );

        DailyHadithViewDTO restored =
                roundTrip(original,
                        DailyHadithViewDTO.class);

        assertNotSame(original, restored);

        assertEquals(original.getSelectionDate(),
                restored.getSelectionDate());

        assertHadithFields(original.getHadith(),
                restored.getHadith());

        assertEquals(1, restored.getTranslations().size());

        assertTranslationFields(
                original.getTranslations().get(0),
                restored.getTranslations().get(0));
    }

    @Test
    void dailyHadithPreservesEmptyTranslations()
            throws Exception {

        DailyHadithViewDTO original =
                new DailyHadithViewDTO(
                        LocalDate.of(2024, 2, 29),
                        createHadith(),
                        List.of()
                );

        DailyHadithViewDTO restored =
                roundTrip(original,
                        DailyHadithViewDTO.class);

        assertTrue(restored.getTranslations().isEmpty());
    }

    @Test
    void dailyHadithPreservesUnmodifiableTranslations()
            throws Exception {

        DailyHadithViewDTO original =
                new DailyHadithViewDTO(
                        LocalDate.of(2024, 2, 29),
                        createHadith(),
                        List.of(createTranslation())
                );

        DailyHadithViewDTO restored =
                roundTrip(original,
                        DailyHadithViewDTO.class);

        assertThrows(
                UnsupportedOperationException.class,
                () -> restored.getTranslations().clear());
    }

    @Test
    void compositeDTOsHaveExpectedSerialVersionUID() {

        assertEquals(1L, ObjectStreamClass
                .lookup(HadithDetailsDTO.class)
                .getSerialVersionUID());

        assertEquals(1L, ObjectStreamClass
                .lookup(HadithDetailsDTO.Grade.class)
                .getSerialVersionUID());

        assertEquals(1L, ObjectStreamClass
                .lookup(DailyHadithViewDTO.class)
                .getSerialVersionUID());
    }
}