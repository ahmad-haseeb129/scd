package hadithdb.remote;

import java.util.Objects;

import hadithdb.dto.FailureDTO;

public final class RemoteBusinessException extends Exception {

    private static final long serialVersionUID = 1L;

    private final FailureDTO failure;

    public RemoteBusinessException(FailureDTO failure) {

        super(
                Objects.requireNonNull(
                        failure, "Failure is required."
                ).getMessage(),
                null,
                false,
                false
        );

        this.failure = failure;
    }

    public FailureDTO getFailure() {
        return failure;
    }
}