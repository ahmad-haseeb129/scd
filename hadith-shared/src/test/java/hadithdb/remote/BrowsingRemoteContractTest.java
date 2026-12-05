package hadithdb.remote;

import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Method;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.rmi.RemoteException;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

import hadithdb.dto.BrowseRow;
import hadithdb.dto.GlossaryEntryDTO;

class BrowsingRemoteContractTest {

    private void assertListSignature(
            String name,
            Class<?> elementType,
            Class<?>... parameterTypes) throws Exception {

        Method method = IRemoteHadithFacade.class
                .getMethod(name, parameterTypes);

        assertEquals(List.class,
                method.getReturnType(), name);

        assertTrue(
                Arrays.asList(method.getExceptionTypes())
                        .contains(RemoteException.class),
                name + " must declare RemoteException");

        assertTrue(
                Arrays.asList(method.getExceptionTypes())
                        .contains(RemoteBusinessException.class),
                name + " must declare RemoteBusinessException");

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
    void browseCollectionsHasExpectedSignature()
            throws Exception {

        assertListSignature(
                "browseCollections",
                BrowseRow.class);
    }

    @Test
    void browseBooksHasExpectedSignature()
            throws Exception {

        assertListSignature(
                "browseBooks",
                BrowseRow.class,
                int.class);
    }

    @Test
    void browseChaptersHasExpectedSignature()
            throws Exception {

        assertListSignature(
                "browseChapters",
                BrowseRow.class,
                int.class);
    }

    @Test
    void browseHadithHasExpectedSignature()
            throws Exception {

        assertListSignature(
                "browseHadith",
                BrowseRow.class,
                int.class);
    }

    @Test
    void bookGlossaryHasExpectedSignature()
            throws Exception {

        assertListSignature(
                "getBookGlossary",
                GlossaryEntryDTO.class,
                int.class);
    }

    @Test
    void chapterGlossaryHasExpectedSignature()
            throws Exception {

        assertListSignature(
                "getChapterGlossary",
                GlossaryEntryDTO.class,
                int.class);
    }
}