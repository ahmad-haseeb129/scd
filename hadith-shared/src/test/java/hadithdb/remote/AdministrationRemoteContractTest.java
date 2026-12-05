package hadithdb.remote;

import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Method;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.rmi.RemoteException;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

import hadithdb.dto.BookDTO;
import hadithdb.dto.ChapterDTO;
import hadithdb.dto.CollectionDTO;
import hadithdb.dto.GlossaryEntryDTO;
import hadithdb.dto.HadithDTO;
import hadithdb.dto.TranslationDTO;

class AdministrationRemoteContractTest {

    private void assertSignature(
            String name,
            Class<?> returnType,
            Class<?>... parameterTypes) throws Exception {

        Method method = IRemoteHadithFacade.class
                .getMethod(name, parameterTypes);

        assertEquals(returnType,
                method.getReturnType(), name);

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
    void collectionOperationsHaveExpectedSignatures()
            throws Exception {

        assertSignature(
                "getCollection",
                CollectionDTO.class,
                int.class);

        assertListSignature(
                "listCollections",
                CollectionDTO.class);

        assertSignature(
                "createCollection",
                int.class,
                CollectionDTO.class);
    }

    @Test
    void bookOperationsHaveExpectedSignatures()
            throws Exception {

        assertSignature(
                "getBook",
                BookDTO.class,
                int.class);

        assertListSignature(
                "listBooks",
                BookDTO.class,
                int.class);

        assertSignature(
                "createBook",
                int.class,
                BookDTO.class);
    }

    @Test
    void chapterOperationsHaveExpectedSignatures()
            throws Exception {

        assertSignature(
                "getChapter",
                ChapterDTO.class,
                int.class);

        assertListSignature(
                "listChapters",
                ChapterDTO.class,
                int.class);

        assertSignature(
                "createChapter",
                int.class,
                ChapterDTO.class);
    }

    @Test
    void hadithOperationsHaveExpectedSignatures()
            throws Exception {

        assertSignature(
                "getHadith",
                HadithDTO.class,
                int.class);

        assertListSignature(
                "listHadith",
                HadithDTO.class,
                int.class);

        assertSignature(
                "createHadith",
                int.class,
                HadithDTO.class,
                TranslationDTO.class);
    }

    @Test
    void translationOperationsHaveExpectedSignatures()
            throws Exception {

        assertSignature(
                "getTranslation",
                TranslationDTO.class,
                int.class);

        assertListSignature(
                "listTranslations",
                TranslationDTO.class,
                int.class);

        assertSignature(
                "createTranslation",
                int.class,
                TranslationDTO.class);
    }

    @Test
    void glossaryOperationsHaveExpectedSignatures()
            throws Exception {

        assertSignature(
                "getGlossaryEntry",
                GlossaryEntryDTO.class,
                int.class);

        assertListSignature(
                "listBookEntries",
                GlossaryEntryDTO.class,
                int.class);

        assertListSignature(
                "listChapterEntries",
                GlossaryEntryDTO.class,
                int.class);

        assertSignature(
                "createGlossaryEntry",
                int.class,
                GlossaryEntryDTO.class);
    }
}