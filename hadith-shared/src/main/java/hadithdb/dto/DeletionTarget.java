package hadithdb.dto;

/**
 * Entity types supported by the remote deletion contract.
 */
public enum DeletionTarget {

    COLLECTION,
    BOOK,
    CHAPTER,
    HADITH,
    TRANSLATION,
    GLOSSARY_ENTRY,
    NARRATOR,
    TOPIC,
    GRADE_DEFINITION,
    HADITH_NARRATOR,
    HADITH_TOPIC,
    HADITH_GRADE
}