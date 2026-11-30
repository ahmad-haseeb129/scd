package hadithdb.pl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import hadithdb.bll.BLLFacade;
import hadithdb.dal.DALFacade;
import hadithdb.dto.BookDTO;
import hadithdb.dto.BrowseRow;
import hadithdb.dto.ChapterDTO;
import hadithdb.dto.CollectionDTO;
import hadithdb.dto.DailyHadithDTO;
import hadithdb.dto.GradeDefinitionDTO;
import hadithdb.dto.HadithDTO;
import hadithdb.dto.HadithDetailsDTO;
import hadithdb.dto.HadithFilterCriteria;
import hadithdb.dto.HadithSummaryDTO;
import hadithdb.dto.NarratorDTO;
import hadithdb.dto.SearchRecordDTO;
import hadithdb.dto.SearchTextDTO;
import hadithdb.dto.TopicDTO;
import hadithdb.dto.GlossaryEntryDTO;
import hadithdb.dto.TranslationDTO;
import javafx.application.Platform;
import javafx.geometry.NodeOrientation;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.TitledPane;
import javafx.scene.control.ToggleButton;
import javafx.stage.Stage;

@EnabledIfSystemProperty(named = "uc11.gui.tests", matches = "true")
class HadithDetailsNavigationTest {
    private Stage stage;
    private MainWindow window;

    @BeforeAll
    static void toolkit() throws Exception {
        CountDownLatch ready = new CountDownLatch(1);
        try {
            Platform.startup(() -> {
                Platform.setImplicitExit(false);
                ready.countDown();
            });
        } catch (IllegalStateException running) {
            Platform.runLater(ready::countDown);
        }
        assertTrue(ready.await(10, TimeUnit.SECONDS));
    }

    @BeforeEach
    void openWindow() throws Exception {
        fx(() -> {
            stage = new Stage();
            window = new MainWindow(stage, new BLLFacade(new ReaderData()));
            stage.show();
            return null;
        });
    }

    @AfterEach
    void close() throws Exception {
        fx(() -> {
            stage.close();
            return null;
        });
    }

    @Test
    void backKeepsTheSameHierarchyListQueryAndSelectedRow() throws Exception {
        BrowsePanel browse = fx(() -> {
            ((ToggleButton) stage.getScene().lookup("#reader-mode")).fire();
            for (int level = 0; level < 3; level++) {
                TableView<?> table = (TableView<?>) stage.getScene().lookup(".table-view");
                table.getSelectionModel().select(0);
                openRow();
            }
            TableView<?> table = (TableView<?>) stage.getScene().lookup(".table-view");
            BrowsePanel page = (BrowsePanel) table.getParent();
            ((TextField) page.lookup(".text-field")).setText("Reference 8");
            table.getSelectionModel().select(0);
            openRow();
            return page;
        });
        await("#details-language");
        fx(() -> {
            assertTrue(stage.getScene().getRoot().lookupAll(".label").stream()
                    .anyMatch(node -> "Reference 8".equals(((Label) node).getText())));
            button("#details-back").fire();
            assertSame(stage.getScene(), browse.getScene());
            assertEquals("Reference 8", ((TextField) browse.lookup(".text-field")).getText());
            TableView<?> table = (TableView<?>) browse.getCenter();
            assertEquals(1, table.getItems().size());
            assertEquals(8, ((BrowseRow) table.getSelectionModel().getSelectedItem()).getId());
            return null;
        });
    }

    @Test
    void hierarchyFiltersRetainChapterContextAndRestoreOriginalRows() throws Exception {
        BrowsePanel panel = fx(() -> {
            BrowsePanel page = openHierarchy();
            ((TitledPane) page.lookup("#browse-filters")).setExpanded(true);
            stage.getScene().getRoot().applyCss();
            stage.getScene().getRoot().layout();
            assertEquals(2, browseRows().getItems().size());
            ((ComboBox<?>) page.lookup("#filter-topic")).getSelectionModel().select(1);
            button("#filter-apply").fire();
            return page;
        });
        await("#browse-hadith-results");
        fx(() -> {
            assertEquals(1, browseRows().getItems().size());
            browseRows().getSelectionModel().select(0);
            assertEquals(8, ((BrowseRow) browseRows().getItems().get(0)).getId());
            openRow();
            return null;
        });
        await("#details-language");
        fx(() -> {
            button("#details-back").fire();
            stage.getScene().getRoot().applyCss();
            stage.getScene().getRoot().layout();
            assertSame(stage.getScene(), panel.getScene());
            assertEquals(8, ((BrowseRow) browseRows().getSelectionModel().getSelectedItem()).getId());
            assertTrue(((Label) panel.lookup("#filter-status")).getText().contains("Patience"));
            ((ComboBox<?>) panel.lookup("#filter-topic")).getSelectionModel().select(2);
            button("#filter-apply").fire();
            return null;
        });
        await("#browse-hadith-results");
        fx(() -> {
            assertTrue(browseRows().getItems().isEmpty());
            assertTrue(((Label) panel.lookup("#filter-status")).getText().contains("No matches"));
            assertEquals(2, ((ComboBox<?>) panel.lookup("#filter-topic")).getSelectionModel().getSelectedIndex());
            button("#filter-clear").fire();
            return null;
        });
        await("#browse-hadith-results");
        fx(() -> {
            assertEquals(List.of(7, 8), browseIds());
            return null;
        });
    }

    @Test
    void hierarchySortUsesReferencesOrSourceOrderWithoutAddingOtherChapterRows() throws Exception {
        fx(() -> {
            window = new MainWindow(stage, new BLLFacade(new ReaderData() {
                @Override public HadithDTO getHadithById(int id) {
                    return new HadithDTO(id, id == 9 ? 2 : 1, String.valueOf(id), "عربي",
                            id == 7 ? "Reference 20" : "Reference 2", null, null, null);
                }
                @Override public List<SearchRecordDTO> getAllSearchRecords() {
                    return List.of(
                            new SearchRecordDTO(7, "7", "Reference 20", "عربي", "Collection", 1, "Book", 1, "Chapter"),
                            new SearchRecordDTO(8, "8", "Reference 2", "عربي", "Collection", 1, "Book", 1, "Chapter"),
                            new SearchRecordDTO(9, "9", "Reference 1", "عربي", "Collection", 1, "Book", 2, "Other chapter"));
                }
            }));
            BrowsePanel page = openHierarchy();
            ((TitledPane) page.lookup("#browse-filters")).setExpanded(true);
            stage.getScene().getRoot().applyCss();
            stage.getScene().getRoot().layout();
            assertEquals(List.of(7, 8), browseIds());
            ((ComboBox<?>) page.lookup("#filter-sort")).getSelectionModel().select(2);
            button("#filter-apply").fire();
            return null;
        });
        await("#browse-hadith-results");
        fx(() -> {
            assertEquals(List.of(8, 7), browseIds());
            ((ComboBox<?>) stage.getScene().lookup("#filter-sort")).getSelectionModel().select(1);
            button("#filter-apply").fire();
            return null;
        });
        await("#browse-hadith-results");
        fx(() -> {
            assertEquals(List.of(7, 8), browseIds());
            return null;
        });
    }

    @Test
    void broaderHierarchyListsExposeOnlyRelevantFilters() throws Exception {
        for (int level = 0; level < 4; level++) {
            final int depth = level;
            fx(() -> {
                window = new MainWindow(stage, new BLLFacade(new ReaderData()));
                ((ToggleButton) stage.getScene().lookup("#reader-mode")).fire();
                for (int i = 0; i < depth; i++) {
                    TableView<?> table = (TableView<?>) stage.getScene().lookup(".table-view");
                    table.getSelectionModel().select(0);
                    openRow();
                }
                if (depth < 3) button("#browse-view-hadith").fire();
                ((TitledPane) stage.getScene().lookup("#browse-filters")).setExpanded(true);
                stage.getScene().getRoot().applyCss();
                stage.getScene().getRoot().layout();
                assertEquals(List.of(7, 8), browseIds());
                ComboBox<?> collection = (ComboBox<?>) stage.getScene().lookup("#filter-collection");
                ComboBox<?> book = (ComboBox<?>) stage.getScene().lookup("#filter-book");
                ComboBox<?> chapter = (ComboBox<?>) stage.getScene().lookup("#filter-chapter");
                assertEquals(depth > 0, collection.isDisabled());
                assertEquals(depth > 0 ? 1 : 0, collection.getSelectionModel().getSelectedIndex());
                assertEquals(depth > 1 ? 1 : 0, book.getSelectionModel().getSelectedIndex());
                assertEquals(depth > 2 ? 1 : 0, chapter.getSelectionModel().getSelectedIndex());
                if (depth == 0) collection.getSelectionModel().select(1);
                if (depth < 2) assertFalse(book.isDisabled());
                if (depth < 2) book.getSelectionModel().select(1);
                if (depth < 3) assertFalse(chapter.isDisabled());
                if (depth < 3) chapter.getSelectionModel().select(1);
                ((ComboBox<?>) stage.getScene().lookup("#filter-topic")).getSelectionModel().select(1);
                button("#filter-apply").fire();
                return null;
            });
            await("#browse-hadith-results");
            fx(() -> {
                assertEquals(List.of(8), browseIds());
                button("#filter-clear").fire();
                return null;
            });
            await("#browse-hadith-results");
            fx(() -> {
                assertEquals(List.of(7, 8), browseIds());
                assertEquals(depth > 0 ? 1 : 0, ((ComboBox<?>) stage.getScene().lookup("#filter-collection")).getSelectionModel().getSelectedIndex());
                assertEquals(depth > 1 ? 1 : 0, ((ComboBox<?>) stage.getScene().lookup("#filter-book")).getSelectionModel().getSelectedIndex());
                assertEquals(depth > 2 ? 1 : 0, ((ComboBox<?>) stage.getScene().lookup("#filter-chapter")).getSelectionModel().getSelectedIndex());
                assertTrue(((TitledPane) stage.getScene().lookup("#browse-filters")).getText().contains("0 active"));
                return null;
            });
        }
    }

    @Test
    void browseBackIsBeforeOpenAndReturnsOneLevelAtATime() throws Exception {
        fx(() -> {
            ((ToggleButton) stage.getScene().lookup("#reader-mode")).fire();
            assertNull(button("#browse-back"));
            for (int level = 0; level < 3; level++) {
                ((TableView<?>) stage.getScene().lookup(".table-view")).getSelectionModel().select(0);
                openRow();
                Button back = button("#browse-back");
                assertNotNull(back);
                assertFalse(back.isDisabled());
                javafx.scene.layout.HBox buttons = (javafx.scene.layout.HBox) back.getParent();
                assertSame(back, buttons.getChildren().get(0));
                assertTrue(((Button) buttons.getChildren().get(1)).getText().startsWith("Open /"));
            }
            for (int level = 0; level < 3; level++) button("#browse-back").fire();
            assertNull(button("#browse-back"));
            button("#browse-view-hadith").fire();
            assertEquals(List.of(7, 8), browseIds());
            button("#browse-back").fire();
            assertNull(button("#browse-back"));
            return null;
        });
    }

    @Test
    void glossaryBackReturnsToTheListThatOpenedIt() throws Exception {
        fx(() -> {
            ((ToggleButton) stage.getScene().lookup("#reader-mode")).fire();
            ((TableView<?>) stage.getScene().lookup(".table-view")).getSelectionModel().select(0);
            openRow();
            assertTrue(hasHeading("Books / "));

            // Book glossary is opened from the Books list, so Back returns to the Books list,
            // not into that book's chapters (the previous breadcrumb).
            ((TableView<?>) stage.getScene().lookup(".table-view")).getSelectionModel().select(0);
            openGlossary();
            assertTrue(hasHeading("Book glossary / "));
            button("#browse-back").fire();
            assertTrue(hasHeading("Books / "));
            assertFalse(hasHeading("Chapters / "));

            // Chapter glossary is opened from the Chapters list, so Back returns there, not into
            // that chapter's Hadith list.
            ((TableView<?>) stage.getScene().lookup(".table-view")).getSelectionModel().select(0);
            openRow();
            ((TableView<?>) stage.getScene().lookup(".table-view")).getSelectionModel().select(0);
            openGlossary();
            assertTrue(hasHeading("Chapter glossary / "));
            button("#browse-back").fire();
            assertTrue(hasHeading("Chapters / "));
            assertNull(stage.getScene().lookup("#browse-hadith-results"));
            return null;
        });
    }

    private boolean hasHeading(String prefix) {
        stage.getScene().getRoot().applyCss();
        return stage.getScene().getRoot().lookupAll(".label").stream()
                .anyMatch(node -> ((Label) node).getText() != null && ((Label) node).getText().startsWith(prefix));
    }

    private void openGlossary() {
        stage.getScene().getRoot().applyCss();
        Button glossary = stage.getScene().getRoot().lookupAll(".button").stream()
                .map(Button.class::cast)
                .filter(b -> b.getText().startsWith("Open Glossary /"))
                .findFirst().orElseThrow();
        glossary.fire();
    }

    private BrowsePanel openHierarchy() {
        ((ToggleButton) stage.getScene().lookup("#reader-mode")).fire();
        for (int level = 0; level < 3; level++) {
            assertNull(stage.getScene().lookup("#browse-filters"));
            TableView<?> table = (TableView<?>) stage.getScene().lookup(".table-view");
            table.getSelectionModel().select(0);
            openRow();
        }
        return (BrowsePanel) browseRows().getParent();
    }

    private TableView<?> browseRows() {
        return (TableView<?>) stage.getScene().lookup("#browse-hadith-results");
    }

    private List<Integer> browseIds() {
        List<Integer> ids = new java.util.ArrayList<>();
        for (Object row : browseRows().getItems()) ids.add(((BrowseRow) row).getId());
        return ids;
    }

    @Test
    void searchOpensRealDetailsAndBackKeepsQueryResultsAndSelection() throws Exception {
        SearchPanel panel = fx(() -> {
            ((ToggleButton) stage.getScene().lookup("#reader-mode")).fire();
            ((ToggleButton) stage.getScene().lookup("#reader-search-nav")).fire();
            TextField query = (TextField) stage.getScene().lookup("#search-query");
            query.setText("Reference 8");
            button("#search-submit").fire();
            return (SearchPanel) ((TableView<?>) stage.getScene().lookup("#search-results")).getParent();
        });
        await("#search-results");
        fx(() -> {
            TableView<?> table = (TableView<?>) panel.lookup("#search-results");
            assertEquals(1, table.getItems().size());
            table.getSelectionModel().select(0);
            assertEquals(8, ((HadithSummaryDTO) table.getSelectionModel().getSelectedItem()).getHadithId());
            button("#search-open").fire();
            return null;
        });
        await("#details-language");
        fx(() -> {
            assertTrue(stage.getScene().getRoot().lookupAll(".label").stream()
                    .anyMatch(node -> "Reference 8".equals(((Label) node).getText())));
            button("#details-back").fire();
            assertSame(stage.getScene(), panel.getScene());
            assertEquals("Reference 8", ((TextField) panel.lookup("#search-query")).getText());
            TableView<?> table = (TableView<?>) panel.lookup("#search-results");
            assertEquals(1, table.getItems().size());
            assertEquals(8, ((HadithSummaryDTO) table.getSelectionModel().getSelectedItem()).getHadithId());
            return null;
        });
    }

    @Test
    void searchFilteringKeepsBaseRowsAndBackRestoresAppliedFilter() throws Exception {
        fx(() -> {
            ((ToggleButton) stage.getScene().lookup("#reader-mode")).fire();
            ((ToggleButton) stage.getScene().lookup("#reader-search-nav")).fire();
            ((TextField) stage.getScene().lookup("#search-query")).setText("Reference");
            button("#search-submit").fire();
            return null;
        });
        await("#search-results");
        fx(() -> {
            ((TitledPane) stage.getScene().lookup("#search-filters")).setExpanded(true);
            stage.getScene().getRoot().applyCss();
            assertEquals(2, searchRows().getItems().size());
            ((ComboBox<?>) stage.getScene().lookup("#filter-topic")).getSelectionModel().select(1);
            button("#filter-apply").fire();
            return null;
        });
        await("#search-results");
        fx(() -> {
            assertEquals(1, searchRows().getItems().size());
            searchRows().getSelectionModel().select(0);
            assertEquals(8, selectedSearchRow().getHadithId());
            button("#search-open").fire();
            return null;
        });
        await("#details-language");
        fx(() -> {
            button("#details-back").fire();
            stage.getScene().getRoot().applyCss();
            assertEquals(8, selectedSearchRow().getHadithId());
            assertTrue(((Label) stage.getScene().lookup("#filter-status")).getText().contains("Patience"));
            ((ComboBox<?>) stage.getScene().lookup("#filter-topic")).getSelectionModel().select(2);
            button("#filter-apply").fire();
            return null;
        });
        await("#search-results");
        fx(() -> {
            assertTrue(searchRows().getItems().isEmpty());
            assertTrue(((Label) stage.getScene().lookup("#filter-status")).getText().contains("No matches"));
            assertEquals(2, ((ComboBox<?>) stage.getScene().lookup("#filter-topic")).getSelectionModel().getSelectedIndex());
            button("#filter-clear").fire();
            return null;
        });
        await("#search-results");
        fx(() -> { assertEquals(2, searchRows().getItems().size()); return null; });
    }

    @Test
    void similarityFilteringPreservesOriginalScoreAndPreview() throws Exception {
        fx(() -> {
            ((ToggleButton) stage.getScene().lookup("#reader-mode")).fire();
            ((ToggleButton) stage.getScene().lookup("#reader-search-nav")).fire();
            ((TextField) stage.getScene().lookup("#search-query")).setText("Reference 7");
            button("#search-submit").fire();
            return null;
        });
        await("#search-results");
        fx(() -> {
            searchRows().getSelectionModel().select(0);
            button("#search-find-similar").fire();
            button("#search-similar-submit").fire();
            return null;
        });
        await("#search-results");
        HadithSummaryDTO original = fx(() -> {
            assertEquals(1, searchRows().getItems().size());
            HadithSummaryDTO row = (HadithSummaryDTO) searchRows().getItems().get(0);
            assertNotNull(row.getScore());
            ((TitledPane) stage.getScene().lookup("#search-filters")).setExpanded(true);
            stage.getScene().getRoot().applyCss();
            ((ComboBox<?>) stage.getScene().lookup("#filter-topic")).getSelectionModel().select(1);
            ((ComboBox<?>) stage.getScene().lookup("#filter-sort")).getSelectionModel().select(2);
            button("#filter-apply").fire();
            return row;
        });
        await("#search-results");
        fx(() -> {
            assertEquals(1, searchRows().getItems().size());
            assertSame(original, searchRows().getItems().get(0));
            return null;
        });
    }

    private TableView<?> searchRows() {
        return (TableView<?>) stage.getScene().lookup("#search-results");
    }

    private HadithSummaryDTO selectedSearchRow() {
        return (HadithSummaryDTO) searchRows().getSelectionModel().getSelectedItem();
    }

    @Test
    void dailyOpensRealDetailsAndReceivesOnlyExplicitPreference() throws Exception {
        fx(() -> {
            ((ToggleButton) stage.getScene().lookup("#reader-mode")).fire();
            ((ToggleButton) stage.getScene().lookup("#daily-nav")).fire();
            window.setPreferredReaderLanguage("French");
            return null;
        });
        await("#daily-details");
        fx(() -> { button("#daily-details").fire(); return null; });
        await("#details-language");
        fx(() -> {
            assertEquals("English", language("#details-language").getValue());
            assertEquals("French", window.getPreferredReaderLanguage());
            assertTrue(stage.getScene().getRoot().lookupAll(".label").stream()
                    .anyMatch(node -> ((Label) node).getText().contains("Preferred language unavailable")));
            language("#details-language").setValue("Urdu");
            Label text = (Label) stage.getScene().lookup("#details-translation");
            assertEquals("اردو ترجمہ", text.getText());
            assertEquals(NodeOrientation.RIGHT_TO_LEFT, text.getNodeOrientation());
            assertEquals("Urdu", window.getPreferredReaderLanguage());
            button("#details-back").fire();
            return null;
        });
        await("#daily-details");
        fx(() -> {
            assertEquals("Urdu", language("#daily-languages").getValue());
            assertEquals("Reference 7", ((Label) stage.getScene().lookup("#daily-reference")).getText());
            return null;
        });
    }

    @SuppressWarnings("unchecked")
    private ComboBox<String> language(String selector) {
        return (ComboBox<String>) stage.getScene().lookup(selector);
    }

    private Button button(String selector) {
        return (Button) stage.getScene().lookup(selector);
    }

    private void await(String selector) throws Exception {
        long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
        while (System.nanoTime() < end) {
            if (fx(() -> {
                stage.getScene().getRoot().applyCss();
                Node node = stage.getScene().lookup(selector);
                return node != null && !node.isDisabled();
            })) {
                return;
            }
            Thread.sleep(25);
        }
        fail("Screen did not show " + selector);
    }

    private static <T> T fx(Callable<T> work) throws Exception {
        FutureTask<T> task = new FutureTask<>(work);
        Platform.runLater(task);
        return task.get(10, TimeUnit.SECONDS);
    }

    private void openRow() {
        stage.getScene().getRoot().applyCss();
        Button open = stage.getScene().getRoot().lookupAll(".button").stream()
                .map(Button.class::cast)
                .filter(b -> b.getText().startsWith("Open /"))
                .findFirst().orElseThrow();
        open.fire();
    }

    private static class ReaderData extends DALFacade {
        ReaderData() {
            super(null, null, null, null, null, null, null);
        }

        @Override
        public List<GlossaryEntryDTO> getGlossaryEntriesByBookId(int bookId) {
            return List.of();
        }

        @Override
        public List<GlossaryEntryDTO> getGlossaryEntriesByChapterId(int chapterId) {
            return List.of();
        }

        @Override
        public DailyHadithDTO getDailyHadithByDate(LocalDate date) {
            return new DailyHadithDTO(date, 7);
        }

        @Override
        public CollectionDTO getCollectionById(int id) {
            return new CollectionDTO(id, "Collection", null, null, null, null);
        }

        @Override
        public List<CollectionDTO> getAllCollections() {
            return List.of(getCollectionById(1));
        }

        @Override
        public BookDTO getBookById(int id) {
            return new BookDTO(id, 1, 1, "Book", null);
        }

        @Override
        public List<BookDTO> getBooksByCollection(int id) {
            return List.of(getBookById(1));
        }

        @Override
        public ChapterDTO getChapterById(int id) {
            return new ChapterDTO(id, 1, 1, "Chapter", null);
        }

        @Override
        public List<ChapterDTO> getChaptersByBook(int id) {
            return List.of(getChapterById(1));
        }

        @Override
        public List<HadithDTO> getHadithByChapterId(int id) {
            return List.of(getHadithById(7), getHadithById(8));
        }

        @Override
        public HadithDTO getHadithById(int id) {
            return new HadithDTO(id, 1, String.valueOf(id), "عربي", "Reference " + id, null, null, null);
        }

        @Override
        public List<TranslationDTO> getTranslationByHadithId(int id) {
            return List.of(new TranslationDTO(1, id, "English", "English text", "Translator A"),
                    new TranslationDTO(2, id, "Urdu", "اردو ترجمہ", null));
        }

        @Override
        public List<SearchRecordDTO> getAllSearchRecords() {
            return List.of(new SearchRecordDTO(7, "7", "Reference 7", "عربي", "Collection", 1, "Book", 1, "Chapter"),
                    new SearchRecordDTO(8, "8", "Reference 8", "عربي", "Collection", 1, "Book", 1, "Chapter"));
        }

        @Override
        public List<SearchTextDTO> getAllTranslationTexts() { return List.of(); }

        @Override
        public List<SearchTextDTO> getAllNarratorNames() { return List.of(); }

        @Override
        public List<SearchTextDTO> getAllTopicNames() { return List.of(); }

        @Override public List<NarratorDTO> getAllNarrators() { return List.of(); }
        @Override public List<GradeDefinitionDTO> getAllGradeDefinitions() { return List.of(); }
        @Override public List<TopicDTO> getAllTopics() {
            return List.of(new TopicDTO(5, "Patience", ""), new TopicDTO(6, "Unused", ""));
        }
        @Override public boolean collectionExists(int id) { return id == 1; }
        @Override public boolean topicExists(int id) { return id == 5 || id == 6; }
        @Override public List<SearchRecordDTO> findMatchingHadith(HadithFilterCriteria criteria) {
            List<SearchRecordDTO> result = new java.util.ArrayList<>();
            for (SearchRecordDTO row : getAllSearchRecords()) {
                if (criteria.hasBaseSet() && !criteria.getBaseHadithIds().contains(row.getHadithId())) continue;
                if (criteria.getTopicId() == 6 || (criteria.getTopicId() == 5 && row.getHadithId() != 8)) continue;
                result.add(row);
            }
            return result;
        }
        @Override public List<SearchTextDTO> getTextsByLanguage(String language) {
            return List.of(new SearchTextDTO(7, language, "عربي"), new SearchTextDTO(8, language, "عربي"));
        }

        @Override
        public HadithDetailsDTO loadHadithDetails(int id) {
            return new HadithDetailsDTO(getHadithById(id), "Collection", "Book", "Chapter",
                    getTranslationByHadithId(id), List.of(), List.of(), List.of());
        }
    }
}
