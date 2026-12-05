package hadithdb.dto;

import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.ObjectStreamClass;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

class FilterDTOSerializationTest {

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
    void filterCriteriaPreservesAllFields()
            throws Exception {

        HadithFilterCriteria original =
                HadithFilterCriteria.builder()
                        .collection(1)
                        .book(2)
                        .chapter(3)
                        .narrator(4)
                        .topic(5)
                        .grade(6)
                        .sortOrder(
                                HadithSortOrder.HADITH_REFERENCE)
                        .baseHadithIds(List.of(30, 10, 20))
                        .build();

        HadithFilterCriteria restored =
                roundTrip(original,
                        HadithFilterCriteria.class);

        assertNotSame(original, restored);

        assertEquals(1, restored.getCollectionId());
        assertEquals(2, restored.getBookId());
        assertEquals(3, restored.getChapterId());
        assertEquals(4, restored.getNarratorId());
        assertEquals(5, restored.getTopicId());
        assertEquals(6, restored.getGradeId());

        assertSame(HadithSortOrder.HADITH_REFERENCE,
                restored.getSortOrder());

        assertEquals(List.of(30, 10, 20),
                restored.getBaseHadithIds());

        assertTrue(restored.hasBaseSet());
        assertTrue(restored.isFiltered());
        assertEquals(6, restored.activeFilterCount());

        assertEquals(original, restored);
        assertEquals(original.hashCode(),
                restored.hashCode());
    }

    @Test
    void filterCriteriaPreservesDefaultValues()
            throws Exception {

        HadithFilterCriteria original =
                HadithFilterCriteria.builder().build();

        HadithFilterCriteria restored =
                roundTrip(original,
                        HadithFilterCriteria.class);

        assertEquals(0, restored.getCollectionId());
        assertEquals(0, restored.getBookId());
        assertEquals(0, restored.getChapterId());
        assertEquals(0, restored.getNarratorId());
        assertEquals(0, restored.getTopicId());
        assertEquals(0, restored.getGradeId());

        assertFalse(restored.isFiltered());
        assertFalse(restored.hasBaseSet());
        assertNull(restored.getBaseHadithIds());

        assertSame(HadithSortOrder.SOURCE_ORDER,
                restored.getSortOrder());
    }

    @Test
    void filterCriteriaPreservesEmptyBaseSet()
            throws Exception {

        HadithFilterCriteria original =
                HadithFilterCriteria.builder()
                        .baseHadithIds(List.of())
                        .build();

        HadithFilterCriteria restored =
                roundTrip(original,
                        HadithFilterCriteria.class);

        assertTrue(restored.hasBaseSet());
        assertNotNull(restored.getBaseHadithIds());
        assertTrue(restored.getBaseHadithIds().isEmpty());

        assertNotEquals(
                HadithFilterCriteria.builder().build(),
                restored);
    }

    @Test
    void filterCriteriaPreservesUnmodifiableBaseSet()
            throws Exception {

        List<Integer> ids =
                new ArrayList<>(List.of(10, 20));

        HadithFilterCriteria original =
                HadithFilterCriteria.builder()
                        .baseHadithIds(ids)
                        .build();

        ids.add(30);

        HadithFilterCriteria restored =
                roundTrip(original,
                        HadithFilterCriteria.class);

        assertEquals(List.of(10, 20),
                restored.getBaseHadithIds());

        assertThrows(
                UnsupportedOperationException.class,
                () -> restored.getBaseHadithIds().add(40));
    }

    @Test
    void restoredCriteriaCanBeCleared()
            throws Exception {

        HadithFilterCriteria original =
                HadithFilterCriteria.builder()
                        .collection(1)
                        .book(2)
                        .narrator(3)
                        .sortOrder(
                                HadithSortOrder.HADITH_REFERENCE)
                        .baseHadithIds(List.of(10, 20))
                        .build();

        HadithFilterCriteria restored =
                roundTrip(original,
                        HadithFilterCriteria.class);

        HadithFilterCriteria cleared = restored.cleared();

        assertFalse(cleared.isFiltered());
        assertEquals(0, cleared.activeFilterCount());

        assertSame(HadithSortOrder.HADITH_REFERENCE,
                cleared.getSortOrder());

        assertEquals(List.of(10, 20),
                cleared.getBaseHadithIds());

        assertTrue(restored.isFiltered());
    }

    @Test
    void restoredCriteriaSupportsToBuilder()
            throws Exception {

        HadithFilterCriteria original =
                HadithFilterCriteria.builder()
                        .collection(1)
                        .topic(5)
                        .baseHadithIds(List.of(10, 20))
                        .build();

        HadithFilterCriteria restored =
                roundTrip(original,
                        HadithFilterCriteria.class);

        HadithFilterCriteria changed =
                restored.toBuilder()
                        .topic(9)
                        .build();

        assertEquals(5, restored.getTopicId());
        assertEquals(9, changed.getTopicId());

        assertEquals(1, changed.getCollectionId());

        assertEquals(List.of(10, 20),
                changed.getBaseHadithIds());
    }

    @Test
    void allSortOrdersSupportSerialization()
            throws Exception {

        for (HadithSortOrder order
                : HadithSortOrder.values()) {

            HadithSortOrder restored =
                    roundTrip(order, HadithSortOrder.class);

            assertSame(order, restored);
        }
    }

    @Test
    void filterCriteriaHasExpectedSerialVersionUID() {

        assertEquals(1L, ObjectStreamClass
                .lookup(HadithFilterCriteria.class)
                .getSerialVersionUID());
    }
}