package hadithdb.pl;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

import hadithdb.bll.BLLFacade;
import hadithdb.dal.DALFacade;
import hadithdb.dto.BookDTO;
import hadithdb.dto.BrowseRow;
import hadithdb.dto.ChapterDTO;
import hadithdb.dto.CollectionDTO;
import hadithdb.dto.GlossaryEntryDTO;
import hadithdb.dto.GradeDefinitionDTO;
import hadithdb.dto.HadithDTO;
import hadithdb.dto.HadithDetailsDTO;
import hadithdb.dto.HadithFilterCriteria;
import hadithdb.dto.NarratorDTO;
import hadithdb.dto.SearchRecordDTO;
import hadithdb.dto.TopicDTO;
import hadithdb.dto.TranslationDTO;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TitledPane;
import javafx.scene.control.ToggleButton;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

@EnabledIfSystemProperty(named = "uc10.gui.tests", matches = "true")
class LiveReaderViewTest
{
    private Stage stage;
    private Data data;
    private DataChangeModel changes;

    @BeforeAll static void startJavaFX() throws Exception
    {
        CountDownLatch ready = new CountDownLatch(1);
        Runnable init = () -> { Platform.setImplicitExit(false); ready.countDown(); };
        try { Platform.startup(init); }
        catch (IllegalStateException alreadyStarted) { Platform.runLater(init); }
        assertTrue(ready.await(10, TimeUnit.SECONDS));
    }

    @AfterEach void closeStage() throws Exception
    {
        fx(() -> { if (stage != null) stage.close(); return null; });
    }

    @Test void hierarchyAndGlossaryUpdateInPlaceAndDeletedParentReturnsToRoot() throws Exception
    {
        fx(() -> {
            openReader();
            openRow("Open /"); // collections -> books
            TableView<?> books = table();
            books.getSelectionModel().select(0);
            data.books = List.of(data.books.get(0), new BookDTO(4, 1, 2, "Another book", ""));
            changes.publish(DataChangeType.BOOK);
            assertSame(books, table());
            assertEquals(2, books.getItems().size());
            assertEquals(2, ((BrowseRow) books.getSelectionModel().getSelectedItem()).getId());
            openRow("Open /"); // books -> chapters
            TableView<?> chapters = table();
            data.chapters = List.of(data.chapters.get(0), new ChapterDTO(4, 2, 2, "Another chapter", ""));
            changes.publish(DataChangeType.CHAPTER);
            assertSame(chapters, table());
            assertEquals(2, chapters.getItems().size());
            openRow("Open Glossary /");
            TableView<?> glossary = table();
            assertTrue(glossary.getItems().isEmpty());
            data.glossary = List.of(new GlossaryEntryDTO(1, 0, 3, "صبر", "صبر", "Explanation"));
            changes.publish(DataChangeType.GLOSSARY);
            assertSame(glossary, table());
            assertEquals(1, glossary.getItems().size());
            glossary.getSelectionModel().select(0);
            data.glossary = List.of(new GlossaryEntryDTO(1, 0, 3, "صبر", "صبر", "Revised"));
            changes.publish(DataChangeType.GLOSSARY);
            assertEquals("Revised", ((GlossaryEntryDTO) glossary.getSelectionModel().getSelectedItem()).getUrduExplanation());
            data.collectionPresent = false;
            changes.publish(DataChangeType.COLLECTION);
            assertNotSame(glossary, table());
            assertTrue(table().getItems().isEmpty());
            assertNotNull(stage.getScene().lookup("#browse-view-hadith"));
            return null;
        });
    }

    @Test void hadithRefreshReappliesExistingFilterAndSortNotUnappliedDraft() throws Exception
    {
        fx(() -> {
            openReader();
            button("#browse-view-hadith").fire();
            ((TitledPane) stage.getScene().lookup("#browse-filters")).setExpanded(true);
            stage.getScene().getRoot().applyCss();
            stage.getScene().getRoot().layout();
            combo("#filter-topic").getSelectionModel().select(1);
            combo("#filter-sort").getSelectionModel().select(2);
            button("#filter-apply").fire();
            return null;
        });
        await(() -> !table().isDisabled() && ids().equals(List.of(8, 7)));
        fx(() -> {
            table().getSelectionModel().select(0);
            combo("#filter-sort").getSelectionModel().select(1); // Unapplied draft.
            data.records = List.of(data.records.get(0), data.records.get(1), record(9, "Reference 2"));
            data.topicMatches = Set.of(7, 8, 9);
            changes.publish(DataChangeType.HADITH);
            return null;
        });
        await(() -> !table().isDisabled() && ids().equals(List.of(9, 8, 7)));
        fx(() -> {
            assertEquals(8, ((BrowseRow) table().getSelectionModel().getSelectedItem()).getId());
            assertEquals(1, combo("#filter-sort").getSelectionModel().getSelectedIndex());
            data.topicMatches = Set.of(9, 7);
            changes.publish(DataChangeType.METADATA);
            return null;
        });
        await(() -> !table().isDisabled() && ids().equals(List.of(9, 7)));
        fx(() -> { assertNull(table().getSelectionModel().getSelectedItem()); return null; });
    }

    @Test void openDetailsRefreshTranslationAndMetadataAndBackCatchesUpList() throws Exception
    {
        fx(() -> {
            openReader();
            button("#browse-view-hadith").fire();
            openRow("Open /");
            return null;
        });
        await(() -> hasLabel("Original translation"));
        fx(() -> {
            data.translation = "Revised translation";
            changes.publish(DataChangeType.TRANSLATION);
            return null;
        });
        await(() -> hasLabel("Revised translation"));
        fx(() -> {
            data.detailTopics = List.of("Mercy");
            changes.publish(DataChangeType.METADATA);
            return null;
        });
        await(() -> hasLabel("Mercy"));
        fx(() -> {
            data.records = List.of(data.records.get(0), data.records.get(1), record(9, "Reference 2"));
            changes.publish(DataChangeType.HADITH);
            button("#details-back").fire();
            return null;
        });
        await(() -> table() != null && table().getItems().size() == 3);
    }

    @Test void detachedObserverIgnoresEventsAndCatchesUpOnlyOnceOnReturn() throws Exception
    {
        DataChangeModel model = new DataChangeModel();
        AtomicInteger refreshes = new AtomicInteger();
        VBox[] nodes = fx(() -> {
            VBox root = new VBox();
            VBox view = new VBox();
            new Scene(root);
            ReaderViewObserver.observe(view, model, refreshes::incrementAndGet, DataChangeType.HADITH);
            root.getChildren().add(view);
            model.publish(DataChangeType.GLOSSARY);
            assertEquals(0, refreshes.get());
            model.publish(DataChangeType.HADITH);
            assertEquals(1, refreshes.get());
            root.getChildren().remove(view);
            model.publish(DataChangeType.HADITH);
            model.publish(DataChangeType.HADITH);
            assertEquals(1, refreshes.get());
            root.getChildren().add(view);
            return new VBox[] {root, view};
        });
        fx(() -> {
            assertEquals(2, refreshes.get());
            model.publish(DataChangeType.HADITH);
            assertEquals(3, refreshes.get());
            nodes[0].getChildren().remove(nodes[1]);
            model.publish(DataChangeType.HADITH);
            assertEquals(3, refreshes.get());
            return null;
        });
    }

    private void openReader()
    {
        data = new Data();
        changes = new DataChangeModel();
        stage = new Stage();
        MainWindow window = new MainWindow(stage, new BLLFacade(data), changes);
        window.showCollections();
        ((ToggleButton) stage.getScene().lookup("#reader-mode")).fire();
    }

    private void openRow(String prefix)
    {
        table().getSelectionModel().select(0);
        stage.getScene().getRoot().applyCss();
        stage.getScene().getRoot().lookupAll(".button").stream()
                .filter(node -> node instanceof Button).map(Button.class::cast)
                .filter(button -> button.getText().startsWith(prefix))
                .findFirst().orElseThrow().fire();
    }

    private TableView<?> table() { return (TableView<?>) stage.getScene().lookup(".table-view"); }
    private Button button(String selector) { return (Button) stage.getScene().lookup(selector); }
    private ComboBox<?> combo(String selector) { return (ComboBox<?>) stage.getScene().lookup(selector); }
    private List<Integer> ids()
    {
        return table().getItems().stream().map(row -> ((BrowseRow) row).getId()).collect(Collectors.toList());
    }
    private boolean hasLabel(String text)
    {
        return stage.getScene().getRoot().lookupAll(".label").stream()
                .filter(node -> node instanceof Label).map(Label.class::cast)
                .anyMatch(label -> text.equals(label.getText()));
    }

    private void await(Callable<Boolean> condition) throws Exception
    {
        long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
        while (System.nanoTime() < end)
        {
            if (fx(() -> { stage.getScene().getRoot().applyCss(); return condition.call(); })) return;
            Thread.sleep(25);
        }
        fail("Reader did not show the expected refreshed data");
    }

    private static <T> T fx(Callable<T> work) throws Exception
    {
        FutureTask<T> task = new FutureTask<>(work);
        Platform.runLater(task);
        return task.get(10, TimeUnit.SECONDS);
    }

    private static SearchRecordDTO record(int id, String ref)
    {
        return new SearchRecordDTO(id, String.valueOf(id), ref, "عربي", "Collection", 1, "Book", 1, "Chapter");
    }

    private static class Data extends DALFacade
    {
        boolean collectionPresent = true;
        List<BookDTO> books = List.of(new BookDTO(2, 1, 1, "Book", ""));
        List<ChapterDTO> chapters = List.of(new ChapterDTO(3, 2, 1, "Chapter", ""));
        List<GlossaryEntryDTO> glossary = List.of();
        volatile List<SearchRecordDTO> records = List.of(record(7, "Reference 20"), record(8, "Reference 10"));
        volatile Set<Integer> topicMatches = Set.of(7, 8);
        volatile String translation = "Original translation";
        volatile List<String> detailTopics = List.of("Patience");

        Data() { super(null, null, null, null, null, null, null); }
        @Override public List<CollectionDTO> getAllCollections() {
            return collectionPresent ? List.of(getCollectionById(1)) : List.of();
        }
        @Override public CollectionDTO getCollectionById(int id) {
            return id == 1 && collectionPresent ? new CollectionDTO(1, "Collection", "", "", "", "") : null;
        }
        @Override public boolean collectionExists(int id) { return getCollectionById(id) != null; }
        @Override public List<BookDTO> getBooksByCollection(int id) { return books; }
        @Override public BookDTO getBookById(int id) {
            return books.stream().filter(book -> book.getId() == id).findFirst().orElse(null);
        }
        @Override public List<ChapterDTO> getChaptersByBook(int id) { return chapters; }
        @Override public ChapterDTO getChapterById(int id) {
            return chapters.stream().filter(chapter -> chapter.getId() == id).findFirst().orElse(null);
        }
        @Override public List<GlossaryEntryDTO> getGlossaryEntriesByChapterId(int id) { return glossary; }
        @Override public List<NarratorDTO> getAllNarrators() { return List.of(); }
        @Override public List<GradeDefinitionDTO> getAllGradeDefinitions() { return List.of(); }
        @Override public List<TopicDTO> getAllTopics() { return List.of(new TopicDTO(5, "Patience", "")); }
        @Override public boolean topicExists(int id) { return id == 5; }
        @Override public List<SearchRecordDTO> findMatchingHadith(HadithFilterCriteria criteria) {
            List<SearchRecordDTO> result = new ArrayList<>();
            for (SearchRecordDTO row : records) {
                if (criteria.hasBaseSet() && !criteria.getBaseHadithIds().contains(row.getHadithId())) continue;
                if (criteria.getTopicId() != 0 && !topicMatches.contains(row.getHadithId())) continue;
                result.add(row);
            }
            return result;
        }
        @Override public HadithDetailsDTO loadHadithDetails(int id) {
            HadithDTO hadith = new HadithDTO(id, 3, String.valueOf(id), "عربي", "Reference", null, null, null);
            return new HadithDetailsDTO(hadith, "Collection", "Book", "Chapter",
                    List.of(new TranslationDTO(1, id, "English", translation, "")),
                    List.of(), detailTopics, List.of());
        }
    }
}
