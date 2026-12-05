package hadithdb.remote;

import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Method;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.rmi.RemoteException;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

import hadithdb.dto.GradeDefinitionDTO;
import hadithdb.dto.HadithGradeDTO;
import hadithdb.dto.HadithNarratorDTO;
import hadithdb.dto.HadithTopicDTO;
import hadithdb.dto.NarratorDTO;
import hadithdb.dto.TopicDTO;

class MetadataRemoteContractTest {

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
    void narratorOperationsHaveExpectedSignatures()
            throws Exception {

        assertSignature(
                "getNarrator",
                NarratorDTO.class,
                int.class);

        assertListSignature(
                "listNarrators",
                NarratorDTO.class);

        assertSignature(
                "createNarrator",
                int.class,
                NarratorDTO.class);
    }

    @Test
    void topicOperationsHaveExpectedSignatures()
            throws Exception {

        assertSignature(
                "getTopic",
                TopicDTO.class,
                int.class);

        assertListSignature(
                "listTopics",
                TopicDTO.class);

        assertSignature(
                "createTopic",
                int.class,
                TopicDTO.class);
    }

    @Test
    void gradeDefinitionOperationsHaveExpectedSignatures()
            throws Exception {

        assertSignature(
                "getGradeDefinition",
                GradeDefinitionDTO.class,
                int.class);

        assertListSignature(
                "listGradeDefinitions",
                GradeDefinitionDTO.class);

        assertSignature(
                "createGradeDefinition",
                int.class,
                GradeDefinitionDTO.class);
    }

    @Test
    void hadithNarratorOperationsHaveExpectedSignatures()
            throws Exception {

        assertSignature(
                "getHadithNarrator",
                HadithNarratorDTO.class,
                int.class);

        assertListSignature(
                "listHadithNarrators",
                HadithNarratorDTO.class,
                int.class);

        assertSignature(
                "createHadithNarrator",
                int.class,
                HadithNarratorDTO.class);
    }

    @Test
    void hadithTopicOperationsHaveExpectedSignatures()
            throws Exception {

        assertSignature(
                "getHadithTopic",
                HadithTopicDTO.class,
                int.class);

        assertListSignature(
                "listHadithTopics",
                HadithTopicDTO.class,
                int.class);

        assertSignature(
                "createHadithTopic",
                int.class,
                HadithTopicDTO.class);
    }

    @Test
    void hadithGradeOperationsHaveExpectedSignatures()
            throws Exception {

        assertSignature(
                "getHadithGrade",
                HadithGradeDTO.class,
                int.class);

        assertListSignature(
                "listHadithGrades",
                HadithGradeDTO.class,
                int.class);

        assertSignature(
                "createHadithGrade",
                int.class,
                HadithGradeDTO.class);
    }
}