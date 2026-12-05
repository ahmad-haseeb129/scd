package hadithdb.bll;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import hadithdb.dto.HadithSortOrder;
import hadithdb.dto.SearchRecordDTO;

/**
 * The two orders a Hadith result set can be shown in (UC-10). Pure logic: no database, no UI,
 * and it never changes the list it is given.
 *
 * SOURCE_ORDER: collection name, book number, chapter number, Hadith number (natural), Hadith id.
 * HADITH_REFERENCE: source reference (natural), and for equal references the source order above.
 *
 * Every order ends with the Hadith id, so two different Hadith are never "equal" and the same
 * data always gives the same order (NFR-RL-03).
 */
public final class HadithOrdering
{
    private static final Comparator<SearchRecordDTO> SOURCE_ORDER = Comparator
            .comparing(SearchRecordDTO::getCollectionName, NaturalOrder::compare)
            .thenComparingInt(SearchRecordDTO::getBookNumber)
            .thenComparingInt(SearchRecordDTO::getChapterNumber)
            .thenComparing(SearchRecordDTO::getHadithNumber, NaturalOrder::compare)
            .thenComparingInt(SearchRecordDTO::getHadithId);

    private static final Comparator<SearchRecordDTO> HADITH_REFERENCE = Comparator
            .comparing(SearchRecordDTO::getSourceReference, NaturalOrder::compare)
            .thenComparing(SOURCE_ORDER);

    private HadithOrdering()
    {
    }

    /** The comparator for an order. Null gives the default, source order. */
    public static Comparator<SearchRecordDTO> comparator(HadithSortOrder order)
    {
        return order == HadithSortOrder.HADITH_REFERENCE ? HADITH_REFERENCE : SOURCE_ORDER;
    }

    /** A new, sorted list. The given list is not changed, and null gives an empty list. */
    public static List<SearchRecordDTO> sorted(List<SearchRecordDTO> rows, HadithSortOrder order)
    {
        List<SearchRecordDTO> result = rows == null ? new ArrayList<SearchRecordDTO>() : new ArrayList<>(rows);
        result.sort(comparator(order));
        return result;
    }
}
