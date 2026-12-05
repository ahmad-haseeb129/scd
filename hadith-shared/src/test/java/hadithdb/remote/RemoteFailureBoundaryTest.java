package hadithdb.remote;

import static org.junit.jupiter.api.Assertions.*;

import java.rmi.Remote;
import java.rmi.RemoteException;
import java.rmi.NoSuchObjectException;
import java.rmi.server.UnicastRemoteObject;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import hadithdb.dto.ContractVersionDTO;
import hadithdb.dto.FailureCode;
import hadithdb.dto.FailureDTO;

class RemoteFailureBoundaryTest {

    public interface TestService extends Remote {

        ContractVersionDTO getContractVersion()
                throws RemoteException;

        void rejectRequest()
                throws RemoteException, RemoteBusinessException;
    }

    private static final class TestServiceImpl
            implements TestService {

        @Override
        public ContractVersionDTO getContractVersion() {

            return ContractVersionDTO.current();
        }

        @Override
        public void rejectRequest()
                throws RemoteBusinessException {

            FailureDTO failure = new FailureDTO(
                    FailureCode.VALIDATION_ERROR,
                    "Grading authority is required.",
                    "gradingAuthority"
            );

            throw new RemoteBusinessException(failure);
        }
    }

    private TestServiceImpl implementation;
    private TestService stub;

    @BeforeEach
    void setUp() throws RemoteException {

        implementation = new TestServiceImpl();

        stub = (TestService)
                UnicastRemoteObject.exportObject(
                        implementation, 0);
    }

    @AfterEach
    void tearDown() throws RemoteException {

        if (implementation != null) {

            try {
                UnicastRemoteObject.unexportObject(
                        implementation, true);

            } catch (NoSuchObjectException e) {
                // Already unexported.
            }
        }
    }

    @Test
    void contractVersionCrossesRemoteBoundary()
            throws Exception {

        ContractVersionDTO serverVersion =
                stub.getContractVersion();

        assertEquals(
                ContractVersionDTO.CURRENT_VERSION,
                serverVersion.getVersion());

        assertTrue(
                ContractVersionDTO.current()
                        .isCompatibleWith(serverVersion));
    }

    @Test
    void structuredFailureCrossesRemoteBoundary() {

        RemoteBusinessException exception =
                assertThrows(
                        RemoteBusinessException.class,
                        () -> stub.rejectRequest());

        FailureDTO failure = exception.getFailure();

        assertNotNull(failure);

        assertEquals(
                FailureCode.VALIDATION_ERROR,
                failure.getCode());

        assertEquals(
                "Grading authority is required.",
                failure.getMessage());

        assertEquals(
                "gradingAuthority",
                failure.getField());

        assertEquals(
                failure.getMessage(),
                exception.getMessage());

        assertNull(exception.getCause());

        assertEquals(
                0, exception.getStackTrace().length);

        assertEquals(
                0, exception.getSuppressed().length);
    }

    @Test
    void transportFailureRemainsSeparate()
            throws Exception {

        UnicastRemoteObject.unexportObject(
                implementation, true);

        assertThrows(
                RemoteException.class,
                () -> stub.getContractVersion());
    }
}