package hadithdb.dal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import hadithdb.bll.ReaderBO;
import hadithdb.dto.BookDTO;
import hadithdb.dto.BrowseRow;
import hadithdb.dto.ChapterDTO;
import hadithdb.dto.CollectionDTO;
import hadithdb.dto.HadithDTO;
import hadithdb.dto.TranslationDTO;

class ReaderOrderingDatabaseTest {
    private String database;
    private ReaderBO reader;

    @BeforeEach
    void setUp() {
        database = "hadith_test_uc08_" + System.nanoTime();
        System.setProperty("db.name", database);
        DBConnection.initializeSchema();
        reader = new ReaderBO(new DALFacade(new MySQLDAOFactory()));
    }

    @AfterEach
    void cleanUp() throws SQLException {
        try (Connection connection = DBConnection.getConnection();
             Statement statement = connection.createStatement()) {
            statement.execute("DROP DATABASE `" + database + "`");
        } finally {
            System.clearProperty("db.name");
        }
    }

    private int collection(String name) {
        return new CollectionDAO().insertCollection(new CollectionDTO(0, name, null, null, null, null));
    }

    private int book(int collection, int number) {
        return new BookDAO().insertBook(new BookDTO(0, collection, number, "Book " + number, null));
    }

    private int chapter(int book, int number) {
        return new ChapterDAO().insertChapter(new ChapterDTO(0, book, number, "Chapter " + number, null));
    }

    private void hadith(int chapter, String number) {
        new HadithDAO().insertHadithWithTranslation(
                new HadithDTO(0, chapter, number, "نص " + number, "Ref " + number, null, null, null),
                new TranslationDTO(0, 0, "English", "Text " + number, null));
    }

    private static List<String> numbers(List<BrowseRow> rows) {
        return rows.stream().map(BrowseRow::getNumber).collect(Collectors.toList());
    }

    private static List<String> titles(List<BrowseRow> rows) {
        return rows.stream().map(BrowseRow::getTitle).collect(Collectors.toList());
    }

    @Test
    void collectionRows_savedOutOfOrder_comeBackByName() {
        collection("Sunan Abi Dawud");
        collection("Sahih Muslim");
        collection("Muwatta Malik");

        assertEquals(Arrays.asList("Muwatta Malik", "Sahih Muslim", "Sunan Abi Dawud"),
                titles(reader.collectionRows()));
    }

    @Test
    void bookRows_savedOutOfOrder_comeBackByNumberNotText() {
        int c = collection("Collection");
        book(c, 10);
        book(c, 2);
        book(c, 1);

        assertEquals(Arrays.asList("1", "2", "10"), numbers(reader.bookRows(c)));
    }

    @Test
    void chapterRows_savedOutOfOrder_comeBackByNumberNotText() {
        int b = book(collection("Collection"), 1);
        chapter(b, 12);
        chapter(b, 3);
        chapter(b, 1);

        assertEquals(Arrays.asList("1", "3", "12"), numbers(reader.chapterRows(b)));
    }

    @Test
    void hadithRows_savedOutOfOrder_comeBackInNaturalNumberOrder() {
        int ch = chapter(book(collection("Collection"), 1), 1);
        hadith(ch, "10");
        hadith(ch, "2");
        hadith(ch, "1");
        hadith(ch, "100");

        assertEquals(Arrays.asList("1", "2", "10", "100"), numbers(reader.hadithRows(ch)));
    }

    @Test
    void hadithRows_showNumberAndSourceReference() {
        int ch = chapter(book(collection("Collection"), 1), 1);
        hadith(ch, "7");

        BrowseRow row = reader.hadithRows(ch).get(0);
        assertEquals("7", row.getNumber());
        assertEquals("Ref 7", row.getTitle());
    }

    @Test
    void everyLevel_emptyParent_returnsNoRows() {
        int c = collection("Empty collection");
        int b = book(collection("Other"), 1);
        int ch = chapter(b, 1);

        assertTrue(reader.bookRows(c).isEmpty());
        assertTrue(reader.chapterRows(book(c, 5)).isEmpty());
        assertTrue(reader.hadithRows(ch).isEmpty());
    }

    @Test
    void browsingTwice_unchangedData_givesTheSameOrder() {
        int ch = chapter(book(collection("Collection"), 1), 1);
        hadith(ch, "10");
        hadith(ch, "2");

        assertEquals(numbers(reader.hadithRows(ch)), numbers(reader.hadithRows(ch)));
    }
}
