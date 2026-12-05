package hadithdb.dto;

import static org.junit.jupiter.api.Assertions.*;
import static hadithdb.dto.SerializationTestUtils.roundTrip;

import java.io.ObjectStreamClass;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

class SearchResultDTOTest {

    private HadithSummaryDTO createSummary(
            int id, Double score) {

        return new HadithSummaryDTO(
                id,
                "001A",
                "Reference",
                "Collection > Book > Chapter",
                "  نص الحديث  ",
                "Arabic",
                score,
                "Arabic"
        );
    }

    @Test
    void searchResultPreservesCompleteObjectGraph()
            throws Exception {

        SearchResultDTO original = new SearchResultDTO(
                "context-001",
                List.of(
                        createSummary(10, 0.85),
                        createSummary(20, null)
                )
        );

        SearchResultDTO restored =
                roundTrip(original, SearchResultDTO.class);

        assertNotSame(original, restored);

        assertEquals("context-001",
                restored.getContextId());

        assertEquals(2, restored.getRows().size());

        for (int i = 0; i < original.getRows().size(); i++) {

            HadithSummaryDTO expected =
                    original.getRows().get(i);

            HadithSummaryDTO actual =
                    restored.getRows().get(i);

            assertNotSame(expected, actual);

            assertEquals(expected.getHadithId(),
                    actual.getHadithId());

            assertEquals(expected.getHadithNumber(),
                    actual.getHadithNumber());

            assertEquals(expected.getSourceReference(),
                    actual.getSourceReference());

            assertEquals(expected.getLocation(),
                    actual.getLocation());

            assertEquals(expected.getPreview(),
                    actual.getPreview());

            assertEquals(expected.getLanguage(),
                    actual.getLanguage());

            assertEquals(expected.getScore(),
                    actual.getScore());

            assertEquals(expected.getMatchedIn(),
                    actual.getMatchedIn());
        }
    }

    @Test
    void searchResultSupportsEmptyResults()
            throws Exception {

        SearchResultDTO original =
                new SearchResultDTO(
                        "empty-context",
                        List.of());

        SearchResultDTO restored =
                roundTrip(original, SearchResultDTO.class);

        assertEquals("empty-context",
                restored.getContextId());

        assertTrue(restored.getRows().isEmpty());
    }

    @Test
    void searchResultProtectsOriginalRows()
            throws Exception {

        List<HadithSummaryDTO> rows =
                new ArrayList<>();

        rows.add(createSummary(10, 0.85));

        SearchResultDTO original =
                new SearchResultDTO("context-002", rows);

        rows.clear();

        assertEquals(1, original.getRows().size());

        SearchResultDTO restored =
                roundTrip(original, SearchResultDTO.class);

        assertEquals(1, restored.getRows().size());

        assertThrows(
                UnsupportedOperationException.class,
                () -> restored.getRows().clear());
    }

    @Test
    void searchResultRejectsInvalidConstruction() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new SearchResultDTO(
                        null, List.of()));

        assertThrows(
                IllegalArgumentException.class,
                () -> new SearchResultDTO(
                        "", List.of()));

        assertThrows(
                IllegalArgumentException.class,
                () -> new SearchResultDTO(
                        "   ", List.of()));

        assertThrows(
                NullPointerException.class,
                () -> new SearchResultDTO(
                        "context", null));
    }

    @Test
    void searchResultHasExpectedSerialVersionUID() {

        assertEquals(
                1L,
                ObjectStreamClass
                        .lookup(SearchResultDTO.class)
                        .getSerialVersionUID()
        );
    }
}