package hadithdb.pl;

import hadithdb.bll.IConfirmer;
import hadithdb.dto.DeletionImpactDTO;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;

/**
 * The one delete confirmation of the application. It names the record, lists what else will be
 * deleted, is bilingual and has Cancel as the default button, so pressing Enter never deletes.
 */
public class FxConfirmer implements IConfirmer {

    static final ButtonType DELETE = new ButtonType(Messages.DELETE, ButtonBar.ButtonData.OK_DONE);
    static final ButtonType CANCEL = new ButtonType(Messages.CANCEL, ButtonBar.ButtonData.CANCEL_CLOSE);

    private final Node parent;
    private final String itemName;

    public FxConfirmer(Node parent) {
        this(parent, null);
    }

    /** @param itemName shown in the question, for example the collection name; may be null */
    public FxConfirmer(Node parent, String itemName) {
        this.parent = parent;
        this.itemName = itemName;
    }

    @Override
    public boolean confirm(DeletionImpactDTO impact) {
        return ask(parent, Messages.CONFIRM_DELETE_TITLE, message(itemName, impact));
    }

    /** Text of the question: the record, what else goes with it, and that it cannot be undone. */
    static String message(String itemName, DeletionImpactDTO impact) {
        StringBuilder text = new StringBuilder(Messages.deleteQuestion(itemName));
        if (impact != null && !impact.isEmpty()) {
            text.append("\n\n").append(Messages.ALSO_DELETES).append(impact.describe());
            if (impact.getHadithAssociations() > 0) {
                text.append(Messages.HADITH_STAY).append("\n").append(Messages.HADITH_STAY_URDU);
            }
        }
        text.append("\n\n").append(Messages.CANNOT_UNDO);
        return text.toString();
    }

    /** Asks for removing one link from a Hadith (narrator, topic or grade attribution). */
    static IConfirmer removal(Node parent, String association) {
        return impact -> ask(parent, Messages.CONFIRM_REMOVE_TITLE, Messages.removeQuestion(association));
    }

    /** Shows the dialog and answers true only when Delete was chosen. */
    static boolean ask(Node parent, String title, String message) {
        Alert alert = createDialog(title, message);
        ErrorHandler.setOwner(alert, parent);
        return alert.showAndWait().orElse(CANCEL) == DELETE;
    }

    /** Builds (but does not show) the dialog. Cancel is the default button; Delete is not. */
    static Alert createDialog(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.WARNING, message, DELETE, CANCEL);
        alert.setTitle(title);
        alert.setHeaderText(null);
        FxUi.themeDialog(alert);
        Button delete = (Button) alert.getDialogPane().lookupButton(DELETE);
        Button cancel = (Button) alert.getDialogPane().lookupButton(CANCEL);
        delete.setDefaultButton(false);
        delete.getStyleClass().add("btn-danger");
        cancel.setDefaultButton(true);
        cancel.setCancelButton(true);
        alert.setOnShown(e -> cancel.requestFocus());
        return alert;
    }
}
