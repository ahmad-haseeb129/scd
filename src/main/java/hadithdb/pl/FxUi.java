package hadithdb.pl;

import java.net.URL;
import java.util.function.Function;

import javafx.animation.PauseTransition;
import javafx.beans.binding.Bindings;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.beans.value.ObservableBooleanValue;
import javafx.geometry.Bounds;
import javafx.geometry.Insets;
import javafx.geometry.NodeOrientation;
import javafx.geometry.Orientation;
import javafx.geometry.Pos;
import javafx.geometry.VPos;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Control;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.SplitPane;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import javafx.util.Duration;

/** Small shared building blocks so every screen looks and behaves the same way. */
final class FxUi {
    static final Insets PAGE_PADDING = new Insets(16, 20, 16, 20);

    /** Classpath location of the application stylesheet. */
    static final String STYLESHEET = "/hadithdb/app.css";

    private static final String FLASH_KEY = "hadithdb.flash";
    private static final Duration FLASH_TIME = Duration.seconds(5);

    private FxUi() {
    }

    // ---------- theme ----------

    /** URL of app.css, or null when the resource is missing (the app still works, unstyled). */
    static String stylesheet() {
        URL url = FxUi.class.getResource(STYLESHEET);
        return url == null ? null : url.toExternalForm();
    }

    /** Loads app.css on a window's scene and gives its root an Arabic-capable font family. */
    static void applyTheme(Scene scene) {
        String css = stylesheet();
        if (css != null && !scene.getStylesheets().contains(css)) {
            scene.getStylesheets().add(css);
        }
        if (scene.getRoot() != null) {
            useArabicCapableFamily(scene.getRoot());
        }
    }

    /** Same theme for alerts and dialogs, which open in their own scene. */
    static void themeDialog(Dialog<?> dialog) {
        String css = stylesheet();
        if (css != null && !dialog.getDialogPane().getStylesheets().contains(css)) {
            dialog.getDialogPane().getStylesheets().add(css);
        }
        useArabicCapableFamily(dialog.getDialogPane());
        dialog.setResizable(true);
    }

    private static void useArabicCapableFamily(Parent root) {
        // The family is detected at run time (UiFonts), so it cannot live in the static stylesheet.
        root.setStyle("-fx-font-family: \"" + UiFonts.family() + "\";");
    }

    // ---------- labels and feedback ----------

    /** A validation message line: dark red, bold and with a warning sign, so it is not colour-only. */
    static Label errorLabel() {
        Label label = new Label(" ");
        label.getStyleClass().add("error-text");
        label.setWrapText(true);
        Label icon = new Label(Messages.ERROR_ICON);
        icon.getStyleClass().add("error-text");
        label.graphicProperty().bind(Bindings.when(Bindings.createBooleanBinding(
                () -> label.getText() == null || label.getText().isBlank(), label.textProperty()))
                .then((Node) null).otherwise(icon));
        return label;
    }

    /** A confirmation line for "Saved" / "Deleted". The text itself carries a check mark. */
    static Label successLabel() {
        Label label = new Label();
        label.getStyleClass().add("success-text");
        label.setWrapText(true);
        return label;
    }

    /** Shows a short confirmation for five seconds, then clears it. */
    static void flash(Label label, String text) {
        Object stored = label.getProperties().get(FLASH_KEY);
        PauseTransition hide = stored instanceof PauseTransition ? (PauseTransition) stored
                : new PauseTransition(FLASH_TIME);
        label.getProperties().put(FLASH_KEY, hide);
        label.setText(text);
        hide.setOnFinished(e -> {
            if (text.equals(label.getText())) {
                label.setText("");
            }
        });
        hide.playFromStart();
    }

    static Label hint(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("hint");
        label.setWrapText(true);
        return label;
    }

    static Label sectionTitle(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("section-title");
        label.setWrapText(true);
        return label;
    }

    /** Visible only while nothing is selected, so a disabled button always has a reason next to it. */
    static Label selectionHint(ObservableBooleanValue nothingSelected) {
        Label label = hint(Messages.SELECT_ROW_FIRST);
        label.visibleProperty().bind(nothingSelected);
        label.managedProperty().bind(label.visibleProperty());
        return label;
    }

    static void tip(Control control, String text) {
        Tooltip tooltip = new Tooltip(text);
        tooltip.setWrapText(true);
        tooltip.setMaxWidth(420);
        tooltip.setShowDelay(Duration.millis(400));
        control.setTooltip(tooltip);
        if (control.getAccessibleHelp() == null) {
            control.setAccessibleHelp(text);
        }
    }

    // ---------- containers ----------

    static VBox card(Node... children) {
        VBox card = new VBox(12, children);
        card.getStyleClass().add("card");
        card.setFillWidth(true);
        return card;
    }

    static ScrollPane scroll(Node content) {
        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.getStyleClass().add("transparent-scroll");
        return scroll;
    }

    /**
     * The standard admin screen: title and search on top, the table in one card and the form in
     * a second, scrollable card below it. The divider between them can be dragged, and the form
     * scrolls instead of being cut off when the window is short.
     */
    static void adminPage(BorderPane page, Node header, TableView<?> table, String hintText, Node... form) {
        page.getStyleClass().add("page");
        page.setPadding(PAGE_PADDING);
        page.setTop(header);

        VBox tableCard = card(table, hint(hintText));
        VBox.setVgrow(table, Priority.ALWAYS);
        VBox formCard = card(form);
        formCard.getStyleClass().add("form-card");
        ScrollPane formScroll = scroll(formCard);
        formScroll.setMinHeight(120);

        SplitPane split = new SplitPane(tableCard, formScroll);
        split.setOrientation(Orientation.VERTICAL);
        split.getStyleClass().add("admin-split");
        split.setDividerPositions(0.42);
        BorderPane.setMargin(split, new Insets(12, 0, 0, 0));
        page.setCenter(split);
    }

    // ---------- buttons ----------

    static Button primary(Button button) {
        button.getStyleClass().add("btn-primary");
        return button;
    }

    static Button secondary(Button button) {
        button.getStyleClass().add("btn-secondary");
        return button;
    }

    static Button danger(Button button) {
        button.getStyleClass().add("btn-danger");
        return button;
    }

    /** "← Back / واپس", styled the same on every screen. */
    static Button backButton(Runnable action) {
        Button back = new Button(Messages.BACK);
        back.getStyleClass().add("back-button");
        tip(back, Messages.BACK_TIP);
        back.setOnAction(e -> action.run());
        return back;
    }

    // ---------- busy feedback ----------

    /**
     * Lays a translucent veil with a spinner and a bilingual caption over {@code target} while
     * {@code busy} is true. The veil is an extra, unmanaged child of {@code host} (the target's
     * parent), so the target keeps its place in the layout.
     */
    static StackPane busyOverlay(Pane host, Region target, ObservableBooleanValue busy, String text) {
        ProgressIndicator spinner = new ProgressIndicator();
        spinner.setMaxSize(44, 44);
        spinner.progressProperty().bind(Bindings.when(busy).then(-1.0).otherwise(0.0));
        Label caption = new Label(text);
        caption.setWrapText(true);
        VBox box = new VBox(10, spinner, caption);
        box.setAlignment(Pos.CENTER);
        StackPane veil = new StackPane(box);
        veil.getStyleClass().add("busy-overlay");
        veil.setManaged(false);
        veil.setAccessibleText(text);
        veil.visibleProperty().bind(busy);
        Runnable place = () -> {
            Bounds bounds = target.getBoundsInParent();
            veil.resizeRelocate(bounds.getMinX(), bounds.getMinY(), bounds.getWidth(), bounds.getHeight());
        };
        target.boundsInParentProperty().addListener((source, before, now) -> place.run());
        veil.visibleProperty().addListener((source, before, now) -> place.run());
        host.getChildren().add(veil);
        place.run();
        return veil;
    }

    /** Shows the wait cursor while a database call runs on the UI thread. */
    static void withWaitCursor(Node node, Runnable action) {
        Scene scene = node.getScene();
        Cursor previous = scene == null ? null : scene.getCursor();
        if (scene != null) {
            scene.setCursor(Cursor.WAIT);
        }
        try {
            action.run();
        } finally {
            if (scene != null) {
                scene.setCursor(previous);
            }
        }
    }

    // ---------- forms and tables ----------

    static GridPane form() {
        GridPane form = new GridPane();
        form.setHgap(12);
        form.setVgap(8);
        ColumnConstraints labels = new ColumnConstraints();
        labels.setMinWidth(Region.USE_PREF_SIZE);
        ColumnConstraints fields = new ColumnConstraints();
        fields.setHgrow(Priority.ALWAYS);
        fields.setFillWidth(true);
        form.getColumnConstraints().addAll(labels, fields);
        return form;
    }

    static void addRow(GridPane form, int row, String label, Node field) {
        Label text = new Label(label);
        text.getStyleClass().add("field-label");
        text.setLabelFor(field);
        GridPane.setValignment(text, VPos.TOP);
        form.add(text, 0, row);
        form.add(field, 1, row);
        GridPane.setHgrow(field, Priority.ALWAYS);
        if (field instanceof Control && ((Control) field).getAccessibleText() == null) {
            ((Control) field).setAccessibleText(label);
        }
    }

    static TextArea area(int rows) {
        TextArea area = new TextArea();
        area.setPrefRowCount(rows);
        area.setWrapText(true);
        UiFonts.makeTabMoveFocus(area);
        return area;
    }

    static void rightToLeft(Node node) {
        node.setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);
    }

    static void leftToRight(Node node) {
        node.setNodeOrientation(NodeOrientation.LEFT_TO_RIGHT);
    }

    static Label pageTitle(String text) {
        Label title = new Label(text);
        title.getStyleClass().add("page-title");
        title.setWrapText(true);
        return title;
    }

    static HBox pageHeader(String title, Node right) {
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox header = new HBox(12, pageTitle(title), spacer, right);
        header.getStyleClass().add("page-header");
        header.setAlignment(Pos.CENTER_LEFT);
        return header;
    }

    static HBox buttonRow(Node... buttons) {
        HBox row = new HBox(8, buttons);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    static <T> TableView<T> table() {
        TableView<T> table = new TableView<>();
        table.getSelectionModel().setSelectionMode(SelectionMode.SINGLE);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setPlaceholder(new Label(""));
        table.setMinHeight(140);
        return table;
    }

    static <T> TableColumn<T, String> column(String title, Function<T, String> value) {
        TableColumn<T, String> column = new TableColumn<>(title);
        column.setCellValueFactory(cell -> new ReadOnlyStringWrapper(value.apply(cell.getValue())));
        column.setSortable(false);
        return column;
    }

    static <T> void makeRightToLeft(TableColumn<T, String> column, Font font) {
        column.setCellFactory(col -> new TableCell<T, String>() {
            {
                setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);
                setAlignment(Pos.CENTER_RIGHT);
                setFont(font);
            }

            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty ? null : item);
            }
        });
    }
}
