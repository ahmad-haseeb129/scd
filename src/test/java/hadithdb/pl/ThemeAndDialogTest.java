package hadithdb.pl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

import hadithdb.bll.BLLFacade;
import hadithdb.dal.DALFacade;
import hadithdb.dto.CollectionDTO;
import hadithdb.dto.DeletionImpactDTO;
import hadithdb.dto.GradeDefinitionDTO;
import hadithdb.dto.NarratorDTO;
import hadithdb.dto.TopicDTO;
import javafx.application.Platform;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.stage.Stage;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

/** The shared look and safety defaults: the delete dialog, form keyboard defaults and the theme. */
@EnabledIfSystemProperty(named = "uc10.gui.tests", matches = "true")
class ThemeAndDialogTest
{
    @BeforeAll
    static void startJavaFX() throws Exception
    {
        CountDownLatch ready = new CountDownLatch(1);
        Runnable init = () ->
        {
            Platform.setImplicitExit(false);
            ready.countDown();
        };
        try
        {
            Platform.startup(init);
        }
        catch (IllegalStateException alreadyStarted)
        {
            Platform.runLater(init);
        }
        assertTrue(ready.await(10, TimeUnit.SECONDS));
    }

    @Test
    void deleteDialogDefaultsToCancelAndNamesTheRecord() throws Exception
    {
        fx(() ->
        {
            DeletionImpactDTO impact = new DeletionImpactDTO(2);
            Alert alert = FxConfirmer.createDialog(Messages.CONFIRM_DELETE_TITLE,
                    FxConfirmer.message("Sahih", impact));
            Button cancel = (Button) alert.getDialogPane().lookupButton(FxConfirmer.CANCEL);
            Button delete = (Button) alert.getDialogPane().lookupButton(FxConfirmer.DELETE);
            assertNotNull(cancel);
            assertNotNull(delete);
            assertTrue(cancel.isDefaultButton(), "Enter must cancel, never delete");
            assertTrue(cancel.isCancelButton());
            assertFalse(delete.isDefaultButton());
            assertEquals("Delete / حذف کریں", delete.getText());
            assertEquals("Cancel / منسوخ کریں", cancel.getText());
            assertEquals(List.of(FxConfirmer.DELETE, FxConfirmer.CANCEL), alert.getButtonTypes());
            String text = alert.getContentText();
            assertTrue(text.contains("“Sahih”"), text);
            assertTrue(text.contains("2 hadith associations"), text);
            assertTrue(text.contains("(the Hadith themselves stay)"), text);
            assertTrue(alert.getDialogPane().getStylesheets().contains(FxUi.stylesheet()));
            return null;
        });
    }

    @Test
    void classificationDeleteUsesTheSameDialogWording() throws Exception
    {
        String text = ClassificationConfirmer.message("Patience", "Topic links / موضوع کے روابط",
                new DeletionImpactDTO(3));
        assertTrue(text.contains("“Patience”"), text);
        assertTrue(text.contains("Topic links / موضوع کے روابط (3)"), text);
        assertTrue(text.contains("Hadith records are kept."), text);
    }

    @Test
    void formHasDefaultAndCancelButtonsAndATickedConfirmation() throws Exception
    {
        fx(() ->
        {
            FormBar bar = new FormBar("collection", () -> { }, () -> { }, () -> { });
            assertTrue(bar.primaryButton().isDefaultButton(), "Enter in a field saves the form");
            assertTrue(bar.cancelButton().isCancelButton(), "Esc cancels editing");
            assertFalse(bar.deleteButton().isDefaultButton());
            bar.saved();
            Label status = (Label) bar.bar().getChildren().stream()
                    .filter(node -> node instanceof Label).findFirst().orElseThrow();
            assertTrue(status.getText().startsWith("✓"), status.getText());
            return null;
        });
    }

    @Test
    void mainWindowLoadsTheStylesheetAndHasAMinimumSize() throws Exception
    {
        fx(() ->
        {
            Stage stage = new Stage();
            try
            {
                new MainWindow(stage, new BLLFacade(new Data()));
                String css = FxUi.stylesheet();
                assertNotNull(css, "app.css must be on the classpath");
                assertTrue(stage.getScene().getStylesheets().contains(css));
                assertTrue(stage.getMinWidth() >= 900);
                assertTrue(stage.getMinHeight() >= 600);
            }
            finally
            {
                stage.close();
            }
            return null;
        });
    }

    @Test
    void errorAlertsAreThemedAndBilingual() throws Exception
    {
        fx(() ->
        {
            Alert alert = FxConfirmer.createDialog(Messages.CONFIRM_REMOVE_TITLE, Messages.removeQuestion("topic Patience"));
            assertTrue(alert.getTitle().contains("/"));
            assertTrue(alert.getContentText().contains("The Hadith itself will be preserved."));
            assertEquals(ButtonType.class, alert.getButtonTypes().get(0).getClass());
            return null;
        });
    }

    private static <T> T fx(Callable<T> work) throws Exception
    {
        FutureTask<T> task = new FutureTask<>(work);
        Platform.runLater(task);
        return task.get(10, TimeUnit.SECONDS);
    }

    /** Hand-written stand-in for the database: only the reads the main window makes. */
    private static class Data extends DALFacade
    {
        Data()
        {
            super(null, null, null, null, null, null, null);
        }

        @Override
        public List<CollectionDTO> getAllCollections()
        {
            return List.of(new CollectionDTO(1, "Collection", "", "", "", ""));
        }

        @Override
        public List<NarratorDTO> getAllNarrators()
        {
            return List.of();
        }

        @Override
        public List<GradeDefinitionDTO> getAllGradeDefinitions()
        {
            return List.of();
        }

        @Override
        public List<TopicDTO> getAllTopics()
        {
            return List.of();
        }
    }
}
