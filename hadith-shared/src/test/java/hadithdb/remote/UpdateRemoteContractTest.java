package hadithdb.remote;

import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Method;
import java.rmi.RemoteException;
import java.util.Arrays;

import org.junit.jupiter.api.Test;

import hadithdb.dto.BookDTO;
import hadithdb.dto.ChapterDTO;
import hadithdb.dto.CollectionDTO;
import hadithdb.dto.GlossaryEntryDTO;
import hadithdb.dto.GradeDefinitionDTO;
import hadithdb.dto.HadithDTO;
import hadithdb.dto.HadithGradeDTO;
import hadithdb.dto.HadithNarratorDTO;
import hadithdb.dto.HadithTopicDTO;
import hadithdb.dto.NarratorDTO;
import hadithdb.dto.TopicDTO;
import hadithdb.dto.TranslationDTO;

class UpdateRemoteContractTest {

    private void assertUpdateSignature(
            String name,
            Class<?> dtoType) throws Exception {

        Method method = IRemoteHadithFacade.class
                .getMethod(name, dtoType, dtoType);

        assertEquals(
                void.class,
                method.getReturnType(),
                name);

        assertEquals(
                2,
                method.getParameterCount(),
                name);

        assertArrayEquals(
                new Class<?>[] {dtoType, dtoType},
                method.getParameterTypes());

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
    void collectionUpdateHasExpectedSignature()
            throws Exception {

        assertUpdateSignature(
                "updateCollection",
                CollectionDTO.class);
    }

    @Test
    void bookUpdateHasExpectedSignature()
            throws Exception {

        assertUpdateSignature(
                "updateBook",
                BookDTO.class);
    }

    @Test
    void chapterUpdateHasExpectedSignature()
            throws Exception {

        assertUpdateSignature(
                "updateChapter",
                ChapterDTO.class);
    }

    @Test
    void hadithUpdateHasExpectedSignature()
            throws Exception {

        assertUpdateSignature(
                "updateHadith",
                HadithDTO.class);
    }

    @Test
    void translationUpdateHasExpectedSignature()
            throws Exception {

        assertUpdateSignature(
                "updateTranslation",
                TranslationDTO.class);
    }

    @Test
    void glossaryUpdateHasExpectedSignature()
            throws Exception {

        assertUpdateSignature(
                "updateGlossaryEntry",
                GlossaryEntryDTO.class);
    }

    @Test
    void narratorUpdateHasExpectedSignature()
            throws Exception {

        assertUpdateSignature(
                "updateNarrator",
                NarratorDTO.class);
    }

    @Test
    void topicUpdateHasExpectedSignature()
            throws Exception {

        assertUpdateSignature(
                "updateTopic",
                TopicDTO.class);
    }

    @Test
    void gradeDefinitionUpdateHasExpectedSignature()
            throws Exception {

        assertUpdateSignature(
                "updateGradeDefinition",
                GradeDefinitionDTO.class);
    }

    @Test
    void hadithNarratorUpdateHasExpectedSignature()
            throws Exception {

        assertUpdateSignature(
                "updateHadithNarrator",
                HadithNarratorDTO.class);
    }

    @Test
    void hadithTopicUpdateHasExpectedSignature()
            throws Exception {

        assertUpdateSignature(
                "updateHadithTopic",
                HadithTopicDTO.class);
    }

    @Test
    void hadithGradeUpdateHasExpectedSignature()
            throws Exception {

        assertUpdateSignature(
                "updateHadithGrade",
                HadithGradeDTO.class);
    }
}