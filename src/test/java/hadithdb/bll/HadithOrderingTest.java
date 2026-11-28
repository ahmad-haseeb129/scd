package hadithdb.bll;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Test;

import hadithdb.dto.HadithSortOrder;
import hadithdb.dto.SearchRecordDTO;

class HadithOrderingTest {

    // ---------- source order ----------

    @Test
    void sourceOrder_collectionThenBookThenChapterThenHadithNumber() {
        List<SearchRecordDTO> rows = Arrays.asList(
                record(1, "1", "ref", "Muslim", 1, 1),
                record(2, "1", "ref", "Bukhari", 2, 1),
                record(3, "1", "ref", "Bukhari", 1, 2),
                record(4, "1", "ref", "Bukhari", 1, 1));

        assertEquals(Arrays.asList(4, 3, 2, 1), ids(HadithOrdering.sorted(rows, HadithSortOrder.SOURCE_ORDER)));
    }

    @Test
    void sourceOrder_hadithNumbersInsideAChapter_areInNaturalOrder() {
        List<SearchRecordDTO> rows = Arrays.asList(
                record(1, "1234a", "ref", "C", 1, 1),
                record(2, "10", "ref", "C", 1, 1),
                record(3, "2", "ref", "C", 1, 1),
                record(4, "1", "ref", "C", 1, 1));

        assertEquals(Arrays.asList(4, 3, 2, 1), ids(HadithOrdering.sorted(rows, HadithSortOrder.SOURCE_ORDER)));
    }

    @Test
    void sourceOrder_bookAndChapterNumbersAreComparedAsNumbers() {
        List<SearchRecordDTO> rows = Arrays.asList(
                record(1, "1", "ref", "C", 10, 1),
                record(2, "1", "ref", "C", 2, 1),
                record(3, "1", "ref", "C", 2, 10),
                record(4, "1", "ref", "C", 2, 2));

        assertEquals(Arrays.asList(2, 4, 3, 1), ids(HadithOrdering.sorted(rows, HadithSortOrder.SOURCE_ORDER)));
    }

    @Test
    void sourceOrder_collectionNamesIgnoreCase() {
        List<SearchRecordDTO> rows = Arrays.asList(
                record(1, "1", "ref", "bukhari", 2, 1),
                record(2, "1", "ref", "Bukhari", 1, 1));

        assertEquals(Arrays.asList(2, 1), ids(HadithOrdering.sorted(rows, HadithSortOrder.SOURCE_ORDER)));
    }

    @Test
    void sourceOrder_everythingEqual_fallsBackToTheHadithId() {
        List<SearchRecordDTO> rows = Arrays.asList(
                record(9, "1", "ref", "C", 1, 1),
                record(3, "1", "ref", "C", 1, 1),
                record(5, "1", "ref", "C", 1, 1));

        assertEquals(Arrays.asList(3, 5, 9), ids(HadithOrdering.sorted(rows, HadithSortOrder.SOURCE_ORDER)));
    }

    // ---------- Hadith reference order ----------

    @Test
    void referenceOrder_sortsTheReferenceTextNaturally() {
        List<SearchRecordDTO> rows = Arrays.asList(
                record(1, "1", "Bukhari 10", "C", 1, 1),
                record(2, "2", "Bukhari 2", "C", 1, 1),
                record(3, "3", "Bukhari 1", "C", 1, 1));

        assertEquals(Arrays.asList(3, 2, 1), ids(HadithOrdering.sorted(rows, HadithSortOrder.HADITH_REFERENCE)));
    }

    @Test
    void referenceOrder_ignoresTheHierarchy() {
        List<SearchRecordDTO> rows = Arrays.asList(
                record(1, "1", "A 1", "Z collection", 9, 9),
                record(2, "2", "B 1", "A collection", 1, 1));

        assertEquals(Arrays.asList(1, 2), ids(HadithOrdering.sorted(rows, HadithSortOrder.HADITH_REFERENCE)));
        assertEquals(Arrays.asList(2, 1), ids(HadithOrdering.sorted(rows, HadithSortOrder.SOURCE_ORDER)));
    }

    @Test
    void referenceOrder_equalReferences_useTheSourceOrder() {
        List<SearchRecordDTO> rows = Arrays.asList(
                record(1, "1", "same", "C", 2, 1),
                record(2, "1", "same", "C", 1, 5),
                record(3, "1", "same", "C", 1, 2));

        assertEquals(Arrays.asList(3, 2, 1), ids(HadithOrdering.sorted(rows, HadithSortOrder.HADITH_REFERENCE)));
    }

    // ---------- default, input and determinism ----------

    @Test
    void nullSortOrder_givesSourceOrder() {
        List<SearchRecordDTO> rows = Arrays.asList(
                record(1, "2", "ref", "C", 1, 1),
                record(2, "1", "ref", "C", 1, 1));

        assertEquals(ids(HadithOrdering.sorted(rows, HadithSortOrder.SOURCE_ORDER)),
                ids(HadithOrdering.sorted(rows, null)));
    }

    @Test
    void sorted_returnsANewListAndLeavesTheInputAlone() {
        List<SearchRecordDTO> rows = new ArrayList<>(Arrays.asList(
                record(1, "2", "ref", "C", 1, 1),
                record(2, "1", "ref", "C", 1, 1)));

        List<SearchRecordDTO> result = HadithOrdering.sorted(rows, HadithSortOrder.SOURCE_ORDER);

        assertNotSame(rows, result);
        assertEquals(Arrays.asList(1, 2), ids(rows));
        assertEquals(Arrays.asList(2, 1), ids(result));
    }

    @Test
    void sorted_nullOrEmptyInput_givesAnEmptyList() {
        assertTrue(HadithOrdering.sorted(null, HadithSortOrder.SOURCE_ORDER).isEmpty());
        assertTrue(HadithOrdering.sorted(new ArrayList<SearchRecordDTO>(), HadithSortOrder.HADITH_REFERENCE).isEmpty());
    }

    @Test
    void sorting_anyShuffleOfTheSameRows_givesTheSameOrderEveryTime() {
        List<SearchRecordDTO> rows = new ArrayList<>();
        for (int id = 1; id <= 40; id++) {
            rows.add(record(id, String.valueOf(id % 7), "Ref " + (id % 5), "C" + (id % 2), 1 + id % 3, 1 + id % 4));
        }
        List<Integer> bySource = ids(HadithOrdering.sorted(rows, HadithSortOrder.SOURCE_ORDER));
        List<Integer> byReference = ids(HadithOrdering.sorted(rows, HadithSortOrder.HADITH_REFERENCE));

        for (long seed = 1; seed <= 5; seed++) {
            List<SearchRecordDTO> shuffled = new ArrayList<>(rows);
            Collections.shuffle(shuffled, new Random(seed));

            assertEquals(bySource, ids(HadithOrdering.sorted(shuffled, HadithSortOrder.SOURCE_ORDER)));
            assertEquals(byReference, ids(HadithOrdering.sorted(shuffled, HadithSortOrder.HADITH_REFERENCE)));
        }
    }

    // ---------- helpers ----------

    private static SearchRecordDTO record(int id, String number, String reference, String collection, int book, int chapter) {
        return new SearchRecordDTO(id, number, reference, "Arabic text", collection, book, "Book " + book, chapter, "Chapter " + chapter);
    }

    private static List<Integer> ids(List<SearchRecordDTO> rows) {
        List<Integer> ids = new ArrayList<>();
        for (SearchRecordDTO row : rows) {
            ids.add(row.getHadithId());
        }
        return ids;
    }
}
