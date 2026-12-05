package hadithdb.remote;

import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Method;
import java.rmi.RemoteException;
import java.util.Arrays;

import org.junit.jupiter.api.Test;

import hadithdb.dto.DeletionPreviewDTO;
import hadithdb.dto.DeletionTarget;

class DeletionRemoteContractTest {

    private void assertSignature(
            String name,
            Class<?> returnType,
            Class<?>... parameterTypes) throws Exception {

        Method method = IRemoteHadithFacade.class
                .getMethod(name, parameterTypes);

        assertEquals(
                returnType,
                method.getReturnType(),
                name);

        assertTrue(
                Arrays.asList(method.getExceptionTypes())
                        .contains(RemoteException.class),
                name + " must declare RemoteException");

        assertTrue(
                Arrays.asList(method.getExceptionTypes())
                        .contains(RemoteBusinessException.class),
                name + " must declare RemoteBusinessException");
    }

    @Test
    void deletionPreviewHasExpectedSignature()
            throws Exception {

        assertSignature(
                "previewDeletion",
                DeletionPreviewDTO.class,
                DeletionTarget.class,
                int.class);
    }

    @Test
    void deletionConfirmationHasExpectedSignature()
            throws Exception {

        assertSignature(
                "confirmDeletion",
                void.class,
                String.class);
    }
}
