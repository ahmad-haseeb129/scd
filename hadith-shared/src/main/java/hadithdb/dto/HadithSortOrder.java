package hadithdb.dto;

/**
 * How a Hadith result set is ordered (UC-10).
 * SOURCE_ORDER: collection, book number, chapter number,
 * then natural Hadith number.
 * HADITH_REFERENCE: natural ordering of the source reference.
 * Equal entries have deterministic tie-breakers in HadithOrdering.
 */
public enum HadithSortOrder {
    SOURCE_ORDER,
    HADITH_REFERENCE
}