package hadithdb.dto;

import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.ObjectStreamClass;
import java.io.Serializable;

import org.junit.jupiter.api.Test;

class MetadataDefinitionDTOSerializationTest {

    private <T extends Serializable> T roundTrip(
            T original, Class<T> type) throws Exception {

        ByteArrayOutputStream buffer =
                new ByteArrayOutputStream();

        try (ObjectOutputStream output =
                     new ObjectOutputStream(buffer)) {

            output.writeObject(original);
        }

        try (ObjectInputStream input =
                     new ObjectInputStream(
                             new ByteArrayInputStream(
                                     buffer.toByteArray()))) {

            return type.cast(input.readObject());
        }
    }

    @Test
    void narratorDTOPreservesAllFields() throws Exception {

        NarratorDTO original = new NarratorDTO(
                1,
                "Abu Hurairah",
                "أبو هريرة",
                "ابو ہریرہ",
                "Alternative name",
                "Notes"
        );

        NarratorDTO restored =
                roundTrip(original, NarratorDTO.class);

        assertNotSame(original, restored);

        assertEquals(original.getId(), restored.getId());
        assertEquals(original.getDisplayName(),
                restored.getDisplayName());
        assertEquals(original.getArabicName(),
                restored.getArabicName());
        assertEquals(original.getUrduName(),
                restored.getUrduName());
        assertEquals(original.getAlternativeNames(),
                restored.getAlternativeNames());
        assertEquals(original.getNotes(),
                restored.getNotes());
    }

    @Test
    void narratorDTOPreservesNullFields() throws Exception {

        NarratorDTO original = new NarratorDTO(
                2, "Narrator", null, null, null, null
        );

        NarratorDTO restored =
                roundTrip(original, NarratorDTO.class);

        assertEquals(2, restored.getId());
        assertEquals("Narrator", restored.getDisplayName());

        assertNull(restored.getArabicName());
        assertNull(restored.getUrduName());
        assertNull(restored.getAlternativeNames());
        assertNull(restored.getNotes());
    }

    @Test
    void topicDTOBuiltUsingBuilderPreservesAllFields()
            throws Exception {

        TopicDTO original = TopicDTO.builder()
                .id(3)
                .name("Prayer")
                .description("نماز سے متعلق احادیث")
                .build();

        TopicDTO restored =
                roundTrip(original, TopicDTO.class);

        assertNotSame(original, restored);

        assertEquals(original.getId(), restored.getId());
        assertEquals(original.getName(), restored.getName());
        assertEquals(original.getDescription(),
                restored.getDescription());
    }

    @Test
    void topicDTOPreservesDefaultValues() throws Exception {

        TopicDTO original = new TopicDTO();

        TopicDTO restored =
                roundTrip(original, TopicDTO.class);

        assertEquals(0, restored.getId());
        assertNull(restored.getName());
        assertNull(restored.getDescription());
    }

    @Test
    void gradeDTOBuiltUsingBuilderPreservesAllFields()
            throws Exception {

        GradeDefinitionDTO original =
                GradeDefinitionDTO.builder()
                        .id(4)
                        .label("صحیح")
                        .urduExplanation("مستند حدیث")
                        .build();

        GradeDefinitionDTO restored =
                roundTrip(original, GradeDefinitionDTO.class);

        assertNotSame(original, restored);

        assertEquals(original.getId(), restored.getId());
        assertEquals(original.getLabel(),
                restored.getLabel());
        assertEquals(original.getUrduExplanation(),
                restored.getUrduExplanation());
    }

    @Test
    void gradeDTOPreservesDefaultValues() throws Exception {

        GradeDefinitionDTO original =
                new GradeDefinitionDTO();

        GradeDefinitionDTO restored =
                roundTrip(original, GradeDefinitionDTO.class);

        assertEquals(0, restored.getId());
        assertNull(restored.getLabel());
        assertNull(restored.getUrduExplanation());
    }

    @Test
    void metadataDefinitionDTOsHaveExpectedSerialVersionUID() {

        assertEquals(1L, ObjectStreamClass
                .lookup(NarratorDTO.class)
                .getSerialVersionUID());

        assertEquals(1L, ObjectStreamClass
                .lookup(TopicDTO.class)
                .getSerialVersionUID());

        assertEquals(1L, ObjectStreamClass
                .lookup(GradeDefinitionDTO.class)
                .getSerialVersionUID());
    }
}