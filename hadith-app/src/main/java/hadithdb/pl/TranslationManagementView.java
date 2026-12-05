package hadithdb.pl;

import hadithdb.bll.TranslationBO;
import hadithdb.bll.TranslationDirection;
import hadithdb.bll.ValidationException;
import hadithdb.dto.TranslationDTO;
import hadithdb.exception.DataAccessException;
import hadithdb.exception.RecordNotFoundException;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;

/** translation operations for one existing Hadith */
public class TranslationManagementView extends BorderPane {
    private static final Font RTL_FONT = UiFonts.arabicCapable(UiFonts.URDU);
    private static final Font TEXT_FONT = UiFonts.arabicCapable(UiFonts.BODY);
    private final TranslationBO translationBO;
    private final Runnable onBack;
    private final Label context = new Label();
    private final TableView<TranslationDTO> table = FxUi.table();
    private final TextField languageField = new TextField();
    private final TextArea textArea = FxUi.area(4);
    private final TextField translatorField = new TextField();
    private final Label errorLabel = FxUi.errorLabel();
    private final FormBar formBar;
    private int hadithId;
    private int translationId;

    private final DataChangeModel dataChanges;

    public TranslationManagementView(TranslationBO translationBO, Runnable onBack) {
        this(translationBO, onBack, new DataChangeModel());
    }

    public TranslationManagementView(TranslationBO translationBO, Runnable onBack, DataChangeModel dataChanges) {
        this.dataChanges = java.util.Objects.requireNonNull(dataChanges);
        this.translationBO = translationBO;
        this.onBack = onBack;
        getStyleClass().add("page");

        Button back = FxUi.backButton(onBack);
        FxUi.tip(back, "Back to the Hadith editor / حدیث کی ترمیم پر واپس");
        context.getStyleClass().add("page-title");
        context.setWrapText(true);

        table.getColumns().add(FxUi.column(Messages.LANGUAGE, TranslationDTO::getLanguage));
        table.getColumns().add(FxUi.column("Translated text (preview) / ترجمہ (جھلک)",
                t -> preview(t.getTranslatedText())));
        table.getColumns().add(FxUi.column(Messages.TRANSLATOR, TranslationDTO::getTranslator));
        Label placeholder = new Label(Messages.TRANSLATION_EMPTY);
        placeholder.setWrapText(true);
        table.setPlaceholder(placeholder);
        table.addEventHandler(KeyEvent.KEY_PRESSED, e -> {
            if (e.getCode() == KeyCode.ENTER) {
                e.consume();
            }
        });
        table.setPrefHeight(220);
        table.getSelectionModel().selectedItemProperty().addListener((obs, old, selected) -> {
            if (selected != null) {
                editTranslation(selected.getId());
            }
        });

        languageField.setFont(TEXT_FONT);
        translatorField.setFont(TEXT_FONT);
        textArea.setFont(TEXT_FONT);
        textArea.getStyleClass().add("translation-editor");
        languageField.focusedProperty().addListener((obs, old, focused) -> {
            if (!focused) {
                updateDirection();
            }
        });

        formBar = new FormBar("translation", this::saveTranslation,
                this::deleteTranslation, this::clearForm)
                .texts(Messages.newHeading("translation", "ترجمہ"), Messages.addNew("translation", "ترجمہ"),
                        Messages.SAVE_CHANGES, Messages.DELETE, Messages.CANCEL, Messages.EDITING);
        formBar.cancelOnEscape(this);
        languageField.setPromptText("e.g. English, Urdu / مثلاً English، Urdu");
        textArea.setPromptText("Enter the translated Hadith text / حدیث کا ترجمہ لکھیں");
        translatorField.setPromptText("Optional translator name or documentary source / اختیاری");

        VBox form = new VBox(16,
                labeledField(Messages.LANGUAGE + " *", languageField),
                labeledField(Messages.TRANSLATED_TEXT + " *", textArea),
                labeledField(Messages.TRANSLATOR + " (optional)", translatorField));
        form.setFillWidth(true);

        HBox heading = new HBox(14, back, context);
        heading.setAlignment(Pos.CENTER_LEFT);
        VBox tableCard = FxUi.card(table, FxUi.hint(Messages.ADMIN_EDIT_HINT));
        VBox formCard = FxUi.card(formBar.heading(), FxUi.hint(Messages.REQUIRED_NOTE), form, errorLabel,
                formBar.bar());
        VBox content = new VBox(16, heading, tableCard, formCard);
        VBox.setVgrow(tableCard, Priority.SOMETIMES);
        ScrollPane scroll = FxUi.scroll(content);
        setCenter(scroll);
        clearForm();
    }

    /** Called only when an existing Hadith is selected in HadithPanel. */
    public void showHadith(int id, String number) {
        if (id <= 0) {
            throw new IllegalArgumentException("Select a saved Hadith first.");
        }
        hadithId = id;
        context.setText("Translations — Hadith " + number + " / تراجم — حدیث " + number);
        reload();
    }

    private void editTranslation(int id) {
        TranslationDTO dto = translationBO.getTranslation(id);
        if (dto == null || dto.getHadithId() != hadithId) {
            reload();
            return;
        }
        translationId = id;
        languageField.setText(dto.getLanguage());
        textArea.setText(dto.getTranslatedText());
        translatorField.setText(dto.getTranslator());
        updateDirection();
        errorLabel.setText(" ");
        formBar.editMode(dto.getLanguage());
    }

    private void saveTranslation() {
        errorLabel.setText(" ");
        try {
            int savedId = translationBO.saveTranslation(new TranslationDTO(
                    translationId, hadithId, languageField.getText(),
                    textArea.getText(), translatorField.getText()));
            dataChanges.publish(DataChangeType.TRANSLATION);
            reload();
            for (TranslationDTO item : table.getItems()) {
                if (item.getId() == savedId) {
                    table.scrollTo(item);
                    break;
                }
            }
            formBar.saved();
        } catch (ValidationException e) {
            errorLabel.setText(e.getMessage());
            if ("Language".equals(e.getField())) {
                languageField.requestFocus();
            } else if ("TranslatedText".equals(e.getField())) {
                textArea.requestFocus();
            } else if ("Translator".equals(e.getField())) {
                translatorField.requestFocus();
            }
        } catch (RecordNotFoundException e) {
            ErrorHandler.showNotFound(this, e);
            reload();
        } catch (DataAccessException e) {
            ErrorHandler.showDatabase(this, e);
        }
    }

    private void deleteTranslation() {
        if (translationId == 0) {
            return;
        }
        try {
            if (translationBO.deleteTranslation(translationId, new FxConfirmer(this, formBar.editingName()))) {
                dataChanges.publish(DataChangeType.TRANSLATION);
                reload();
                formBar.deleted();
            }
        } catch (ValidationException e) {
            errorLabel.setText(e.getMessage());
        } catch (RecordNotFoundException e) {
            ErrorHandler.showNotFound(this, e);
            reload();
        } catch (DataAccessException e) {
            ErrorHandler.showDatabase(this, e);
        }
    }

    private void reload() {
        table.getItems().setAll(translationBO.listTranslations(hadithId));
        clearForm();
    }

    private void clearForm() {
        translationId = 0;
        table.getSelectionModel().clearSelection();
        languageField.clear();
        textArea.clear();
        translatorField.clear();
        errorLabel.setText(" ");
        formBar.addMode();
        updateDirection();
    }

    private void updateDirection() {
        boolean rtl = Boolean.TRUE.equals(TranslationDirection.forLanguage(languageField.getText()));
        if (rtl) {
            FxUi.rightToLeft(textArea);
        } else {
            FxUi.leftToRight(textArea);
        }
        textArea.setFont(rtl ? RTL_FONT : TEXT_FONT);
    }


    private static VBox labeledField(String title, Node field) {
        Label label = new Label(title);
        label.getStyleClass().add("field-label");
        label.setLabelFor(field);
        if (field instanceof javafx.scene.control.Control) {
            ((javafx.scene.control.Control) field).setMaxWidth(Double.MAX_VALUE);
        }
        VBox row = new VBox(6, label, field);
        row.setFillWidth(true);
        return row;
    }

    private static String preview(String value) {
        if (value == null) {
            return "";
        }
        String line = value.replace('\n', ' ').replace('\r', ' ');
        return line.length() > 60 ? line.substring(0, 60) + "..." : line;
    }
}
