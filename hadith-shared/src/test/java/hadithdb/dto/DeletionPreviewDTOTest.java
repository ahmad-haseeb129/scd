package hadithdb.dto;

import static org.junit.jupiter.api.Assertions.*;
import static hadithdb.dto.SerializationTestUtils.roundTrip;

import java.io.ObjectStreamClass;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

class DeletionPreviewDTOTest {

    private DeletionImpactDTO createImpact() {

        DeletionImpactDTO impact =
                new DeletionImpactDTO(2, 3, 4, 5, 6);

        impact.setHadithAssociations(7);

        return impact;
    }

    @Test
    void deletionPreviewPreservesCompleteObjectGraph()
            throws Exception {

        DeletionPreviewDTO original =
                new DeletionPreviewDTO(
                        DeletionTarget.COLLECTION,
                        10,
                        createImpact(),
                        "confirmation-token-001"
                );

        DeletionPreviewDTO restored =
                roundTrip(original, DeletionPreviewDTO.class);

        assertNotSame(original, restored);

        assertEquals(
                DeletionTarget.COLLECTION,
                restored.getTarget());

        assertEquals(10, restored.getRecordId());

        assertEquals(
                "confirmation-token-001",
                restored.getConfirmationToken());

        DeletionImpactDTO impact = restored.getImpact();

        assertEquals(2, impact.getBooks());
        assertEquals(3, impact.getChapters());
        assertEquals(4, impact.getGlossaryEntries());
        assertEquals(5, impact.getHadith());
        assertEquals(6, impact.getTranslations());
        assertEquals(7, impact.getHadithAssociations());
    }

    @Test
    void deletionPreviewSupportsEmptyImpact()
            throws Exception {

        DeletionPreviewDTO original =
                new DeletionPreviewDTO(
                        DeletionTarget.GLOSSARY_ENTRY,
                        10,
                        new DeletionImpactDTO(),
                        "token"
                );

        DeletionPreviewDTO restored =
                roundTrip(original, DeletionPreviewDTO.class);

        assertTrue(restored.getImpact().isEmpty());
    }

    @Test
    void deletionPreviewProtectsOriginalImpact() {

        DeletionImpactDTO impact = createImpact();

        DeletionPreviewDTO preview =
                new DeletionPreviewDTO(
                        DeletionTarget.COLLECTION,
                        10,
                        impact,
                        "token"
                );

        impact.setBooks(99);
        impact.setHadithAssociations(99);

        assertEquals(
                2, preview.getImpact().getBooks());

        assertEquals(
                7, preview.getImpact().getHadithAssociations());
    }

    @Test
    void deletionPreviewProtectsReturnedImpact() {

        DeletionPreviewDTO preview =
                new DeletionPreviewDTO(
                        DeletionTarget.COLLECTION,
                        10,
                        createImpact(),
                        "token"
                );

        DeletionImpactDTO returned = preview.getImpact();

        returned.setBooks(99);
        returned.setTranslations(99);
        returned.setHadithAssociations(99);

        assertEquals(
                2, preview.getImpact().getBooks());

        assertEquals(
                6, preview.getImpact().getTranslations());

        assertEquals(
                7, preview.getImpact().getHadithAssociations());
    }

    @Test
    void deletionPreviewRejectsInvalidConstruction() {

        assertThrows(
                NullPointerException.class,
                () -> new DeletionPreviewDTO(
                        null, 10, createImpact(), "token")
        );

        assertThrows(
                NullPointerException.class,
                () -> new DeletionPreviewDTO(
                        DeletionTarget.BOOK,
                        10, null, "token")
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> new DeletionPreviewDTO(
                        DeletionTarget.BOOK,
                        0, createImpact(), "token")
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> new DeletionPreviewDTO(
                        DeletionTarget.BOOK,
                        -1, createImpact(), "token")
        );

        for (String token : new String[] {null, "", "   "}) {

            assertThrows(
                    IllegalArgumentException.class,
                    () -> new DeletionPreviewDTO(
                            DeletionTarget.BOOK,
                            10, createImpact(), token)
            );
        }
    }

    @Test
    void deletionPreviewHasExpectedSerialVersionUID() {

        assertEquals(
                1L,
                ObjectStreamClass
                        .lookup(DeletionPreviewDTO.class)
                        .getSerialVersionUID()
        );
    }

    @Test
    void deletionTargetContainsAllExpectedEntityTypes() {

        Set<String> expected = Set.of(
                "COLLECTION",
                "BOOK",
                "CHAPTER",
                "HADITH",
                "TRANSLATION",
                "GLOSSARY_ENTRY",
                "NARRATOR",
                "TOPIC",
                "GRADE_DEFINITION",
                "HADITH_NARRATOR",
                "HADITH_TOPIC",
                "HADITH_GRADE"
        );

        Set<String> actual =
                Arrays.stream(DeletionTarget.values())
                        .map(DeletionTarget::name)
                        .collect(Collectors.toSet());

        assertEquals(expected, actual);
    }

    @Test
    void allDeletionTargetsAreSerializable()
            throws Exception {

        for (DeletionTarget target : DeletionTarget.values()) {

            assertSame(
                    target,
                    roundTrip(target, DeletionTarget.class)
            );
        }
    }
}