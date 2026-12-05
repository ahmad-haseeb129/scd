package hadithdb.pl;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

import hadithdb.bll.BLLFacade;
import hadithdb.dal.DALFacade;
import hadithdb.dto.CollectionDTO;
import hadithdb.dto.BrowseRow;
import hadithdb.dto.GradeDefinitionDTO;
import hadithdb.dto.HadithFilterCriteria;
import hadithdb.dto.NarratorDTO;
import hadithdb.dto.SearchRecordDTO;
import hadithdb.dto.TopicDTO;
import javafx.application.Platform;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TitledPane;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.stage.Stage;
import javafx.stage.Window;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

@EnabledIfSystemProperty(named = "uc10.gui.tests", matches = "true")
class ReaderWindowTest
{
    @BeforeAll static void startJavaFX() throws Exception
    {
        CountDownLatch ready = new CountDownLatch(1);
        Runnable init = () -> { Platform.setImplicitExit(false); ready.countDown(); };
        try { Platform.startup(init); }
        catch (IllegalStateException alreadyStarted) { Platform.runLater(init); }
        assertTrue(ready.await(10, TimeUnit.SECONDS));
    }

    @Test void readerWindowIsIndependentAndDoesNotOpenDuplicates() throws Exception
    {
        fx(() -> {
            Stage primary = new Stage();
            try {
                MainWindow main = new MainWindow(primary, new BLLFacade(new Data()));
                main.showCollections();
                Button open = (Button) primary.getScene().lookup("#open-reader-window");
                open.fire();
                Stage child = readerStage(primary);
                assertTrue(primary.isShowing());
                assertTrue(child.isShowing());
                assertNull(child.getScene().lookup("#reader-mode"));
                assertNull(child.getScene().lookup("#open-reader-window"));
                assertNotNull(child.getScene().lookup("#reader-search-nav"));
                open.fire();
                assertSame(child, readerStage(primary));
                child.close();
                assertTrue(primary.isShowing());
                open.fire();
                Stage reopened = readerStage(primary);
                assertNotSame(child, reopened);
                primary.close();
                assertFalse(reopened.isShowing());
            } finally { primary.close(); }
            return null;
        });
    }

    @Test void topicSaveRefreshesOpenReaderOnceAndClosingDetachesObserver() throws Exception
    {
        fx(() -> {
            Data data = new Data();
            BLLFacade business = new BLLFacade(data);
            Stage primary = new Stage();
            try {
                MainWindow main = new MainWindow(primary, business);
                main.showCollections();
                ((Button) primary.getScene().lookup("#open-reader-window")).fire();
                Stage child = readerStage(primary);
                ((Button) child.getScene().lookup("#browse-view-hadith")).fire();
                ((TitledPane) child.getScene().lookup("#browse-filters")).setExpanded(true);
                child.getScene().getRoot().applyCss();
                child.getScene().getRoot().layout();
                ComboBox<?> topics = (ComboBox<?>) child.getScene().lookup("#filter-topic");
                assertNotNull(topics);
                assertEquals(2, topics.getItems().size());
                topics.getSelectionModel().select(1);
                int reads = data.topicReads;
                business.topics().saveTopic(new TopicDTO(0, "Mercy", ""));
                assertEquals(3, topics.getItems().size());
                assertEquals(1, topics.getSelectionModel().getSelectedIndex());
                assertEquals(reads + 1, data.topicReads);
                child.close();
                reads = data.topicReads;
                business.topics().saveTopic(new TopicDTO(0, "Gratitude", ""));
                assertEquals(reads, data.topicReads);
            } finally { primary.close(); }
            return null;
        });
    }

    @Test void collectionSaveUpdatesTheExistingReaderTableWithoutNavigation() throws Exception
    {
        fx(() -> {
            Data data = new Data();
            Stage primary = new Stage();
            try {
                MainWindow main = new MainWindow(primary, new BLLFacade(data));
                main.showCollections();
                ((Button) primary.getScene().lookup("#open-reader-window")).fire();
                Stage child = readerStage(primary);
                TableView<?> readerTable = (TableView<?>) child.getScene().lookup(".table-view");
                assertNotNull(readerTable);
                readerTable.getSelectionModel().select(0);
                TextField search = (TextField) child.getScene().lookup(".text-field");
                search.setText("Collection");
                TextField name = primary.getScene().getRoot().lookupAll(".text-field").stream()
                        .filter(node -> node instanceof TextField && node.getParent() instanceof GridPane)
                        .map(TextField.class::cast)
                        .filter(field -> GridPane.getRowIndex(field) == null || GridPane.getRowIndex(field) == 0)
                        .findFirst().orElseThrow();
                Button add = primary.getScene().getRoot().lookupAll(".button").stream()
                        .filter(node -> node instanceof Button)
                        .map(Button.class::cast)
                        .filter(button -> button.getText().startsWith("Add collection"))
                        .findFirst().orElseThrow();
                int before = data.collectionReads;
                add.fire(); // Blank name must not publish a change.
                assertEquals(before, data.collectionReads);
                name.setText("Second Collection");
                add.fire();
                assertSame(readerTable, child.getScene().lookup(".table-view"));
                assertEquals(2, readerTable.getItems().size());
                assertEquals("Second Collection", ((BrowseRow) readerTable.getItems().get(1)).getTitle());
                assertEquals(1, ((BrowseRow) readerTable.getSelectionModel().getSelectedItem()).getId());
                assertEquals("Collection", search.getText());
                child.close();
                before = data.collectionReads;
                name.setText("Third Collection");
                add.fire();
                // Only the admin reloads; the closed reader does not query again.
                assertEquals(before + 1, data.collectionReads);
            } finally { primary.close(); }
            return null;
        });
    }

    private static Stage readerStage(Stage primary)
    {
        List<Stage> children = new ArrayList<>();
        for (Window window : Window.getWindows())
            if (window instanceof Stage && ((Stage) window).getOwner() == primary && window.isShowing())
                children.add((Stage) window);
        assertEquals(1, children.size());
        return children.get(0);
    }

    private static <T> T fx(Callable<T> work) throws Exception
    {
        FutureTask<T> task = new FutureTask<>(work);
        Platform.runLater(task);
        return task.get(10, TimeUnit.SECONDS);
    }

    private static class Data extends DALFacade
    {
        private final List<TopicDTO> topics = new ArrayList<>(List.of(new TopicDTO(5, "Patience", "")));
        int topicReads;
        int collectionReads;
        private final List<CollectionDTO> collections = new ArrayList<>(
                List.of(new CollectionDTO(1, "Collection", "", "", "", "")));

        Data() { super(null, null, null, null, null, null, null); }
        @Override public List<CollectionDTO> getAllCollections() {
            collectionReads++;
            return List.copyOf(collections);
        }
        @Override public int insertCollection(CollectionDTO dto) {
            int id = collections.size() + 1;
            collections.add(new CollectionDTO(id, dto.getName(), dto.getCompiler(), dto.getDescription(),
                    dto.getEdition(), dto.getPublicationInfo()));
            return id;
        }
        @Override public List<NarratorDTO> getAllNarrators() { return List.of(); }
        @Override public List<GradeDefinitionDTO> getAllGradeDefinitions() { return List.of(); }
        @Override public List<TopicDTO> getAllTopics() {
            topicReads++;
            return List.copyOf(topics);
        }
        @Override public int insertTopic(TopicDTO dto) {
            int id = 5 + topics.size();
            topics.add(new TopicDTO(id, dto.getName(), dto.getDescription()));
            return id;
        }
        @Override public List<SearchRecordDTO> findMatchingHadith(HadithFilterCriteria criteria) {
            return List.of();
        }
    }
}
