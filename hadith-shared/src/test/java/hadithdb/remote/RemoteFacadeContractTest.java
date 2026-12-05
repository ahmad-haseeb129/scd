
package hadithdb.remote;

import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Method;
import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.Arrays;

import org.junit.jupiter.api.Test;

import hadithdb.dto.ContractVersionDTO;

class RemoteFacadeContractTest {

    @Test
    void remoteFacadeIsAnInterface() {

        assertTrue(IRemoteHadithFacade.class.isInterface());
    }

    @Test
    void remoteFacadeExtendsRemote() {

        assertTrue(
                Remote.class.isAssignableFrom(
                        IRemoteHadithFacade.class)
        );
    }

    @Test
    void everyRemoteOperationDeclaresRemoteException() {

        for (Method method :
                IRemoteHadithFacade.class.getMethods()) {

            assertTrue(
                    Arrays.asList(method.getExceptionTypes())
                            .contains(RemoteException.class),
                    method.getName()
                            + " must declare RemoteException"
            );
        }
    }

    @Test
    void contractVersionOperationHasExpectedSignature()
            throws Exception {

        Method method = IRemoteHadithFacade.class
                .getMethod("getContractVersion");

        assertEquals(
                ContractVersionDTO.class,
                method.getReturnType());

        assertEquals(0, method.getParameterCount());

        assertTrue(
                Arrays.asList(method.getExceptionTypes())
                        .contains(RemoteException.class)
        );
    }
}