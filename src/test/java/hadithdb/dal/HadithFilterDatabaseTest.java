package hadithdb.dal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import hadithdb.dto.HadithFilterCriteria;
import hadithdb.dto.SearchRecordDTO;

/** Exercises actual SQL against an isolated database, following the existing DAL test convention. */
class HadithFilterDatabaseTest
{
    private String databaseName;
    private String previousDatabase;
    private final IHadithFilterDAO dao = new HadithFilterDAO();

    @BeforeEach
    void setUp() throws SQLException
    {
        previousDatabase = System.getProperty("db.name");
        databaseName = "hadith_test_filter_" + System.nanoTime();
        System.setProperty("db.name", databaseName);
        DBConnection.initializeSchema();
        try (Connection connection = DBConnection.getConnection(); Statement s = connection.createStatement())
        {
            s.executeUpdate("INSERT INTO collection (id, name) VALUES (1,'Alpha'),(2,'Beta')");
            s.executeUpdate("INSERT INTO book (id, collection_id, book_number, title) VALUES "
                    + "(1,1,1,'One'),(2,1,2,'Two'),(3,2,1,'Three')");
            s.executeUpdate("INSERT INTO chapter (id, book_id, chapter_number, title) VALUES "
                    + "(1,1,1,'First'),(2,1,2,'Second'),(3,2,1,'Third'),(4,3,1,'Fourth')");
            s.executeUpdate("INSERT INTO hadith (id, chapter_id, hadith_number, arabic_text, source_reference) VALUES "
                    + "(1,1,'2','original text','Ref 2'),(2,1,'10','text 2','Ref 10'),"
                    + "(3,2,'1','text 3','Ref 3'),(4,3,'1','text 4','Ref 4'),(5,4,'1','text 5','Ref 5')");
            s.executeUpdate("INSERT INTO narrator (id, display_name) VALUES (1,'N1'),(2,'N2')");
            s.executeUpdate("INSERT INTO topic (id, name) VALUES (1,'T1'),(2,'T2')");
            s.executeUpdate("INSERT INTO authenticity_grade (id, label) VALUES (1,'G1'),(2,'G2')");
            s.executeUpdate("INSERT INTO hadith_narrator (hadith_id, narrator_id) VALUES (1,1),(2,1),(3,2)");
            s.executeUpdate("INSERT INTO hadith_topic (hadith_id, topic_id) VALUES (1,1),(3,1),(4,2)");
            s.executeUpdate("INSERT INTO hadith_grade (hadith_id, grade_id, grading_authority) VALUES "
                    + "(1,1,'Authority A'),(1,1,'Authority B'),(2,2,'Authority A'),(3,1,'Authority A')");
        }
    }

    @AfterEach
    void tearDown() throws SQLException
    {
        try (Connection connection = DBConnection.getConnection(); Statement s = connection.createStatement())
        {
            s.execute("DROP DATABASE `" + databaseName + "`");
        }
        finally
        {
            if (previousDatabase == null) System.clearProperty("db.name");
            else System.setProperty("db.name", previousDatabase);
        }
    }

    @Test void noFilters_returnsAllIncludingUnclassified()
    {
        assertEquals(Arrays.asList(1,2,3,4,5), ids(HadithFilterCriteria.builder().build()));
    }

    @Test void collectionFilter()
    {
        assertEquals(Arrays.asList(1,2,3,4), ids(HadithFilterCriteria.builder().collection(1).build()));
    }

    @Test void bookFilter()
    {
        assertEquals(Arrays.asList(1,2,3), ids(HadithFilterCriteria.builder().collection(1).book(1).build()));
    }

    @Test void chapterFilter()
    {
        assertEquals(Arrays.asList(1,2), ids(HadithFilterCriteria.builder().collection(1).book(1).chapter(1).build()));
    }

    @Test void narratorFilter()
    {
        assertEquals(Arrays.asList(1,2), ids(HadithFilterCriteria.builder().narrator(1).build()));
    }

    @Test void topicFilter()
    {
        assertEquals(Arrays.asList(1,3), ids(HadithFilterCriteria.builder().topic(1).build()));
    }

    @Test void gradeFilter_multipleAuthoritiesDoNotDuplicateRows()
    {
        assertEquals(Arrays.asList(1,3), ids(HadithFilterCriteria.builder().grade(1).build()));
    }

    @Test void allSixFilters_useAndSemantics()
    {
        assertEquals(Collections.singletonList(1), ids(HadithFilterCriteria.builder()
                .collection(1).book(1).chapter(1).narrator(1).topic(1).grade(1).build()));
    }

    @Test void incompatibleFilters_returnNoRows()
    {
        assertTrue(ids(HadithFilterCriteria.builder().collection(2).book(1).build()).isEmpty());
        assertTrue(ids(HadithFilterCriteria.builder().narrator(1).topic(2).build()).isEmpty());
    }

    @Test void baseSet_restrictsResultsAndIgnoresDuplicateIds()
    {
        assertEquals(Collections.singletonList(3), ids(HadithFilterCriteria.builder()
                .grade(1).baseHadithIds(Arrays.asList(3,3,5,999)).build()));
    }

    @Test void emptyBaseSet_returnsNothing()
    {
        assertTrue(ids(HadithFilterCriteria.builder().baseHadithIds(Collections.emptyList()).build()).isEmpty());
    }

    @Test void unknownFilterId_returnsNothing()
    {
        assertTrue(ids(HadithFilterCriteria.builder().narrator(999).build()).isEmpty());
    }

    @Test void clearingFilters_restoresBaseMembership()
    {
        HadithFilterCriteria criteria = HadithFilterCriteria.builder().grade(1).baseHadithIds(Arrays.asList(2,3,5)).build();
        assertEquals(Collections.singletonList(3), ids(criteria));
        assertEquals(Arrays.asList(2,3,5), ids(criteria.cleared()));
    }

    @Test void result_preservesOriginalTextAndHierarchy()
    {
        SearchRecordDTO row = dao.findMatchingHadith(HadithFilterCriteria.builder()
                .baseHadithIds(Collections.singletonList(1)).build()).get(0);
        assertEquals("original text", row.getArabicText());
        assertEquals("Ref 2", row.getSourceReference());
        assertEquals("2", row.getHadithNumber());
        assertEquals("Alpha", row.getCollectionName());
        assertEquals(1, row.getBookNumber());
        assertEquals("One", row.getBookTitle());
        assertEquals(1, row.getChapterNumber());
        assertEquals("First", row.getChapterTitle());
    }

    private List<Integer> ids(HadithFilterCriteria criteria)
    {
        return dao.findMatchingHadith(criteria).stream().map(SearchRecordDTO::getHadithId)
                .sorted().collect(Collectors.toList());
    }
}
