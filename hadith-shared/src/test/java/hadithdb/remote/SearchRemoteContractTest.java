package hadithdb.remote;

import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Method;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.rmi.RemoteException;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

import hadithdb.dto.HadithFilterCriteria;
import hadithdb.dto.HadithSummaryDTO;
import hadithdb.dto.SearchResultDTO;

class SearchRemoteContractTest {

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

    private void assertListSignature(
            String name,
            Class<?> elementType,
            Class<?>... parameterTypes) throws Exception {

        assertSignature(name, List.class, parameterTypes);

        Method method = IRemoteHadithFacade.class
                .getMethod(name, parameterTypes);

        Type returnType = method.getGenericReturnType();

        assertTrue(returnType instanceof ParameterizedType);

        ParameterizedType listType =
                (ParameterizedType) returnType;

        assertEquals(List.class, listType.getRawType());

        assertArrayEquals(
                new Type[] {elementType},
                listType.getActualTypeArguments());
    }

    @Test
    void textSearchHasExpectedSignature()
            throws Exception {

        assertSignature(
                "searchText",
                SearchResultDTO.class,
                String.class);
    }

    @Test
    void availableLanguagesHasExpectedSignature()
            throws Exception {

        assertListSignature(
                "availableLanguages",
                String.class,
                int.class);
    }

    @Test
    void similaritySearchHasExpectedSignature()
            throws Exception {

        assertSignature(
                "findSimilar",
                SearchResultDTO.class,
                int.class,
                String.class);
    }

    @Test
    void generalFilteringHasExpectedSignature()
            throws Exception {

        assertListSignature(
                "filterHadith",
                HadithSummaryDTO.class,
                HadithFilterCriteria.class);
    }

    @Test
    void searchContextFilteringHasExpectedSignature()
            throws Exception {

        assertListSignature(
                "filterSearchResults",
                HadithSummaryDTO.class,
                String.class,
                HadithFilterCriteria.class,
                boolean.class);
    }
}