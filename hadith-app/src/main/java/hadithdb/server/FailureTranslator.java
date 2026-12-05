package hadithdb.server;

import java.util.logging.Level;
import java.util.logging.Logger;

import hadithdb.bll.ValidationException;
import hadithdb.dto.FailureCode;
import hadithdb.dto.FailureDTO;
import hadithdb.exception.ConstraintViolationException;
import hadithdb.exception.DataAccessException;
import hadithdb.exception.LinksChangedException;
import hadithdb.exception.RecordNotFoundException;
import hadithdb.remote.RemoteBusinessException;

/**
 * Turns a server-side exception into the structured failure the client receives
 * (AR-SV-07, AR-SV-08, AR-FH-01).
 *
 * The client only ever gets a {@link FailureDTO}: a code it can branch on, a plain message and,
 * for validation, the field to focus. Diagnostic detail (the exception, its cause, SQL state) is
 * logged here on the server and never sent: no SQL text, file path, credential or stack trace
 * crosses the boundary. Business exceptions carry messages written for users, so those are passed
 * on; database and unexpected failures get a fixed message.
 */
public final class FailureTranslator {

    private static final Logger LOG = Logger.getLogger(FailureTranslator.class.getName());

    static final String SERVER_MESSAGE =
            "The server could not complete the request. Please try again, or ask the administrator to check the server.";
    static final String DATABASE_MESSAGE =
            "The server could not reach its database. Please try again later.";

    /**
     * The failure for {@code error}, logged with the operation it came from.
     *
     * @param operation the remote operation, for the server log only
     */
    public RemoteBusinessException translate(String operation, Throwable error) {
        FailureDTO failure = toFailure(error);
        if (failure.getCode() == FailureCode.SERVER_ERROR) {
            LOG.log(Level.SEVERE, "Remote operation " + operation + " failed", error);
        } else {
            LOG.log(Level.FINE, "Remote operation " + operation + " refused: " + failure.getCode(), error);
        }
        return new RemoteBusinessException(failure);
    }

    /** The structured failure for {@code error}; pure, so it can be tested on its own. */
    public FailureDTO toFailure(Throwable error) {
        if (error instanceof RemoteBusinessException) {
            return ((RemoteBusinessException) error).getFailure();
        }
        if (error instanceof ValidationException) {
            ValidationException v = (ValidationException) error;
            return new FailureDTO(FailureCode.VALIDATION_ERROR, messageOr(v, "The input is not valid."), v.getField());
        }
        if (error instanceof RecordNotFoundException) {
            RecordNotFoundException n = (RecordNotFoundException) error;
            return new FailureDTO(FailureCode.NOT_FOUND,
                    "This " + readable(n.getEntity()) + " no longer exists. Reload the list and try again.");
        }
        if (error instanceof LinksChangedException) {
            return new FailureDTO(FailureCode.LINKS_CHANGED, messageOr(error,
                    "The linked records changed. Review the count and confirm again."));
        }
        if (error instanceof ConstraintViolationException) {
            return new FailureDTO(FailureCode.BUSINESS_RULE_VIOLATION, messageOr(error,
                    "This record conflicts with existing data."));
        }
        if (error instanceof DataAccessException) {
            return new FailureDTO(FailureCode.SERVER_ERROR, DATABASE_MESSAGE);
        }
        return new FailureDTO(FailureCode.SERVER_ERROR, SERVER_MESSAGE);
    }

    private static String messageOr(Throwable error, String fallback) {
        String message = error.getMessage();
        return message == null || message.isBlank() ? fallback : message;
    }

    /** "GradeDefinition" or "Hadith narrator association" as words for a sentence. */
    static String readable(String entity) {
        if (entity == null || entity.isBlank()) {
            return "record";
        }
        return entity.replaceAll("([a-z])([A-Z])", "$1 $2").toLowerCase();
    }
}
