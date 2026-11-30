package hadithdb.pl;

import static org.junit.jupiter.api.Assertions.*;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import hadithdb.bll.BLLFacade;
import hadithdb.dal.DALFacade;
import hadithdb.dto.*;
import hadithdb.exception.DataAccessException;
import javafx.application.Platform;
import javafx.event.Event;
import javafx.scene.control.ComboBoxBase;
import javafx.scene.Scene;
import javafx.scene.layout.VBox;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;

@EnabledIfSystemProperty(named = "uc10.gui.tests", matches = "true")
class HadithFilterPanelTest
{
    @BeforeAll static void startJavaFX() throws Exception
    {
        CountDownLatch ready = new CountDownLatch(1);
        Runnable init = () -> { Platform.setImplicitExit(false); ready.countDown(); };
        try { Platform.startup(init); }
        catch (IllegalStateException alreadyStarted) { Platform.runLater(init); }
        assertTrue(ready.await(10, TimeUnit.SECONDS));
    }

    @Test void hierarchyResetsWhenParentChanges() throws Exception
    {
        fx(() -> {
            HadithFilterPanel panel = panel();
            assertTrue(box(panel, "book").isDisabled());
            assertTrue(box(panel, "chapter").isDisabled());
            box(panel, "collection").getSelectionModel().select(1);
            box(panel, "book").getSelectionModel().select(1);
            box(panel, "chapter").getSelectionModel().select(1);
            assertEquals(3, panel.criteria().getChapterId());
            box(panel, "collection").getSelectionModel().select(0);
            assertEquals(0, panel.criteria().getBookId());
            assertEquals(0, panel.criteria().getChapterId());
            assertTrue(box(panel, "chapter").isDisabled());
            return null;
        });
    }

    @Test void applySubmitsCombinedCriteriaAndExplicitSort() throws Exception
    {
        fx(() -> {
            AtomicReference<HadithFilterCriteria> applied = new AtomicReference<>();
            AtomicReference<Boolean> original = new AtomicReference<>();
            HadithFilterPanel panel = new HadithFilterPanel(new BLLFacade(new Data()), true,
                    (c, o) -> { applied.set(c); original.set(o); });
            assertTrue(panel.isOriginalOrder());
            box(panel, "topic").getSelectionModel().select(1);
            box(panel, "grade").getSelectionModel().select(1);
            box(panel, "sort").getSelectionModel().select(2);
            ((Button) panel.lookup("#filter-apply")).fire();
            assertEquals(5, applied.get().getTopicId());
            assertEquals(6, applied.get().getGradeId());
            assertEquals(HadithSortOrder.HADITH_REFERENCE, applied.get().getSortOrder());
            assertFalse(original.get());
            return null;
        });
    }

    @Test void clearSubmitsNoFiltersAndRetainsSort() throws Exception
    {
        fx(() -> {
            AtomicReference<HadithFilterCriteria> applied = new AtomicReference<>();
            HadithFilterPanel panel = new HadithFilterPanel(new BLLFacade(new Data()), false,
                    (c, o) -> applied.set(c));
            box(panel, "narrator").getSelectionModel().select(1);
            box(panel, "sort").getSelectionModel().select(2);
            ((Button) panel.lookup("#filter-clear")).fire();
            assertFalse(applied.get().isFiltered());
            assertEquals(HadithSortOrder.HADITH_REFERENCE, applied.get().getSortOrder());
            return null;
        });
    }

    @Test void zeroResultsRetainsSelectionsAndDisplaysActiveFilter() throws Exception
    {
        fx(() -> {
            HadithFilterPanel panel = panel();
            box(panel, "topic").getSelectionModel().select(1);
            panel.showResult(panel.criteria(), 0);
            assertEquals(5, panel.criteria().getTopicId());
            String status = ((Label) panel.lookup("#filter-status")).getText();
            assertTrue(status.contains("Patience"));
            assertTrue(status.contains("No matches"));
            return null;
        });
    }

    @Test void nonZeroResultsShowTheCountAndEveryActiveFilter() throws Exception
    {
        fx(() -> {
            HadithFilterPanel panel = panel();
            box(panel, "narrator").getSelectionModel().select(1);
            box(panel, "topic").getSelectionModel().select(1);
            box(panel, "grade").getSelectionModel().select(1);
            panel.showResult(panel.criteria(), 3);
            String status = ((Label) panel.lookup("#filter-status")).getText();
            assertTrue(status.contains("Metadata matches / نتائج: 3"), status);
            assertTrue(status.contains("Narrator"), status);
            assertTrue(status.contains("Patience"), status);
            assertTrue(status.contains("Sahih"), status);
            assertFalse(status.contains("No matches"), status);
            return null;
        });
    }

    @Test void noActiveFiltersShowNoneWithTheCount() throws Exception
    {
        fx(() -> {
            HadithFilterPanel panel = panel();
            panel.showResult(panel.criteria(), 2);
            String status = ((Label) panel.lookup("#filter-status")).getText();
            assertTrue(status.contains("Active filters / فعال فلٹر: None"), status);
            assertTrue(status.contains("Metadata matches / نتائج: 2"), status);
            return null;
        });
    }

    @Test void reloadKeepsValidSelectionsAndAppliedSort() throws Exception
    {
        fx(() -> {
            HadithFilterPanel panel = panel();
            box(panel, "collection").getSelectionModel().select(1);
            box(panel, "book").getSelectionModel().select(1);
            box(panel, "chapter").getSelectionModel().select(1);
            box(panel, "topic").getSelectionModel().select(1);
            box(panel, "sort").getSelectionModel().select(2);
            HadithFilterCriteria applied = panel.criteria();
            panel.showResult(applied, 2, false);
            panel.reloadOptions();
            assertEquals(applied, panel.criteria());
            box(panel, "sort").getSelectionModel().select(0);
            assertTrue(((Label) panel.lookup("#filter-status")).getText().contains("Hadith reference"));
            return null;
        });
    }

    @Test void observedChangeRefreshesOptionsWithoutResettingSelections() throws Exception
    {
        fx(() -> {
            Data data = new Data();
            DataChangeModel changes = new DataChangeModel();
            HadithFilterPanel panel = observedPanel(data, changes);
            VBox root = new VBox(panel);
            Scene scene = new Scene(root);
            try {
                box(panel, "topic").getSelectionModel().select(1);
                data.extraTopic = true;
                changes.publish(DataChangeType.TOPIC);
                assertEquals(3, box(panel, "topic").getItems().size());
                assertEquals(5, panel.criteria().getTopicId());
                assertTrue(panel.isOriginalOrder());
            } finally { root.getChildren().clear(); }
            return null;
        });
    }

    @Test void unchangedDropdownDoesNotQueryAndFailedRefreshCanRetry() throws Exception
    {
        fx(() -> {
            Data data = new Data();
            DataChangeModel changes = new DataChangeModel();
            HadithFilterPanel panel = observedPanel(data, changes);
            assertNull(panel.lookup("#filter-reload"));
            int before = data.topicReads;
            Event.fireEvent(box(panel, "topic"), new Event(ComboBoxBase.ON_SHOWING));
            assertEquals(before, data.topicReads);
            data.collectionFailure = new DataAccessException("Offline", null);
            panel.reloadOptions();
            data.collectionFailure = null;
            data.extraTopic = true;
            Event.fireEvent(box(panel, "topic"), new Event(ComboBoxBase.ON_SHOWING));
            assertEquals(3, box(panel, "topic").getItems().size());
            return null;
        });
    }

    @Test void detachedPanelCatchesUpOnceAndResubscribes() throws Exception
    {
        fx(() -> {
            Data data = new Data();
            DataChangeModel changes = new DataChangeModel();
            HadithFilterPanel panel = observedPanel(data, changes);
            VBox root = new VBox(panel);
            Scene scene = new Scene(root);
            try {
                root.getChildren().clear();
                int before = data.topicReads;
                data.extraTopic = true;
                changes.publish(DataChangeType.TOPIC);
                changes.publish(DataChangeType.TOPIC);
                assertEquals(before, data.topicReads);
                root.getChildren().add(panel);
                assertEquals(before + 1, data.topicReads);
                assertEquals(3, box(panel, "topic").getItems().size());
                changes.publish(DataChangeType.TOPIC);
                assertEquals(before + 2, data.topicReads);
            } finally { root.getChildren().clear(); }
            return null;
        });
    }

    private static HadithFilterPanel observedPanel(Data data, DataChangeModel changes)
    {
        return new HadithFilterPanel(new BLLFacade(data), true, (c, o) -> {},
                HadithFilterCriteria.builder().build(), changes);
    }

    @Test void reloadReportsExpectedDatabaseFailure() throws Exception
    {
        fx(() -> {
            Data data = new Data();
            HadithFilterPanel panel = new HadithFilterPanel(new BLLFacade(data), true, (c, o) -> {});
            data.collectionFailure = new DataAccessException("Test database failure", null);
            panel.reloadOptions();
            assertTrue(((Label) panel.lookup("#filter-error")).getText().contains("Test database failure"));
            return null;
        });
    }

    @Test void reloadDoesNotSwallowUnexpectedProgrammingFailure() throws Exception
    {
        fx(() -> {
            Data data = new Data();
            HadithFilterPanel panel = new HadithFilterPanel(new BLLFacade(data), true, (c, o) -> {});
            data.collectionFailure = new IllegalStateException("Unexpected failure");
            assertSame(data.collectionFailure, assertThrows(IllegalStateException.class, panel::reloadOptions));
            return null;
        });
    }

    private static HadithFilterPanel panel()
    {
        return new HadithFilterPanel(new BLLFacade(new Data()), true, (c, o) -> {});
    }

    private static ComboBox<?> box(HadithFilterPanel panel, String name)
    {
        return (ComboBox<?>) panel.lookup("#filter-" + name);
    }

    private static <T> T fx(Callable<T> work) throws Exception
    {
        FutureTask<T> task = new FutureTask<>(work);
        Platform.runLater(task);
        return task.get(10, TimeUnit.SECONDS);
    }

    private static class Data extends DALFacade
    {
        boolean extraTopic;
        int topicReads;
        RuntimeException collectionFailure;
        Data() { super(null, null, null, null, null, null, null); }
        @Override public List<CollectionDTO> getAllCollections() {
            if (collectionFailure != null) throw collectionFailure;
            return List.of(getCollectionById(1));
        }
        @Override public CollectionDTO getCollectionById(int id) { return new CollectionDTO(1, "Collection", "", "", "", ""); }
        @Override public List<BookDTO> getBooksByCollection(int id) { return List.of(getBookById(2)); }
        @Override public BookDTO getBookById(int id) { return new BookDTO(2, 1, 1, "Book", ""); }
        @Override public List<ChapterDTO> getChaptersByBook(int id) { return List.of(new ChapterDTO(3, 2, 1, "Chapter", "")); }
        @Override public List<NarratorDTO> getAllNarrators() { return List.of(new NarratorDTO(4, "Narrator", "", "", "", "")); }
        @Override public List<TopicDTO> getAllTopics() { topicReads++; return extraTopic ? List.of(new TopicDTO(5, "Patience", ""), new TopicDTO(7, "Mercy", ""))
                : List.of(new TopicDTO(5, "Patience", "")); }
        @Override public List<GradeDefinitionDTO> getAllGradeDefinitions() { return List.of(new GradeDefinitionDTO(6, "Sahih", "")); }
    }
}
