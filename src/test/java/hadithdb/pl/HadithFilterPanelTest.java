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
import javafx.application.Platform;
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
        Data() { super(null, null, null, null, null, null, null); }
        @Override public List<CollectionDTO> getAllCollections() { return List.of(getCollectionById(1)); }
        @Override public CollectionDTO getCollectionById(int id) { return new CollectionDTO(1, "Collection", "", "", "", ""); }
        @Override public List<BookDTO> getBooksByCollection(int id) { return List.of(getBookById(2)); }
        @Override public BookDTO getBookById(int id) { return new BookDTO(2, 1, 1, "Book", ""); }
        @Override public List<ChapterDTO> getChaptersByBook(int id) { return List.of(new ChapterDTO(3, 2, 1, "Chapter", "")); }
        @Override public List<NarratorDTO> getAllNarrators() { return List.of(new NarratorDTO(4, "Narrator", "", "", "", "")); }
        @Override public List<TopicDTO> getAllTopics() { return List.of(new TopicDTO(5, "Patience", "")); }
        @Override public List<GradeDefinitionDTO> getAllGradeDefinitions() { return List.of(new GradeDefinitionDTO(6, "Sahih", "")); }
    }
}
