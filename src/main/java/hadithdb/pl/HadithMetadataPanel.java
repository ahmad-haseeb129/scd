package hadithdb.pl;

import java.util.List;
import java.util.function.Function;

import hadithdb.bll.BLLFacade;
import hadithdb.bll.ValidationException;
import hadithdb.dto.GradeDefinitionDTO;
import hadithdb.dto.HadithGradeDTO;
import hadithdb.dto.HadithNarratorDTO;
import hadithdb.dto.HadithTopicDTO;
import hadithdb.dto.NarratorDTO;
import hadithdb.dto.TopicDTO;
import hadithdb.exception.DataAccessException;
import hadithdb.exception.DomainException;
import hadithdb.exception.RecordNotFoundException;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

/** metadata management for the Hadith selected in HadithPanel */
public class HadithMetadataPanel extends VBox {
    private final BLLFacade business;
    private int hadithId;

    private final Label selectedHadith = FxUi.sectionTitle(NO_HADITH);
    private final TabPane tabs = new TabPane();

    private final ComboBox<NarratorDTO> narratorChoice = new ComboBox<>();
    private final TextField orderField = new TextField();
    private final TableView<HadithNarratorDTO> narratorTable = FxUi.table();
    private final Label narratorError = FxUi.errorLabel();
    private int narratorAssociationId;

    private final ComboBox<TopicDTO> topicChoice = new ComboBox<>();
    private final TableView<HadithTopicDTO> topicTable = FxUi.table();
    private final Label topicError = FxUi.errorLabel();
    private int topicAssociationId;

    private final ComboBox<GradeDefinitionDTO> gradeChoice = new ComboBox<>();
    private final TextField authorityField = new TextField();
    private final TextArea citationArea = FxUi.area(2);
    private final TableView<HadithGradeDTO> gradeTable = FxUi.table();
    private final Label gradeError = FxUi.errorLabel();
    private int gradeAssociationId;

    private final Label narratorState = FxUi.hint(" ");
    private final Label topicState = FxUi.hint(" ");
    private final Label gradeState = FxUi.hint(" ");
    private final Label narratorDone = FxUi.successLabel();
    private final Label topicDone = FxUi.successLabel();
    private final Label gradeDone = FxUi.successLabel();

    private static final String NO_HADITH = "Select a Hadith above to manage its metadata."
            + " / متعلقہ معلومات کے لیے پہلے حدیث منتخب کریں۔";
    private static final String SAVE_LINK = "Save link / ربط محفوظ کریں";
    private static final String REMOVE_SELECTED = "Remove selected / منتخب ہٹائیں";
    private static final String NEW_LINK = "New link / نیا ربط";
    private static final String SELECT_LINK = "Select a link in the table first. / پہلے جدول میں ربط منتخب کریں۔";

    private final DataChangeModel dataChanges;

    public HadithMetadataPanel(BLLFacade business) {
        this(business, new DataChangeModel());
    }

    public HadithMetadataPanel(BLLFacade business, DataChangeModel dataChanges) {
        this.dataChanges = java.util.Objects.requireNonNull(dataChanges);
        this.business = business;
        setSpacing(10);
        setPadding(new Insets(4, 0, 0, 0));

        narratorChoice.setConverter(converter(NarratorDTO::getDisplayName));
        topicChoice.setConverter(converter(TopicDTO::getName));
        gradeChoice.setConverter(converter(GradeDefinitionDTO::getLabel));
        narratorChoice.setMaxWidth(Double.MAX_VALUE);
        topicChoice.setMaxWidth(Double.MAX_VALUE);
        gradeChoice.setMaxWidth(Double.MAX_VALUE);
        orderField.setPromptText("Leave blank if unknown / معلوم نہ ہو تو خالی چھوڑیں");
        authorityField.setPromptText("Scholar, grading authority or documentary source (required) / محدث یا ماخذ (لازمی)");
        citationArea.setPromptText("Optional citation or explanatory note / اختیاری حوالہ یا نوٹ");

        narratorTable.getColumns().add(FxUi.column("Narrator / راوی", row -> narratorName(row.getNarratorId())));
        narratorTable.getColumns().add(FxUi.column("Transmission order / ترتیبِ سند", row ->
                row.getTransmissionOrder() == null ? "Unknown / نامعلوم" : row.getTransmissionOrder().toString()));
        narratorTable.getSelectionModel().selectedItemProperty().addListener((o, old, row) -> {
            if (row != null) {
                narratorAssociationId = row.getId();
                chooseById(narratorChoice, row.getNarratorId(), NarratorDTO::getId);
                orderField.setText(row.getTransmissionOrder() == null ? "" : row.getTransmissionOrder().toString());
                narratorState.setText("Editing the selected link / منتخب ربط میں ترمیم");
            }
        });

        topicTable.getColumns().add(FxUi.column("Topic / موضوع", row -> topicName(row.getTopicId())));
        topicTable.getSelectionModel().selectedItemProperty().addListener((o, old, row) -> {
            if (row != null) {
                topicAssociationId = row.getId();
                chooseById(topicChoice, row.getTopicId(), TopicDTO::getId);
                topicState.setText("Editing the selected link / منتخب ربط میں ترمیم");
            }
        });

        gradeTable.getColumns().add(FxUi.column("Grade / درجہ", row -> gradeName(row.getGradeId())));
        gradeTable.getColumns().add(FxUi.column("Authority / source / حکم کا ماخذ", HadithGradeDTO::getGradingAuthority));
        gradeTable.getColumns().add(FxUi.column("Citation / notes / حوالہ", row ->
                row.getCitation() == null ? "" : row.getCitation()));
        gradeTable.getSelectionModel().selectedItemProperty().addListener((o, old, row) -> {
            if (row != null) {
                gradeAssociationId = row.getId();
                chooseById(gradeChoice, row.getGradeId(), GradeDefinitionDTO::getId);
                authorityField.setText(row.getGradingAuthority());
                citationArea.setText(row.getCitation());
                gradeState.setText("Editing the selected link / منتخب ربط میں ترمیم");
            }
        });

        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        Tab narrators = new Tab("Narrators / راوی");
        Tab topics = new Tab("Topics / موضوعات");
        Tab grades = new Tab("Authenticity grades / صحت کے درجات");
        narrators.setContent(narratorSection(narrators));
        topics.setContent(topicSection(topics));
        grades.setContent(gradeSection(grades));
        tabs.getTabs().addAll(narrators, topics, grades);
        for (TableView<?> table : List.of(narratorTable, topicTable, gradeTable)) {
            // Enter in a table must not reach the tab's default "Save link" button.
            table.addEventHandler(KeyEvent.KEY_PRESSED, e -> {
                if (e.getCode() == KeyCode.ENTER) {
                    e.consume();
                }
            });
        }
        tabs.setDisable(true);
        VBox.setVgrow(tabs, Priority.ALWAYS);
        getChildren().addAll(selectedHadith, tabs);
    }

    /** Called when the Hadith table selection changes; zero means no selection. */
    public void selectHadith(int id, String hadithNumber) {
        hadithId = id;
        tabs.setDisable(id <= 0);
        selectedHadith.setText(id > 0
                ? "Metadata for Hadith " + hadithNumber + " / حدیث " + hadithNumber + " کی متعلقہ معلومات"
                : NO_HADITH);
        clearNarrator();
        clearTopic();
        clearGrade();
        narratorTable.getItems().clear();
        topicTable.getItems().clear();
        gradeTable.getItems().clear();
        if (id > 0) {
            reloadAll();
        }
    }

    private VBox narratorSection(Tab tab) {
        GridPane form = FxUi.form();
        FxUi.addRow(form, 0, "Existing narrator / راوی *", narratorChoice);
        FxUi.addRow(form, 1, "Transmission order / ترتیبِ سند", orderField);
        return section(tab, form, this::saveNarrator, this::deleteNarrator, this::clearNarrator,
                narratorState, narratorDone, narratorError, narratorTable);
    }

    private VBox topicSection(Tab tab) {
        GridPane form = FxUi.form();
        FxUi.addRow(form, 0, "Existing topic / موضوع *", topicChoice);
        return section(tab, form, this::saveTopic, this::deleteTopic, this::clearTopic,
                topicState, topicDone, topicError, topicTable);
    }

    private VBox gradeSection(Tab tab) {
        GridPane form = FxUi.form();
        FxUi.addRow(form, 0, "Existing grade / درجہ *", gradeChoice);
        FxUi.addRow(form, 1, "Authority / source / حکم کا ماخذ *", authorityField);
        FxUi.addRow(form, 2, "Citation / notes / حوالہ", citationArea);
        return section(tab, form, this::saveGrade, this::deleteGrade, this::clearGrade,
                gradeState, gradeDone, gradeError, gradeTable);
    }

    /** One tab: the form card (Save is the default button while its tab is shown) and the links table. */
    private static VBox section(Tab tab, GridPane form, Runnable onSave, Runnable onRemove, Runnable onClear,
            Label state, Label done, Label error, TableView<?> table) {
        Button save = FxUi.primary(new Button(SAVE_LINK));
        Button remove = FxUi.danger(new Button(REMOVE_SELECTED));
        Button clear = FxUi.secondary(new Button(NEW_LINK));
        save.defaultButtonProperty().bind(tab.selectedProperty());
        save.setOnAction(e -> FxUi.withWaitCursor(save, onSave));
        remove.setOnAction(e -> FxUi.withWaitCursor(remove, onRemove));
        clear.setOnAction(e -> onClear.run());
        FxUi.tip(save, Messages.SAVE_TIP);
        FxUi.tip(remove, "Remove the link selected in the table / جدول میں منتخب ربط ہٹائیں");
        FxUi.tip(clear, "Clear the form to add a new link / نیا ربط شامل کرنے کے لیے فارم خالی کریں");
        HBox buttons = new HBox(8, save, clear, done);
        buttons.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        javafx.scene.layout.Region spacer = new javafx.scene.layout.Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        buttons.getChildren().addAll(spacer, remove);
        VBox formCard = FxUi.card(form, state, error, buttons);
        VBox tableCard = FxUi.card(table, FxUi.hint(Messages.ADMIN_EDIT_HINT));
        VBox.setVgrow(table, Priority.ALWAYS);
        VBox section = new VBox(12, formCard, tableCard);
        section.setPadding(new Insets(12, 0, 0, 0));
        VBox.setVgrow(tableCard, Priority.ALWAYS);
        return section;
    }

    private void reloadAll() {
        try {
            narratorChoice.setItems(FXCollections.observableArrayList(business.narrators().listNarrators()));
            topicChoice.setItems(FXCollections.observableArrayList(business.topics().listTopics()));
            gradeChoice.setItems(FXCollections.observableArrayList(business.grades().listGradeDefinitions()));
            reloadNarrators();
            reloadTopics();
            reloadGrades();
        } catch (ValidationException | RecordNotFoundException | DataAccessException e) {
            showError(e, narratorError);
        }
    }

    private void reloadNarrators() {
        List<HadithNarratorDTO> rows = business.hadithNarrators().listHadithNarrators(hadithId);
        narratorTable.getItems().setAll(rows);
    }

    private void reloadTopics() {
        List<HadithTopicDTO> rows = business.hadithTopics().listHadithTopics(hadithId);
        topicTable.getItems().setAll(rows);
    }

    private void reloadGrades() {
        List<HadithGradeDTO> rows = business.hadithGrades().listHadithGrades(hadithId);
        gradeTable.getItems().setAll(rows);
    }

    private void saveNarrator() {
        try {
            NarratorDTO narrator = narratorChoice.getValue();
            if (narrator == null) {
                narratorError.setText("Select an existing narrator. / موجودہ راوی منتخب کریں۔");
                return;
            }
            Integer order = null;
            String entered = orderField.getText().trim();
            if (!entered.isEmpty()) {
                try {
                    order = Integer.valueOf(entered);
                } catch (NumberFormatException ex) {
                    narratorError.setText("Transmission order must be a whole number. / ترتیبِ سند پورا عدد ہونی چاہیے۔");
                    orderField.requestFocus();
                    return;
                }
            }
            business.hadithNarrators().saveHadithNarrator(
                    new HadithNarratorDTO(narratorAssociationId, hadithId, narrator.getId(), order));
            dataChanges.publish(DataChangeType.METADATA);
            reloadNarrators();
            clearNarrator();
            FxUi.flash(narratorDone, Messages.SAVED);
        } catch (ValidationException | RecordNotFoundException | DataAccessException e) {
            showError(e, narratorError);
        }
    }

    private void saveTopic() {
        try {
            TopicDTO topic = topicChoice.getValue();
            if (topic == null) {
                topicError.setText("Select an existing topic. / موجودہ موضوع منتخب کریں۔");
                return;
            }
            business.hadithTopics().saveHadithTopic(
                    new HadithTopicDTO(topicAssociationId, hadithId, topic.getId()));
            dataChanges.publish(DataChangeType.METADATA);
            reloadTopics();
            clearTopic();
            FxUi.flash(topicDone, Messages.SAVED);
        } catch (ValidationException | RecordNotFoundException | DataAccessException e) {
            showError(e, topicError);
        }
    }

    private void saveGrade() {
        try {
            GradeDefinitionDTO grade = gradeChoice.getValue();
            if (grade == null) {
                gradeError.setText("Select an existing grade. / موجودہ درجہ منتخب کریں۔");
                return;
            }
            business.hadithGrades().saveHadithGrade(
                    new HadithGradeDTO(gradeAssociationId, hadithId, grade.getId(),
                            authorityField.getText(), citationArea.getText()));
            dataChanges.publish(DataChangeType.METADATA);
            reloadGrades();
            clearGrade();
            FxUi.flash(gradeDone, Messages.SAVED);
        } catch (ValidationException | RecordNotFoundException | DataAccessException e) {
            showError(e, gradeError);
        }
    }

    private void deleteNarrator() {
        HadithNarratorDTO selected = narratorTable.getSelectionModel().getSelectedItem();
        if (selected == null || narratorAssociationId == 0) {
            narratorError.setText(SELECT_LINK);
            return;
        }
        try {
            if (business.hadithNarrators().deleteHadithNarrator(
                    selected.getId(), namedRemoval("narrator " + narratorName(selected.getNarratorId())))) {
                dataChanges.publish(DataChangeType.METADATA);
                reloadNarrators();
                clearNarrator();
                FxUi.flash(narratorDone, Messages.REMOVED);
            }
        } catch (ValidationException | RecordNotFoundException | DataAccessException e) {
            showError(e, narratorError);
        }
    }

    private void deleteTopic() {
        HadithTopicDTO selected = topicTable.getSelectionModel().getSelectedItem();
        if (selected == null || topicAssociationId == 0) {
            topicError.setText(SELECT_LINK);
            return;
        }
        try {
            if (business.hadithTopics().deleteHadithTopic(
                    selected.getId(), namedRemoval("topic " + topicName(selected.getTopicId())))) {
                dataChanges.publish(DataChangeType.METADATA);
                reloadTopics();
                clearTopic();
                FxUi.flash(topicDone, Messages.REMOVED);
            }
        } catch (ValidationException | RecordNotFoundException | DataAccessException e) {
            showError(e, topicError);
        }
    }

    private void deleteGrade() {
        HadithGradeDTO selected = gradeTable.getSelectionModel().getSelectedItem();
        if (selected == null || gradeAssociationId == 0) {
            gradeError.setText(SELECT_LINK);
            return;
        }
        try {
            if (business.hadithGrades().deleteHadithGrade(
                    selected.getId(), namedRemoval("grade " + gradeName(selected.getGradeId())
                            + " attributed to " + selected.getGradingAuthority()))) {
                dataChanges.publish(DataChangeType.METADATA);
                reloadGrades();
                clearGrade();
                FxUi.flash(gradeDone, Messages.REMOVED);
            }
        } catch (ValidationException | RecordNotFoundException | DataAccessException e) {
            showError(e, gradeError);
        }
    }

    private void clearNarrator() {
        narratorAssociationId = 0;
        narratorTable.getSelectionModel().clearSelection();
        narratorChoice.getSelectionModel().clearSelection();
        orderField.clear();
        narratorError.setText(" ");
        narratorState.setText(" ");
    }

    private void clearTopic() {
        topicAssociationId = 0;
        topicTable.getSelectionModel().clearSelection();
        topicChoice.getSelectionModel().clearSelection();
        topicError.setText(" ");
        topicState.setText(" ");
    }

    private void clearGrade() {
        gradeAssociationId = 0;
        gradeTable.getSelectionModel().clearSelection();
        gradeChoice.getSelectionModel().clearSelection();
        authorityField.clear();
        citationArea.clear();
        gradeError.setText(" ");
        gradeState.setText(" ");
    }

    private String narratorName(int id) {
        for (NarratorDTO narrator : narratorChoice.getItems()) {
            if (narrator.getId() == id) {
                return narrator.getDisplayName();
            }
        }
        return "Narrator #" + id;
    }

    private String topicName(int id) {
        for (TopicDTO topic : topicChoice.getItems()) {
            if (topic.getId() == id) {
                return topic.getName();
            }
        }
        return "Topic #" + id;
    }

    private String gradeName(int id) {
        for (GradeDefinitionDTO grade : gradeChoice.getItems()) {
            if (grade.getId() == id) {
                return grade.getLabel();
            }
        }
        return "Grade #" + id;
    }

    private static <T> void chooseById(ComboBox<T> combo, int id, Function<T, Integer> getId) {
        for (T entry : combo.getItems()) {
            if (getId.apply(entry) == id) {
                combo.setValue(entry);
                return;
            }
        }
        combo.getSelectionModel().clearSelection();
    }

    private static <T> StringConverter<T> converter(Function<T, String> label) {
        return new StringConverter<T>() {
            @Override
            public String toString(T item) {
                return item == null ? "" : label.apply(item);
            }

            @Override
            public T fromString(String value) {
                return null;
            }
        };
    }

    private hadithdb.bll.IConfirmer namedRemoval(String association) {
        return FxConfirmer.removal(this, association);
    }

    private void showError(DomainException e, Label label) {
        if (e instanceof ValidationException) {
            label.setText(e.getMessage());
            focusField(((ValidationException) e).getField());
        } else if (e instanceof RecordNotFoundException) {
            ErrorHandler.showNotFound(this, (RecordNotFoundException) e);
        } else if (e instanceof DataAccessException) {
            ErrorHandler.showDatabase(this, (DataAccessException) e);
        }
    }

    private void focusField(String field) {
        if (field == null) {
            return;
        }
        switch (field) {
            case "Narrator":
                narratorChoice.requestFocus();
                break;
            case "TransmissionOrder":
                orderField.requestFocus();
                break;
            case "Topic":
                topicChoice.requestFocus();
                break;
            case "Grade":
                gradeChoice.requestFocus();
                break;
            case "Grading authority":
                authorityField.requestFocus();
                break;
            case "Citation":
                citationArea.requestFocus();
                break;
            default:
                break;
        }
    }
}
