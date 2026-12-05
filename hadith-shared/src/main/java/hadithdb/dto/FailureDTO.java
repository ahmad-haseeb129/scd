package hadithdb.dto;

import java.io.Serializable;
import java.util.Objects;

public final class FailureDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private final FailureCode code;
    private final String message;
    private final String field;

    public FailureDTO(FailureCode code, String message,
                      String field) {

        this.code = Objects.requireNonNull(
                code, "Failure code is required.");

        if (message == null || message.isBlank()) {
            throw new IllegalArgumentException(
                    "Failure message is required.");
        }

        this.message = message;

        this.field = field == null || field.isBlank()
                ? null
                : field;
    }

    public FailureDTO(FailureCode code, String message) {
        this(code, message, null);
    }

    public static FailureDTO serverError() {
        return new FailureDTO(
                FailureCode.SERVER_ERROR,
                "The server could not complete the request."
        );
    }

    public FailureCode getCode() {
        return code;
    }

    public String getMessage() {
        return message;
    }

    public String getField() {
        return field;
    }
}