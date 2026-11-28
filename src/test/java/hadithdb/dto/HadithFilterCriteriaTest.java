package hadithdb.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

class HadithFilterCriteriaTest {

    @Test
    void default_hasNoFiltersSourceOrderAndNoBaseSet() {
        HadithFilterCriteria criteria = HadithFilterCriteria.builder().build();
        assertEquals(0, criteria.activeFilterCount());
        assertFalse(criteria.isFiltered());
        assertEquals(HadithSortOrder.SOURCE_ORDER, criteria.getSortOrder());
        assertFalse(criteria.hasBaseSet());
        assertNull(criteria.getBaseHadithIds());
    }

    @Test
    void collectionFilter_setsOnlyTheCollection() {
        HadithFilterCriteria criteria = HadithFilterCriteria.builder().collection(3).build();
        assertEquals(3, criteria.getCollectionId());
        assertEquals(1, criteria.activeFilterCount());
        assertTrue(criteria.isFiltered());
    }

    @Test
    void bookFilter_setsOnlyTheBook() {
        HadithFilterCriteria criteria = HadithFilterCriteria.builder().book(4).build();
        assertEquals(4, criteria.getBookId());
        assertEquals(1, criteria.activeFilterCount());
        assertTrue(criteria.isFiltered());
    }

    @Test
    void chapterFilter_setsOnlyTheChapter() {
        HadithFilterCriteria criteria = HadithFilterCriteria.builder().chapter(5).build();
        assertEquals(5, criteria.getChapterId());
        assertEquals(1, criteria.activeFilterCount());
        assertTrue(criteria.isFiltered());
    }

    @Test
    void narratorFilter_setsOnlyTheNarrator() {
        HadithFilterCriteria criteria = HadithFilterCriteria.builder().narrator(6).build();
        assertEquals(6, criteria.getNarratorId());
        assertEquals(1, criteria.activeFilterCount());
        assertTrue(criteria.isFiltered());
    }

    @Test
    void topicFilter_setsOnlyTheTopic() {
        HadithFilterCriteria criteria = HadithFilterCriteria.builder().topic(7).build();
        assertEquals(7, criteria.getTopicId());
        assertEquals(1, criteria.activeFilterCount());
        assertTrue(criteria.isFiltered());
    }

    @Test
    void gradeFilter_setsOnlyTheGrade() {
        HadithFilterCriteria criteria = HadithFilterCriteria.builder().grade(8).build();
        assertEquals(8, criteria.getGradeId());
        assertEquals(1, criteria.activeFilterCount());
        assertTrue(criteria.isFiltered());
    }

    @Test
    void settingAFilterBackToZero_removesIt() {
        assertFalse(HadithFilterCriteria.builder().narrator(6).narrator(0).build().isFiltered());
    }

    @Test
    void combinedFilters_areAllKeptAndCounted() {
        HadithFilterCriteria criteria = HadithFilterCriteria.builder()
                .collection(1).book(2).chapter(3).narrator(4).topic(5).grade(6).build();
        assertEquals(6, criteria.activeFilterCount());
        assertTrue(criteria.isFiltered());
        assertEquals(1, criteria.getCollectionId());
        assertEquals(2, criteria.getBookId());
        assertEquals(3, criteria.getChapterId());
        assertEquals(4, criteria.getNarratorId());
        assertEquals(5, criteria.getTopicId());
        assertEquals(6, criteria.getGradeId());
    }

    @Test
    void twoFilters_countTwo() {
        assertEquals(2, HadithFilterCriteria.builder().topic(5).grade(6).build().activeFilterCount());
    }

    @Test
    void cleared_removesEveryFilterButKeepsTheSortOrderAndTheBaseSet() {
        HadithFilterCriteria criteria = HadithFilterCriteria.builder()
                .collection(1).book(2).chapter(3).narrator(4).topic(5).grade(6)
                .sortOrder(HadithSortOrder.HADITH_REFERENCE).baseHadithIds(Arrays.asList(10, 20, 30)).build();
        HadithFilterCriteria cleared = criteria.cleared();
        assertFalse(cleared.isFiltered());
        assertEquals(HadithSortOrder.HADITH_REFERENCE, cleared.getSortOrder());
        assertEquals(Arrays.asList(10, 20, 30), cleared.getBaseHadithIds());
    }

    @Test
    void cleared_doesNotChangeTheOriginal() {
        HadithFilterCriteria criteria = HadithFilterCriteria.builder().topic(5).build();
        criteria.cleared();
        assertEquals(5, criteria.getTopicId());
    }

    @Test
    void cleared_ofUnfilteredCriteria_isEqualToIt() {
        HadithFilterCriteria criteria = HadithFilterCriteria.builder().sortOrder(HadithSortOrder.HADITH_REFERENCE).build();
        assertEquals(criteria, criteria.cleared());
    }

    @Test
    void toBuilder_changesACopyAndLeavesTheOriginalAlone() {
        HadithFilterCriteria original = HadithFilterCriteria.builder().collection(1).build();
        HadithFilterCriteria changed = original.toBuilder().book(2).build();
        assertEquals(0, original.getBookId());
        assertEquals(2, changed.getBookId());
        assertEquals(1, changed.getCollectionId());
    }

    @Test
    void sortOrder_canBeSetAndNullGivesTheDefault() {
        assertEquals(HadithSortOrder.HADITH_REFERENCE, HadithFilterCriteria.builder().sortOrder(HadithSortOrder.HADITH_REFERENCE).build().getSortOrder());
        assertEquals(HadithSortOrder.SOURCE_ORDER, HadithFilterCriteria.builder().sortOrder(null).build().getSortOrder());
    }

    @Test
    void changingTheSortOrder_isNotAFilter() {
        HadithFilterCriteria criteria = HadithFilterCriteria.builder().sortOrder(HadithSortOrder.HADITH_REFERENCE).build();
        assertFalse(criteria.isFiltered());
        assertEquals(0, criteria.activeFilterCount());
    }

    @Test
    void emptyBaseSet_isARealEmptySetAndNotTheSameAsNoBaseSet() {
        HadithFilterCriteria criteria = HadithFilterCriteria.builder().baseHadithIds(new ArrayList<Integer>()).build();
        assertTrue(criteria.hasBaseSet());
        assertTrue(criteria.getBaseHadithIds().isEmpty());
        assertNotEquals(HadithFilterCriteria.builder().build(), criteria);
    }

    @Test
    void baseSet_isCopied_soLaterChangesToTheCallersListDoNotLeakIn() {
        List<Integer> ids = new ArrayList<>(Arrays.asList(1, 2));
        HadithFilterCriteria criteria = HadithFilterCriteria.builder().baseHadithIds(ids).build();
        ids.add(3);
        assertEquals(Arrays.asList(1, 2), criteria.getBaseHadithIds());
    }

    @Test
    void baseSet_cannotBeChangedThroughTheGetter() {
        HadithFilterCriteria criteria = HadithFilterCriteria.builder().baseHadithIds(Arrays.asList(1, 2)).build();
        assertThrows(UnsupportedOperationException.class, () -> criteria.getBaseHadithIds().add(3));
    }

    @Test
    void baseSet_keepsTheOrderItWasGiven() {
        assertEquals(Arrays.asList(30, 10, 20), HadithFilterCriteria.builder().baseHadithIds(Arrays.asList(30, 10, 20)).build().getBaseHadithIds());
    }

    @Test
    void toBuilder_keepsTheBaseSet() {
        HadithFilterCriteria criteria = HadithFilterCriteria.builder().baseHadithIds(Arrays.asList(1, 2)).build();
        assertEquals(Arrays.asList(1, 2), criteria.toBuilder().topic(5).build().getBaseHadithIds());
    }

    @Test
    void negativeIds_areRejected() {
        assertThrows(IllegalArgumentException.class, () -> HadithFilterCriteria.builder().collection(-1));
        assertThrows(IllegalArgumentException.class, () -> HadithFilterCriteria.builder().book(-1));
        assertThrows(IllegalArgumentException.class, () -> HadithFilterCriteria.builder().chapter(-1));
        assertThrows(IllegalArgumentException.class, () -> HadithFilterCriteria.builder().narrator(-1));
        assertThrows(IllegalArgumentException.class, () -> HadithFilterCriteria.builder().topic(-1));
        assertThrows(IllegalArgumentException.class, () -> HadithFilterCriteria.builder().grade(-1));
    }

    @Test
    void equalCriteria_areEqualAndHaveTheSameHashCode() {
        HadithFilterCriteria first = HadithFilterCriteria.builder().topic(5).baseHadithIds(Arrays.asList(1, 2)).build();
        HadithFilterCriteria second = HadithFilterCriteria.builder().topic(5).baseHadithIds(Arrays.asList(1, 2)).build();
        assertEquals(first, second);
        assertEquals(first.hashCode(), second.hashCode());
    }

    @Test
    void differentCriteria_areNotEqual() {
        HadithFilterCriteria base = HadithFilterCriteria.builder().topic(5).build();
        assertNotEquals(base, HadithFilterCriteria.builder().topic(6).build());
        assertNotEquals(base, HadithFilterCriteria.builder().topic(5).sortOrder(HadithSortOrder.HADITH_REFERENCE).build());
        assertNotEquals(base, HadithFilterCriteria.builder().topic(5).baseHadithIds(Arrays.asList(1)).build());
        assertNotEquals(base, null);
        assertSame(base, base);
    }

    @Test
    void baseSet_rejectsNonPositiveIds() {
        assertThrows(IllegalArgumentException.class, () -> HadithFilterCriteria.builder().baseHadithIds(Arrays.asList(1, 0)));
        assertThrows(IllegalArgumentException.class, () -> HadithFilterCriteria.builder().baseHadithIds(Arrays.asList(1, -5)));
    }

    @Test
    void baseSet_rejectsNullElements() {
        assertThrows(IllegalArgumentException.class, () -> HadithFilterCriteria.builder().baseHadithIds(Arrays.asList(1, null)));
    }

    @Test
    void builder_copiesBaseSetBeforeBuild() {
        List<Integer> ids = new ArrayList<>(Arrays.asList(1, 2));
        HadithFilterCriteria.Builder builder = HadithFilterCriteria.builder().baseHadithIds(ids);
        ids.add(3);
        assertEquals(Arrays.asList(1, 2), builder.build().getBaseHadithIds());
    }
}
