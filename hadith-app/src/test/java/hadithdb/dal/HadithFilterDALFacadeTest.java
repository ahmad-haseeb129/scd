package hadithdb.dal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;

import hadithdb.dto.HadithFilterCriteria;
import hadithdb.dto.SearchRecordDTO;
import hadithdb.exception.ConfigurationException;
import hadithdb.exception.DataAccessException;
import hadithdb.stubs.StubSearchDAO;

class HadithFilterDALFacadeTest
{
    @Test
    void factory_createsIndependentMySQLFilterDAOs()
    {
        IDAOFactory factory = new MySQLDAOFactory();
        IHadithFilterDAO first = factory.createHadithFilterDAO();
        assertTrue(first instanceof HadithFilterDAO);
        assertNotSame(first, factory.createHadithFilterDAO());
    }

    @Test
    void facade_delegatesCriteriaAndReturnsDAOResult()
    {
        StubFilterDAO stub = new StubFilterDAO();
        HadithFilterCriteria criteria = HadithFilterCriteria.builder().topic(4).build();
        IDALFacade facade = facade(stub);
        assertSame(stub.rows, facade.findMatchingHadith(criteria));
        assertSame(criteria, stub.criteria);
        assertEquals(1, stub.calls);
    }

    @Test
    void factoryConstructor_wiresFilterDAO()
    {
        StubFilterDAO stub = new StubFilterDAO();
        IDAOFactory factory = new MySQLDAOFactory() {
            @Override
            public IHadithFilterDAO createHadithFilterDAO()
            {
                return stub;
            }
        };
        HadithFilterCriteria criteria = HadithFilterCriteria.builder().build();
        assertSame(stub.rows, new DALFacade(factory).findMatchingHadith(criteria));
        assertSame(criteria, stub.criteria);
    }

    @Test
    void legacyConstructors_keepSearchAndReportMissingFilterDAO()
    {
        HadithFilterCriteria criteria = HadithFilterCriteria.builder().build();
        DALFacade legacy = new DALFacade(null, null, null, null, null, null, null);
        assertThrows(ConfigurationException.class, () -> legacy.findMatchingHadith(criteria));
        StubSearchDAO search = new StubSearchDAO().addHadith(1, "1", "R1", "text");
        DALFacade withSearch = search.facade();
        assertEquals(1, withSearch.getAllSearchRecords().size());
        assertThrows(ConfigurationException.class, () -> withSearch.findMatchingHadith(criteria));
    }

    @Test
    void facade_propagatesDataAccessFailure()
    {
        DataAccessException failure = new DataAccessException("Database unavailable", null);
        IDALFacade facade = facade(criteria -> { throw failure; });
        assertSame(failure, assertThrows(DataAccessException.class,
                () -> facade.findMatchingHadith(HadithFilterCriteria.builder().build())));
    }

    private static DALFacade facade(IHadithFilterDAO dao)
    {
        return new DALFacade(null, null, null, null, null, null, null, null, null,
                null, null, null, null, null, null, null, null, dao);
    }

    private static final class StubFilterDAO implements IHadithFilterDAO
    {
        private final List<SearchRecordDTO> rows = Collections.singletonList(
                new SearchRecordDTO(1, "1", "R1", "text", "C", 1, "B", 1, "Ch"));
        private HadithFilterCriteria criteria;
        private int calls;

        @Override
        public List<SearchRecordDTO> findMatchingHadith(HadithFilterCriteria criteria)
        {
            this.criteria = criteria;
            calls++;
            return rows;
        }
    }
}
