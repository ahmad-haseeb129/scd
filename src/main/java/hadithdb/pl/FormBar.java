package hadithdb.pl;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.text.Font;

/**
 * Heading and button row of an admin form: Add / Save (the default button, so Enter saves),
 * Cancel (Esc), Delete, and a confirmation that stays on screen for five seconds.
 */
final class FormBar
{
    private static final String DELETE_TIP = "Delete the record you are editing / زیرِ ترمیم ریکارڈ حذف کریں";

    private final Label heading = new Label();
    private final Label status = FxUi.successLabel();
    private final Button primary = new Button();
    private final Button delete = new Button();
    private final Button cancel = new Button();
    private final HBox extras = new HBox(8);
    private final HBox bar;
    private final Runnable onCancel;

    private String newHeading;
    private String addText;
    private String saveText;
    private String editPrefix;
    private String editingName;
    private boolean editing;

    FormBar(String noun, Runnable onPrimary, Runnable onDelete, Runnable onCancel)
    {
        this.onCancel = onCancel;
        heading.getStyleClass().add("section-title");
        heading.setWrapText(true);
        FxUi.primary(primary);
        FxUi.danger(delete);
        FxUi.secondary(cancel);
        primary.setDefaultButton(true);
        cancel.setCancelButton(true);
        FxUi.tip(primary, Messages.SAVE_TIP);
        FxUi.tip(cancel, Messages.ESCAPE_TIP);
        FxUi.tip(delete, DELETE_TIP);
        primary.setOnAction(e -> FxUi.withWaitCursor(primary, onPrimary));
        delete.setOnAction(e -> FxUi.withWaitCursor(delete, onDelete));
        cancel.setOnAction(e -> onCancel.run());
        extras.setAlignment(Pos.CENTER_LEFT);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        bar = new HBox(8, primary, cancel, status, extras, spacer, delete);
        bar.setAlignment(Pos.CENTER_LEFT);

        texts("New " + noun, "Add " + noun, Messages.SAVE_CHANGES, Messages.DELETE, Messages.CANCEL,
                Messages.EDITING);
    }

    FormBar texts(String newHeading, String addText, String saveText, String deleteText,
            String cancelText, String editPrefix)
    {
        this.newHeading = newHeading;
        this.addText = addText;
        this.saveText = saveText;
        this.editPrefix = editPrefix;
        delete.setText(deleteText);
        cancel.setText(cancelText);
        addMode();
        return this;
    }

    FormBar font(Font font)
    {
        for (Node node : new Node[] {primary, delete, cancel, status})
        {
            ((javafx.scene.control.Labeled) node).setFont(font);
        }
        return this;
    }

    Label heading()
    {
        return heading;
    }

    HBox bar()
    {
        return bar;
    }

    Button primaryButton()
    {
        return primary;
    }

    Button cancelButton()
    {
        return cancel;
    }

    Button deleteButton()
    {
        return delete;
    }

    /** Name of the record being edited, for the delete question; null in add mode. */
    String editingName()
    {
        return editing ? editingName : null;
    }

    void extras(Node... nodes)
    {
        extras.getChildren().setAll(nodes);
        show(extras, editing);
    }

    void addMode()
    {
        editing = false;
        editingName = null;
        heading.setText(newHeading);
        primary.setText(addText);
        show(delete, false);
        show(cancel, false);
        show(extras, false);
    }

    void editMode(String name)
    {
        editing = true;
        editingName = name;
        heading.setText(editPrefix + name);
        primary.setText(saveText);
        show(delete, true);
        show(cancel, true);
        show(extras, true);
    }

    void saved()
    {
        FxUi.flash(status, Messages.SAVED);
    }

    void deleted()
    {
        FxUi.flash(status, Messages.DELETED);
    }

    void cancelOnEscape(Node root)
    {
        root.addEventHandler(KeyEvent.KEY_PRESSED, e ->
        {
            if (e.getCode() == KeyCode.ESCAPE && editing)
            {
                e.consume();
                onCancel.run();
            }
        });
    }

    private static void show(Node node, boolean visible)
    {
        node.setVisible(visible);
        node.setManaged(visible);
    }
}
