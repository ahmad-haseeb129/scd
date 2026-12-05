package hadithdb.dto;

import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.ObjectStreamClass;
import java.io.Serializable;

import org.junit.jupiter.api.Test;

class MetadataAssociationDTOSerializationTest {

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
    void narratorAssociationPreservesAllFields()
            throws Exception {

        HadithNarratorDTO original =
                new HadithNarratorDTO(1, 10, 20, 2);

        HadithNarratorDTO restored =
                roundTrip(original, HadithNarratorDTO.class);

        assertNotSame(original, restored);

        assertEquals(original.getId(), restored.getId());
        assertEquals(original.getHadithId(),
                restored.getHadithId());
        assertEquals(original.getNarratorId(),
                restored.getNarratorId());
        assertEquals(original.getTransmissionOrder(),
                restored.getTransmissionOrder());
    }

    @Test
    void narratorAssociationPreservesUnknownOrder()
            throws Exception {

        HadithNarratorDTO original =
                new HadithNarratorDTO(2, 10, 21, null);

        HadithNarratorDTO restored =
                roundTrip(original, HadithNarratorDTO.class);

        assertEquals(2, restored.getId());
        assertEquals(10, restored.getHadithId());
        assertEquals(21, restored.getNarratorId());

        assertNull(restored.getTransmissionOrder());
    }

    @Test
    void topicAssociationPreservesAllFields()
            throws Exception {

        HadithTopicDTO original =
                new HadithTopicDTO(3, 10, 30);

        HadithTopicDTO restored =
                roundTrip(original, HadithTopicDTO.class);

        assertNotSame(original, restored);

        assertEquals(original.getId(), restored.getId());
        assertEquals(original.getHadithId(),
                restored.getHadithId());
        assertEquals(original.getTopicId(),
                restored.getTopicId());
    }

    @Test
    void topicAssociationPreservesDefaultValues()
            throws Exception {

        HadithTopicDTO restored =
                roundTrip(new HadithTopicDTO(),
                        HadithTopicDTO.class);

        assertEquals(0, restored.getId());
        assertEquals(0, restored.getHadithId());
        assertEquals(0, restored.getTopicId());
    }

    @Test
    void gradeAssociationPreservesAllFields()
            throws Exception {

        HadithGradeDTO original = new HadithGradeDTO(
                4,
                10,
                40,
                "محدث",
                "اردو حوالہ"
        );

        HadithGradeDTO restored =
                roundTrip(original, HadithGradeDTO.class);

        assertNotSame(original, restored);

        assertEquals(original.getId(), restored.getId());
        assertEquals(original.getHadithId(),
                restored.getHadithId());
        assertEquals(original.getGradeId(),
                restored.getGradeId());
        assertEquals(original.getGradingAuthority(),
                restored.getGradingAuthority());
        assertEquals(original.getCitation(),
                restored.getCitation());
    }

    @Test
    void gradeAssociationPreservesNullCitation()
            throws Exception {

        HadithGradeDTO original = new HadithGradeDTO(
                5, 10, 41, "Grading Authority", null
        );

        HadithGradeDTO restored =
                roundTrip(original, HadithGradeDTO.class);

        assertEquals(5, restored.getId());
        assertEquals(10, restored.getHadithId());
        assertEquals(41, restored.getGradeId());
        assertEquals("Grading Authority",
                restored.getGradingAuthority());

        assertNull(restored.getCitation());
    }

    @Test
    void metadataAssociationDTOsHaveExpectedSerialVersionUID() {

        assertEquals(1L, ObjectStreamClass
                .lookup(HadithNarratorDTO.class)
                .getSerialVersionUID());

        assertEquals(1L, ObjectStreamClass
                .lookup(HadithTopicDTO.class)
                .getSerialVersionUID());

        assertEquals(1L, ObjectStreamClass
                .lookup(HadithGradeDTO.class)
                .getSerialVersionUID());
    }
}