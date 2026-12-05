package hadithdb.dto;

import java.io.Serializable;
import java.util.List;

/** Server-generated search results and their original context. */
public final class SearchResultDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String contextId;
    private final List<HadithSummaryDTO> rows;

    public SearchResultDTO(String contextId,
                           List<HadithSummaryDTO> rows) {

        if (contextId == null || contextId.isBlank()) {
            throw new IllegalArgumentException(
                    "Search context ID is required.");
        }

        this.contextId = contextId;
        this.rows = List.copyOf(rows);
    }

    public String getContextId() {
        return contextId;
    }

    public List<HadithSummaryDTO> getRows() {
        return rows;
    }
}