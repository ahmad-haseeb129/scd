package hadithdb.remote;

import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Method;
import java.rmi.RemoteException;
import java.time.LocalDate;
import java.util.Arrays;

import org.junit.jupiter.api.Test;

import hadithdb.dto.DailyHadithViewDTO;
import hadithdb.dto.HadithDetailsDTO;

class DetailDailyRemoteContractTest {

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
    void hadithDetailsHasExpectedSignature()
            throws Exception {

        assertSignature(
                "getHadithDetails",
                HadithDetailsDTO.class,
                int.class);
    }

    @Test
    void dailyHadithHasExpectedSignature()
            throws Exception {

        assertSignature(
                "getDailyHadith",
                DailyHadithViewDTO.class);
    }

    @Test
    void serverDateHasExpectedSignature()
            throws Exception {

        assertSignature(
                "getServerDate",
                LocalDate.class);
    }
}