package hadithdb.remote;

import static org.junit.jupiter.api.Assertions.*;

import java.io.Serializable;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.rmi.RemoteException;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import hadithdb.dto.BookDTO;
import hadithdb.dto.BrowseRow;
import hadithdb.dto.ChapterDTO;
import hadithdb.dto.CollectionDTO;
import hadithdb.dto.ContractVersionDTO;
import hadithdb.dto.DailyHadithViewDTO;
import hadithdb.dto.DeletionPreviewDTO;
import hadithdb.dto.DeletionTarget;
import hadithdb.dto.GlossaryEntryDTO;
import hadithdb.dto.GradeDefinitionDTO;
import hadithdb.dto.HadithDTO;
import hadithdb.dto.HadithDetailsDTO;
import hadithdb.dto.HadithFilterCriteria;
import hadithdb.dto.HadithGradeDTO;
import hadithdb.dto.HadithNarratorDTO;
import hadithdb.dto.HadithSummaryDTO;
import hadithdb.dto.HadithTopicDTO;
import hadithdb.dto.NarratorDTO;
import hadithdb.dto.SearchResultDTO;
import hadithdb.dto.TopicDTO;
import hadithdb.dto.TranslationDTO;

class RemoteFacadeAuditTest {

    private static final Set<Class<?>> ALLOWED_TYPES = Set.of(
            String.class,
            LocalDate.class,
            CollectionDTO.class,
            BookDTO.class,
            ChapterDTO.class,
            HadithDTO.class,
            TranslationDTO.class,
            GlossaryEntryDTO.class,
            NarratorDTO.class,
            TopicDTO.class,
            GradeDefinitionDTO.class,
            HadithNarratorDTO.class,
            HadithTopicDTO.class,
            HadithGradeDTO.class,
            BrowseRow.class,
            HadithSummaryDTO.class,
            HadithFilterCriteria.class,
            HadithDetailsDTO.class,
            DailyHadithViewDTO.class,
            ContractVersionDTO.class,
            SearchResultDTO.class,
            DeletionPreviewDTO.class,
            DeletionTarget.class
    );

    private boolean isAllowedType(Type type) {

        if (type instanceof Class<?>) {

            Class<?> valueClass = (Class<?>) type;

            return valueClass == int.class
                    || valueClass == boolean.class
                    || (ALLOWED_TYPES.contains(valueClass)
                        && Serializable.class
                            .isAssignableFrom(valueClass));
        }

        if (type instanceof ParameterizedType) {

            ParameterizedType parameterizedType =
                    (ParameterizedType) type;

            Type[] arguments =
                    parameterizedType.getActualTypeArguments();

            return parameterizedType.getRawType() == List.class
                    && arguments.length == 1
                    && arguments[0] instanceof Class<?>
                    && isAllowedType(arguments[0]);
        }

        return false;
    }

    @Test
    void facadeContainsAllExpectedOperations() {

        assertEquals(
                66,
                IRemoteHadithFacade.class.getMethods().length
        );
    }

    @Test
    void allRemoteOperationsAreAbstractInstanceMethods() {

        for (Method method :
                IRemoteHadithFacade.class.getMethods()) {

            assertTrue(
                    Modifier.isAbstract(method.getModifiers()),
                    method.getName() + " must be abstract");

            assertFalse(
                    Modifier.isStatic(method.getModifiers()),
                    method.getName() + " must not be static");
        }
    }

    @Test
    void remoteOperationsDeclareOnlyExpectedExceptions() {

        for (Method method :
                IRemoteHadithFacade.class.getMethods()) {

            Set<Class<?>> actualExceptions =
                    Set.of(method.getExceptionTypes());

            if (method.getName()
                    .equals("getContractVersion")) {

                assertEquals(
                        Set.of(RemoteException.class),
                        actualExceptions,
                        method.getName());

            } else {

                assertEquals(
                        Set.of(
                                RemoteException.class,
                                RemoteBusinessException.class
                        ),
                        actualExceptions,
                        method.getName());
            }
        }
    }

    @Test
    void allRemoteReturnTypesAreContractSafe() {

        for (Method method :
                IRemoteHadithFacade.class.getMethods()) {

            Type returnType =
                    method.getGenericReturnType();

            assertTrue(
                    returnType == void.class
                            || isAllowedType(returnType),
                    method.getName()
                            + " has an unsupported return type: "
                            + returnType.getTypeName());
        }
    }

    @Test
    void allRemoteParameterTypesAreContractSafe() {

        for (Method method :
                IRemoteHadithFacade.class.getMethods()) {

            for (Type parameterType :
                    method.getGenericParameterTypes()) {

                assertTrue(
                        isAllowedType(parameterType),
                        method.getName()
                                + " has an unsupported parameter: "
                                + parameterType.getTypeName());
            }
        }
    }

    @Test
    void contractTypeAuditRejectsUnsupportedTypes()
            throws Exception {

        assertFalse(isAllowedType(Object.class));

        assertFalse(isAllowedType(Runnable.class));

        assertFalse(isAllowedType(List.class));

        Type objectList = TypeExamples.class
                .getDeclaredField("objectList")
                .getGenericType();

        Type wildcardList = TypeExamples.class
                .getDeclaredField("wildcardList")
                .getGenericType();

        Type stringList = TypeExamples.class
                .getDeclaredField("stringList")
                .getGenericType();

        assertFalse(isAllowedType(objectList));

        assertFalse(isAllowedType(wildcardList));

        assertTrue(isAllowedType(stringList));
    }

    private static class TypeExamples {

        List<Object> objectList;

        List<?> wildcardList;

        List<String> stringList;
    }
}