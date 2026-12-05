package hadithdb.dto;

import static org.junit.jupiter.api.Assertions.*;

import java.io.ObjectStreamClass;
import java.io.Serializable;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

class DTOSerializationContractTest {

	private static final List<Class<?>> DTO_TYPES = List.of(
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
	        DeletionImpactDTO.class,
	        BrowseRow.class,
	        HadithSummaryDTO.class,
	        HadithFilterCriteria.class,
	        HadithDetailsDTO.class,
	        HadithDetailsDTO.Grade.class,
	        DailyHadithViewDTO.class,
	        ContractVersionDTO.class,
	        FailureDTO.class,
	        SearchResultDTO.class,
	        DeletionPreviewDTO.class
	);

    @Test
    void allDTOsImplementSerializable() {

        for (Class<?> type : DTO_TYPES) {

            assertTrue(
                    Serializable.class.isAssignableFrom(type),
                    type.getName() + " must implement Serializable"
            );
        }
    }

    @Test
    void allDTOsDeclareExplicitSerialVersionUID()
            throws Exception {

        for (Class<?> type : DTO_TYPES) {

            Field field =
                    type.getDeclaredField("serialVersionUID");

            int modifiers = field.getModifiers();

            assertEquals(long.class, field.getType(),
                    type.getName());

            assertTrue(Modifier.isPrivate(modifiers),
                    type.getName());

            assertTrue(Modifier.isStatic(modifiers),
                    type.getName());

            assertTrue(Modifier.isFinal(modifiers),
                    type.getName());

            assertEquals(
                    1L,
                    ObjectStreamClass.lookup(type)
                            .getSerialVersionUID(),
                    type.getName()
            );
        }
    }

    @Test
    void allDTOFieldsUseContractSafeTypes() {

        for (Class<?> type : DTO_TYPES) {

            for (Field field : type.getDeclaredFields()) {

                if (Modifier.isStatic(field.getModifiers())) {
                    continue;
                }

                assertFalse(
                        Modifier.isTransient(field.getModifiers()),
                        field + " must not lose transferred data"
                );

                assertTrue(
                        isAllowedValueType(field.getGenericType()),
                        field + " uses an unsupported contract type"
                );
            }
        }
    }

    @Test
    void hadithSortOrderIsSerializableEnum() {

        assertTrue(HadithSortOrder.class.isEnum());

        assertTrue(
                Serializable.class.isAssignableFrom(
                        HadithSortOrder.class)
        );
    }

    private boolean isAllowedValueType(Type type) {

        if (type instanceof Class<?>) {

            Class<?> fieldClass = (Class<?>) type;

            return fieldClass.isPrimitive()
                    || fieldClass == String.class
                    || fieldClass == Integer.class
                    || fieldClass == Double.class
                    || fieldClass == LocalDate.class
                    || fieldClass == HadithSortOrder.class
                    || fieldClass == FailureCode.class
                    || fieldClass == DeletionTarget.class
                    || DTO_TYPES.contains(fieldClass);
        }

        if (type instanceof ParameterizedType) {

            ParameterizedType parameterizedType =
                    (ParameterizedType) type;

            return parameterizedType.getRawType() == List.class
                    && parameterizedType
                            .getActualTypeArguments().length == 1
                    && isAllowedValueType(
                            parameterizedType
                                    .getActualTypeArguments()[0]);
        }

        return false;
    }
}