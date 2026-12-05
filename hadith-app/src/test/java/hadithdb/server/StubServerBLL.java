package hadithdb.server;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import hadithdb.bll.BLLFacade;
import hadithdb.bll.HadithFilterBO;
import hadithdb.bll.HadithSearchBO;
import hadithdb.dto.HadithFilterCriteria;
import hadithdb.dto.HadithSummaryDTO;

/**
 * The real business layer over {@link StubServerDAL}, with search and filtering replaced by
 * recording stubs so the server's search-context handling can be checked on its own.
 */
class StubServerBLL extends BLLFacade {

    static final LocalDate TODAY = LocalDate.of(2026, 12, 4);

    final StubServerDAL dal;
    final RecordingSearch search;
    final RecordingFilter filter;

    StubServerBLL(StubServerDAL dal) {
        super(dal, Clock.fixed(TODAY.atStartOfDay().toInstant(ZoneOffset.UTC), ZoneOffset.UTC));
        this.dal = dal;
        this.search = new RecordingSearch(dal);
        this.filter = new RecordingFilter(dal);
    }

    @Override
    public HadithSearchBO search() {
        return search;
    }

    @Override
    public HadithFilterBO filter() {
        return filter;
    }

    static HadithSummaryDTO row(int id) {
        return new HadithSummaryDTO(id, String.valueOf(id), "Ref " + id, "Book > Chapter", "Preview " + id,
                "", null, "");
    }

    static final class RecordingSearch extends HadithSearchBO {
        String lastQuery;

        RecordingSearch(StubServerDAL dal) {
            super(dal);
        }

        @Override
        public List<HadithSummaryDTO> searchText(String query) {
            lastQuery = query;
            return new ArrayList<>(List.of(row(3), row(1), row(2)));
        }
    }

    static final class RecordingFilter extends HadithFilterBO {
        List<HadithSummaryDTO> receivedRows;
        boolean receivedOriginalOrder;

        RecordingFilter(StubServerDAL dal) {
            super(dal);
        }

        @Override
        public List<HadithSummaryDTO> filter(HadithFilterCriteria criteria, List<HadithSummaryDTO> originalRows,
                boolean originalOrder) {
            receivedRows = originalRows;
            receivedOriginalOrder = originalOrder;
            return originalRows.subList(0, 1);
        }
    }

    /** A clock the test moves forward by hand. */
    static final class MovableClock extends Clock {
        private volatile Instant now = Instant.parse("2026-12-04T09:00:00Z");

        void advance(Duration by) {
            now = now.plus(by);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }
}
