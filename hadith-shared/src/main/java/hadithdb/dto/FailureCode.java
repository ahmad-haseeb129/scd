package hadithdb.dto;

/** Stable failure identifiers returned by the remote business facade. */
public enum FailureCode {
    VALIDATION_ERROR,
    NOT_FOUND,
    BUSINESS_RULE_VIOLATION,
    CONFLICT,
    LINKS_CHANGED,
    SERVER_ERROR
}