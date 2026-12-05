package hadithdb.bll;

import static org.junit.jupiter.api.Assertions.*;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import hadithdb.dal.DALFacade;
import hadithdb.dto.*;

class HadithFilterBOTest
{
    private final StubDAL dal = new StubDAL();
    private final HadithFilterBO bo = new HadithFilterBO(dal);
    private final HadithFilterCriteria defaults = HadithFilterCriteria.builder().build();
    private final HadithSummaryDTO first = new HadithSummaryDTO(10, "10", "R1", "C", "English preview", "English", 0.9, "English");
    private final HadithSummaryDTO second = new HadithSummaryDTO(2, "2", "R2", "C", "Urdu preview", "Urdu", 0.7, "Urdu");
    private final List<HadithSummaryDTO> original = Arrays.asList(first, second);

    @Test void sourceOrderAndPreview()
    {
        List<HadithSummaryDTO> rows = bo.filter(defaults);
        assertEquals(Arrays.asList(2, 10), ids(rows));
        assertEquals("Arabic text", rows.get(0).getPreview());
        assertNull(rows.get(0).getScore());
    }

    @Test void referenceOrder()
    {
        assertEquals(Arrays.asList(10, 2), ids(bo.filter(defaults.toBuilder().sortOrder(HadithSortOrder.HADITH_REFERENCE).build())));
    }

    @Test void forwardsCombinedCriteria()
    {
        HadithFilterCriteria c = defaults.toBuilder().collection(1).book(2).chapter(3).narrator(4).topic(5).grade(6).build();
        bo.filter(c);
        assertSame(c, dal.criteria);
    }

    @Test void searchScopeAndOriginalRanking()
    {
        List<HadithSummaryDTO> rows = bo.filter(defaults.toBuilder().topic(5).build(), original, true);
        assertEquals(Arrays.asList(10, 2), dal.criteria.getBaseHadithIds());
        assertEquals(Arrays.asList(10, 2), ids(rows));
        assertSame(first, rows.get(0));
        assertSame(second, rows.get(1));
    }

    @Test void explicitSortPreservesOriginalRows()
    {
        List<HadithSummaryDTO> rows = bo.filter(defaults, original, false);
        assertSame(second, rows.get(0));
        assertSame(first, rows.get(1));
        assertSame(first, original.get(0));
    }

    @Test void noMatchesAndClearRestoreOriginal()
    {
        dal.rows = Collections.emptyList();
        HadithFilterCriteria active = defaults.toBuilder().topic(5).build();
        assertTrue(bo.filter(active, original, true).isEmpty());
        assertEquals(original, bo.filter(active.cleared(), original, true));
        assertEquals(1, dal.calls);
    }

    @Test void emptyBaseNeverQueries()
    {
        assertTrue(bo.filter(defaults.toBuilder().baseHadithIds(Collections.emptyList()).build()).isEmpty());
        assertTrue(bo.filter(defaults, Collections.emptyList(), false).isEmpty());
        assertEquals(0, dal.calls);
    }

    @Test void outsideAndDuplicateMatchesExcluded()
    {
        dal.rows = Arrays.asList(record(2, "R2"), record(2, "R2"), record(99, "R99"));
        assertEquals(Collections.singletonList(second), bo.filter(defaults, original, false));
        assertEquals(Collections.singletonList(second), bo.filter(defaults.toBuilder().topic(5).build(), original, true));
    }

    // ---- each filter type and combinations, without a database (NFR-MT-02 / MT-05) ----
    // The stub answers with fixed rows; the membership rule itself lives in the DAO's SQL and is
    // covered by HadithFilterDatabaseTest. These pin what the business layer does with a filter.

    @Test void eachFilterType_isForwardedAloneAndOnlyItsMatchesAreReturned()
    {
        HadithFilterCriteria[] single = {
            defaults.toBuilder().collection(1).build(),
            defaults.toBuilder().collection(1).book(2).build(),
            defaults.toBuilder().collection(1).book(2).chapter(3).build(),
            defaults.toBuilder().narrator(4).build(),
            defaults.toBuilder().topic(5).build(),
            defaults.toBuilder().grade(6).build(),
        };
        for (HadithFilterCriteria c : single)
        {
            dal.rows = Collections.singletonList(record(2, "R2"));
            List<HadithSummaryDTO> rows = bo.filter(c, original, true);
            assertEquals(c.getCollectionId(), dal.criteria.getCollectionId());
            assertEquals(c.getBookId(), dal.criteria.getBookId());
            assertEquals(c.getChapterId(), dal.criteria.getChapterId());
            assertEquals(c.getNarratorId(), dal.criteria.getNarratorId());
            assertEquals(c.getTopicId(), dal.criteria.getTopicId());
            assertEquals(c.getGradeId(), dal.criteria.getGradeId());
            assertEquals(Collections.singletonList(second), rows, c.toString());
        }
    }

    @Test void combinedFilters_areSentTogetherAndTheResultIsTheirCommonMatches()
    {
        dal.rows = Collections.singletonList(record(10, "R1"));
        HadithFilterCriteria both = defaults.toBuilder().narrator(4).topic(5).grade(6).build();
        List<HadithSummaryDTO> rows = bo.filter(both, original, true);
        assertEquals(4, dal.criteria.getNarratorId());
        assertEquals(5, dal.criteria.getTopicId());
        assertEquals(6, dal.criteria.getGradeId());
        assertEquals(Arrays.asList(10, 2), dal.criteria.getBaseHadithIds());
        assertEquals(Collections.singletonList(first), rows);
    }

    @Test void resultCount_isTheNumberOfMatchingRowsInsideTheCurrentSet()
    {
        dal.rows = Arrays.asList(record(10, "R1"), record(2, "R2"), record(99, "R99"));
        assertEquals(2, bo.filter(defaults.toBuilder().topic(5).build(), original, true).size());
        dal.rows = Collections.singletonList(record(2, "R2"));
        assertEquals(1, bo.filter(defaults.toBuilder().topic(5).build(), original, true).size());
    }

    @Test void invalidHierarchyRejected()
    {
        assertThrows(ValidationException.class, () -> bo.filter(defaults.toBuilder().book(2).build()));
        assertThrows(ValidationException.class, () -> bo.filter(defaults.toBuilder().collection(1).book(9).build()));
        assertThrows(ValidationException.class, () -> bo.filter(defaults.toBuilder().chapter(3).build()));
        assertEquals(0, dal.calls);
    }

    @Test void missingFilterDefinitionsRejected()
    {
        assertThrows(ValidationException.class, () -> bo.filter(defaults.toBuilder().collection(9).build()));
        assertThrows(ValidationException.class, () -> bo.filter(defaults.toBuilder().narrator(9).build()));
        assertThrows(ValidationException.class, () -> bo.filter(defaults.toBuilder().topic(9).build()));
        assertThrows(ValidationException.class, () -> bo.filter(defaults.toBuilder().grade(9).build()));
        assertEquals(0, dal.calls);
    }

    @Test void facadeExposesStableFilterBO()
    {
        BLLFacade facade = new BLLFacade(dal);
        assertSame(facade.filter(), facade.filter());
        assertEquals(Arrays.asList(2, 10), ids(facade.filter().filter(defaults)));
    }

    @Test void nullCriteriaRejected()
    {
        assertThrows(ValidationException.class, () -> bo.filter(null));
    }

    private static List<Integer> ids(List<HadithSummaryDTO> rows)
    {
        return rows.stream().map(HadithSummaryDTO::getHadithId).collect(Collectors.toList());
    }

    private static SearchRecordDTO record(int id, String ref)
    {
        return new SearchRecordDTO(id, String.valueOf(id), ref, "Arabic text", "C", 1, "B", 1, "Ch");
    }

    private static class StubDAL extends DALFacade
    {
        private List<SearchRecordDTO> rows = Arrays.asList(record(10, "R1"), record(2, "R2"));
        private HadithFilterCriteria criteria;
        private int calls;
        StubDAL() { super(null, null, null, null, null, null, null); }
        @Override public List<SearchRecordDTO> findMatchingHadith(HadithFilterCriteria c) { criteria = c; calls++; return rows; }
        @Override public boolean collectionExists(int id) { return id == 1; }
        @Override public BookDTO getBookById(int id) { return id == 2 ? new BookDTO(2, 1, 1, "B", "") : null; }
        @Override public ChapterDTO getChapterById(int id) { return id == 3 ? new ChapterDTO(3, 2, 1, "Ch", "") : null; }
        @Override public boolean narratorExists(int id) { return id == 4; }
        @Override public boolean topicExists(int id) { return id == 5; }
        @Override public boolean gradeDefinitionExists(int id) { return id == 6; }
    }
}
