package hadithdb.dto;

import static org.junit.jupiter.api.Assertions.*;
import static hadithdb.dto.SerializationTestUtils.roundTrip;

import java.io.ObjectStreamClass;

import org.junit.jupiter.api.Test;

import hadithdb.remote.RemoteBusinessException;

class FailureContractTest {

    @Test
    void failureDTOPreservesAllFields()
            throws Exception {

        FailureDTO original = new FailureDTO(
                FailureCode.VALIDATION_ERROR,
                "درجہ بندی ضروری ہے",
                "gradingAuthority"
        );

        FailureDTO restored =
                roundTrip(original, FailureDTO.class);

        assertNotSame(original, restored);

        assertEquals(original.getCode(),
                restored.getCode());

        assertEquals(original.getMessage(),
                restored.getMessage());

        assertEquals(original.getField(),
                restored.getField());
    }

    @Test
    void failureDTOSupportsOptionalField()
            throws Exception {

        FailureDTO original = new FailureDTO(
                FailureCode.NOT_FOUND,
                "Hadith not found."
        );

        FailureDTO restored =
                roundTrip(original, FailureDTO.class);

        assertEquals(FailureCode.NOT_FOUND,
                restored.getCode());

        assertEquals("Hadith not found.",
                restored.getMessage());

        assertNull(restored.getField());

        FailureDTO blankField = new FailureDTO(
                FailureCode.CONFLICT,
                "Data conflict.",
                "   "
        );

        assertNull(blankField.getField());
    }

    @Test
    void failureDTORejectsNullCode() {

        assertThrows(
                NullPointerException.class,
                () -> new FailureDTO(null, "Error")
        );
    }

    @Test
    void failureDTORejectsInvalidMessages() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new FailureDTO(
                        FailureCode.VALIDATION_ERROR,
                        null)
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> new FailureDTO(
                        FailureCode.VALIDATION_ERROR,
                        "")
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> new FailureDTO(
                        FailureCode.VALIDATION_ERROR,
                        "   ")
        );
    }

    @Test
    void serverErrorProvidesSafeDefaultMessage() {

        FailureDTO failure = FailureDTO.serverError();

        assertEquals(FailureCode.SERVER_ERROR,
                failure.getCode());

        assertEquals(
                "The server could not complete the request.",
                failure.getMessage());

        assertNull(failure.getField());
    }

    @Test
    void remoteBusinessExceptionPreservesFailure()
            throws Exception {

        FailureDTO failure = new FailureDTO(
                FailureCode.VALIDATION_ERROR,
                "Grading authority is required.",
                "gradingAuthority"
        );

        RemoteBusinessException original =
                new RemoteBusinessException(failure);

        RemoteBusinessException restored =
                roundTrip(
                        original,
                        RemoteBusinessException.class
                );

        assertNotSame(original, restored);

        assertNotSame(failure, restored.getFailure());

        assertEquals(
                FailureCode.VALIDATION_ERROR,
                restored.getFailure().getCode());

        assertEquals(
                "Grading authority is required.",
                restored.getFailure().getMessage());

        assertEquals(
                "gradingAuthority",
                restored.getFailure().getField());

        assertEquals(
                failure.getMessage(),
                restored.getMessage());
    }

    @Test
    void remoteBusinessExceptionDoesNotExposeDiagnostics()
            throws Exception {

        RemoteBusinessException original =
                new RemoteBusinessException(
                        FailureDTO.serverError());

        original.addSuppressed(
                new Exception("Internal diagnostic details"));

        original.setStackTrace(
                new StackTraceElement[] {
                    new StackTraceElement(
                            "InternalDAO",
                            "execute",
                            "InternalDAO.java",
                            10)
                }
        );

        assertThrows(
                IllegalStateException.class,
                () -> original.initCause(
                        new Exception("Internal cause"))
        );

        RemoteBusinessException restored =
                roundTrip(
                        original,
                        RemoteBusinessException.class
                );

        assertNull(restored.getCause());

        assertEquals(0,
                restored.getStackTrace().length);

        assertEquals(0,
                restored.getSuppressed().length);
    }

    @Test
    void remoteBusinessExceptionRejectsNullFailure() {

        assertThrows(
                NullPointerException.class,
                () -> new RemoteBusinessException(null)
        );
    }

    @Test
    void failureContractsHaveExpectedSerialVersionUID() {

        assertEquals(
                1L,
                ObjectStreamClass
                        .lookup(FailureDTO.class)
                        .getSerialVersionUID()
        );

        assertEquals(
                1L,
                ObjectStreamClass
                        .lookup(RemoteBusinessException.class)
                        .getSerialVersionUID()
        );
    }
}