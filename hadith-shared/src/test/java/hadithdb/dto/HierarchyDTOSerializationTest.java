package hadithdb.dto;

import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.ObjectStreamClass;
import java.io.Serializable;

import org.junit.jupiter.api.Test;

class HierarchyDTOSerializationTest {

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
    void collectionDTOPreservesAllFields() throws Exception {

        CollectionDTO original = new CollectionDTO(
                1,
                "صحيح البخاري",
                "محمد بن إسماعيل",
                "Hadith collection",
                "First edition",
                "Lahore"
        );

        CollectionDTO restored =
                roundTrip(original, CollectionDTO.class);

        assertNotSame(original, restored);

        assertEquals(original.getId(), restored.getId());
        assertEquals(original.getName(), restored.getName());
        assertEquals(original.getCompiler(), restored.getCompiler());
        assertEquals(original.getDescription(), restored.getDescription());
        assertEquals(original.getEdition(), restored.getEdition());
        assertEquals(original.getPublicationInfo(),
                restored.getPublicationInfo());
    }

    @Test
    void collectionDTOPreservesNullFields() throws Exception {

        CollectionDTO original = new CollectionDTO(
                1, "Sahih al-Bukhari",
                null, null, null, null
        );

        CollectionDTO restored =
                roundTrip(original, CollectionDTO.class);

        assertEquals(1, restored.getId());
        assertEquals("Sahih al-Bukhari", restored.getName());
        assertNull(restored.getCompiler());
        assertNull(restored.getDescription());
        assertNull(restored.getEdition());
        assertNull(restored.getPublicationInfo());
    }

    @Test
    void bookDTOPreservesAllFields() throws Exception {

        BookDTO original = new BookDTO(
                2,
                1,
                3,
                "كتاب الإيمان",
                "ایمان کا بیان"
        );

        BookDTO restored =
                roundTrip(original, BookDTO.class);

        assertNotSame(original, restored);

        assertEquals(original.getId(), restored.getId());
        assertEquals(original.getCollectionId(),
                restored.getCollectionId());
        assertEquals(original.getBookNumber(),
                restored.getBookNumber());
        assertEquals(original.getTitle(), restored.getTitle());
        assertEquals(original.getDescription(),
                restored.getDescription());
    }

    @Test
    void bookDTOPreservesDefaultValues() throws Exception {

        BookDTO restored =
                roundTrip(new BookDTO(), BookDTO.class);

        assertEquals(0, restored.getId());
        assertEquals(0, restored.getCollectionId());
        assertEquals(0, restored.getBookNumber());
        assertNull(restored.getTitle());
        assertNull(restored.getDescription());
    }

    @Test
    void chapterDTOPreservesAllFields() throws Exception {

        ChapterDTO original = new ChapterDTO(
                4,
                2,
                5,
                "باب الإيمان",
                "ایمان کا باب"
        );

        ChapterDTO restored =
                roundTrip(original, ChapterDTO.class);

        assertNotSame(original, restored);

        assertEquals(original.getId(), restored.getId());
        assertEquals(original.getBookId(), restored.getBookId());
        assertEquals(original.getChapterNumber(),
                restored.getChapterNumber());
        assertEquals(original.getTitle(), restored.getTitle());
        assertEquals(original.getDescription(),
                restored.getDescription());
    }

    @Test
    void chapterDTOPreservesDefaultValues() throws Exception {

        ChapterDTO restored =
                roundTrip(new ChapterDTO(), ChapterDTO.class);

        assertEquals(0, restored.getId());
        assertEquals(0, restored.getBookId());
        assertEquals(0, restored.getChapterNumber());
        assertNull(restored.getTitle());
        assertNull(restored.getDescription());
    }

    @Test
    void hierarchyDTOsHaveExpectedSerialVersionUID() {

        assertEquals(1L, ObjectStreamClass
                .lookup(CollectionDTO.class)
                .getSerialVersionUID());

        assertEquals(1L, ObjectStreamClass
                .lookup(BookDTO.class)
                .getSerialVersionUID());

        assertEquals(1L, ObjectStreamClass
                .lookup(ChapterDTO.class)
                .getSerialVersionUID());
    }
}