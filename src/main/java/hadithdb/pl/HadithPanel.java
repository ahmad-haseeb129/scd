package hadithdb.pl;


import hadithdb.bll.BLLFacade;
import hadithdb.bll.HadithBO;
import hadithdb.bll.TranslationBO;
import hadithdb.bll.TranslationDirection;
import hadithdb.bll.ValidationException;
import hadithdb.dto.HadithDTO;
import hadithdb.dto.TranslationDTO;
import hadithdb.exception.DataAccessException;
import hadithdb.exception.RecordNotFoundException;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/** Hadith list -> Hadith editor -> translations. Business rules remain in BLL. */
public class HadithPanel extends BorderPane {
    private final HadithBO hadithBO;
    private final int chapterId;
    private int editingHadithId;
    private final TableView<HadithDTO> hadithTable = FxUi.table();
    private final SearchTable<HadithDTO> hadithRows;
    private final TextField numberField = new TextField();
    private final TextField sourceField = new TextField();
    private final TextArea arabicArea = FxUi.area(4);
    private final TextArea isnadArea = FxUi.area(3);
    private final TextArea matnArea = FxUi.area(3);
    private final TextArea notesArea = FxUi.area(2);
    private final TextField firstLanguageField = new TextField();
    private final TextArea firstTextArea = FxUi.area(3);
    private final TextField firstTranslatorField = new TextField();
    private final Label errorLabel = FxUi.errorLabel();
    private final Label listStatus = FxUi.successLabel();
    private final Label editorTitle = FxUi.pageTitle("");
    private final Label editorDescription = FxUi.hint("");
    private final VBox listPage = new VBox(18);
    private final VBox editorPage = new VBox(18);
    private VBox firstTranslationCard;
    private final TranslationManagementView translationView;
    private final HadithMetadataPanel metadataView;
    private final VBox metadataPage = new VBox(16);
    private final Button metadataButton = FxUi.secondary(new Button("Manage metadata / متعلقہ معلومات"));
    private final Button translationsButton = FxUi.primary(new Button("Manage translations / تراجم"));
    private final FormBar hadithBar;

    private final DataChangeModel dataChanges;

    public HadithPanel(BLLFacade business, int chapterId) {
        this(business, chapterId, new DataChangeModel());
    }

    public HadithPanel(BLLFacade business, int chapterId, DataChangeModel dataChanges) {
        this(business.hadith(), business.translations(), business, chapterId, dataChanges);
    }

    public HadithPanel(HadithBO hadithBO, TranslationBO translationBO, BLLFacade business, int chapterId) {
        this(hadithBO, translationBO, business, chapterId, new DataChangeModel());
    }

    private HadithPanel(HadithBO hadithBO, TranslationBO translationBO, BLLFacade business,
            int chapterId, DataChangeModel dataChanges) {
        this.dataChanges = java.util.Objects.requireNonNull(dataChanges);
        this.hadithBO = hadithBO;
        this.chapterId = chapterId;
        setPadding(FxUi.PAGE_PADDING);
        getStyleClass().add("page");

        hadithTable.getColumns().add(FxUi.column("Hadith no. / حدیث نمبر", HadithDTO::getHadithNumber));
        hadithTable.getColumns().add(FxUi.column("Source reference / حوالہ", HadithDTO::getSourceReference));
        TableColumn<HadithDTO, String> arabicColumn = FxUi.column("Arabic text preview / عربی متن",
                h -> preview(h.getArabicText()));
        FxUi.makeRightToLeft(arabicColumn, UiFonts.arabicCapable(UiFonts.TABLE_RTL));
        hadithTable.getColumns().add(arabicColumn);
        hadithTable.setFixedCellSize(44);
        hadithRows = new SearchTable<>(hadithTable,
                "No Hadith records in this chapter. Choose '+ New Hadith' to create the first one."
                + "\nاس باب میں ابھی کوئی حدیث نہیں۔ '+ New Hadith' سے پہلی حدیث شامل کریں۔",
                h -> SearchTable.join(h.getHadithNumber(), h.getSourceReference(), h.getArabicText()));
        hadithRows.field().setPromptText("Search by number, source or Arabic text / نمبر، حوالہ یا عربی متن");
        hadithRows.field().setPrefWidth(360);
        hadithTable.setOnMouseClicked(e -> {
            if (e.getButton() == MouseButton.PRIMARY && e.getClickCount() == 2) {
                HadithDTO item = hadithTable.getSelectionModel().getSelectedItem();
                if (item != null) openHadith(item.getId());
            }
        });
        hadithTable.addEventHandler(KeyEvent.KEY_PRESSED, e -> {
            HadithDTO item = hadithTable.getSelectionModel().getSelectedItem();
            if (e.getCode() == KeyCode.ENTER && item != null) {
                e.consume();
                openHadith(item.getId());
            }
        });

        styleTextArea(arabicArea, true, "arabic-editor");
        styleTextArea(isnadArea, true, "arabic-editor");
        styleTextArea(matnArea, true, "arabic-editor");
        styleTextArea(notesArea, false, "commentary-editor");
        styleTextArea(firstTextArea, false, "translation-editor");
        firstLanguageField.setPromptText("e.g. English, Urdu / مثلاً English، Urdu");
        firstTextArea.setPromptText("Enter the first translation here / پہلا ترجمہ یہاں لکھیں");
        firstTranslatorField.setPromptText("Optional translator name or documentary source / اختیاری");
        firstLanguageField.focusedProperty().addListener((o, old, focused) -> {
            if (!focused) updateFirstTranslationDirection();
        });

        hadithBar = new FormBar("Hadith", this::saveHadith, this::deleteHadith, this::showList)
                .texts("New Hadith / نئی حدیث", "Add Hadith / حدیث شامل کریں", Messages.SAVE_CHANGES,
                        Messages.DELETE, Messages.CANCEL, Messages.EDITING);
        hadithBar.cancelOnEscape(this);
        translationView = new TranslationManagementView(translationBO, () -> openHadith(editingHadithId), dataChanges);
        metadataView = new HadithMetadataPanel(business, dataChanges);
        buildMetadataPage();
        metadataButton.setOnAction(e -> openMetadata());
        FxUi.tip(metadataButton, "Link narrators, topics and grades / راوی، موضوعات اور درجات منسلک کریں");
        translationsButton.setOnAction(e -> {
            if (editingHadithId > 0) {
                translationView.showHadith(editingHadithId, numberField.getText());
                setCenter(translationView);
            }
        });
        FxUi.tip(translationsButton, "Add, edit or delete translations / تراجم شامل، تبدیل یا حذف کریں");

        buildListPage();
        buildEditorPage();
        loadHadith();
    }

    private void buildMetadataPage() {
        Button back = FxUi.backButton(() -> openHadith(editingHadithId));
        Label title = FxUi.pageTitle("Hadith metadata / حدیث کی متعلقہ معلومات");
        Label subtitle = FxUi.hint("Connect existing narrators, topics and documented grades to this Hadith."
                + " / موجودہ راوی، موضوعات اور درجات اس حدیث سے منسلک کریں۔");
        HBox heading = new HBox(14, back, new VBox(5, title, subtitle));
        heading.setAlignment(Pos.CENTER_LEFT);
        metadataPage.setFillWidth(true);
        metadataPage.getChildren().setAll(heading, metadataView);
        VBox.setVgrow(metadataView, Priority.ALWAYS);
    }

    private void openMetadata() {
        if (editingHadithId <= 0) return;
        metadataView.selectHadith(editingHadithId, numberField.getText());
        setCenter(metadataPage);
    }

    private void buildListPage() {
        Label title = FxUi.pageTitle("Hadith records / احادیث");
        Label subtitle = FxUi.hint("Choose a Hadith to review, edit or manage its translations."
                + " / ترمیم یا تراجم کے لیے حدیث منتخب کریں۔");
        Button create = FxUi.primary(new Button("+ New Hadith / نئی حدیث"));
        create.setOnAction(e -> startNewHadith());
        HBox heading = new HBox(14, new VBox(5, title, subtitle), stretch(), create);
        heading.setAlignment(Pos.CENTER_LEFT);

        Button open = FxUi.primary(new Button("Open selected Hadith / منتخب حدیث کھولیں"));
        open.disableProperty().bind(hadithTable.getSelectionModel().selectedItemProperty().isNull());
        open.setOnAction(e -> {
            HadithDTO selected = hadithTable.getSelectionModel().getSelectedItem();
            if (selected != null) openHadith(selected.getId());
        });
        Label hint = FxUi.selectionHint(hadithTable.getSelectionModel().selectedItemProperty().isNull());
        HBox tools = new HBox(12, hadithRows.field(), open, hint, stretch(), listStatus);
        tools.setAlignment(Pos.CENTER_LEFT);
        Label help = FxUi.hint("Select a row, then Open. Double-click or Enter also works."
                + " / قطار منتخب کر کے کھولیں؛ ڈبل کلک یا Enter بھی کام کرتا ہے۔");
        VBox tableCard = FxUi.card(tools, hadithTable, help);
        VBox.setVgrow(hadithTable, Priority.ALWAYS);
        listPage.getChildren().setAll(heading, tableCard);
        VBox.setVgrow(tableCard, Priority.ALWAYS);
        listPage.setFillWidth(true);
    }

    private void buildEditorPage() {
        Button back = FxUi.backButton(this::showList);
        FxUi.tip(back, "Back to all Hadith of this chapter / اس باب کی تمام احادیث پر واپس");
        VBox titles = new VBox(5, editorTitle, editorDescription);
        HBox heading = new HBox(14, back, titles, stretch(), translationsButton, metadataButton);
        heading.setAlignment(Pos.CENTER_LEFT);

        Label originalTitle = FxUi.sectionTitle("Original Hadith content / اصل متن");
        Label originalHelp = FxUi.hint("Required fields are marked *. Arabic text is stored exactly as entered."
                + " / * والے خانے لازمی ہیں۔ عربی متن جوں کا توں محفوظ ہوتا ہے۔");
        VBox primary = new VBox(16,
                labeledField("Hadith number / حدیث نمبر *", "Unique number within this chapter / اس باب میں منفرد نمبر", numberField),
                labeledField("Source reference / حوالہ *", "Book, reference or edition information / کتاب، حوالہ یا ایڈیشن", sourceField),
                labeledField("Original Arabic text / عربی متن *", "Enter the original Arabic narration exactly as sourced"
                        + " / عربی روایت ماخذ کے مطابق لکھیں", arabicArea));
        VBox original = FxUi.card(originalTitle, originalHelp, primary);

        Label optionalTitle = FxUi.sectionTitle("Additional source details / اضافی تفصیل");
        Label optionalHelp = FxUi.hint("Optional information; source text and administrator notes remain separate."
                + " / اختیاری معلومات؛ متن اور منتظم کے حواشی الگ رہتے ہیں۔");
        VBox optionalFields = new VBox(16,
                labeledField("Isnad / سند (optional)", "Chain of transmission, if provided separately / سلسلۂ سند", isnadArea),
                labeledField("Matn / متن (optional)", "Main narration text, if provided separately / اصل روایت", matnArea),
                labeledField("Administrator notes / منتظم کے حواشی (optional)",
                        "Your commentary; not part of the original source / آپ کی وضاحت، ماخذ کا حصہ نہیں", notesArea));
        VBox optional = FxUi.card(optionalTitle, optionalHelp, optionalFields);

        Label firstTitle = FxUi.sectionTitle("First translation / پہلا ترجمہ");
        Label firstHelp = FxUi.hint("Required only when creating a Hadith. More languages can be added after saving."
                + " / صرف نئی حدیث کے لیے لازمی؛ مزید زبانیں بعد میں شامل کریں۔");
        VBox firstFields = new VBox(16,
                labeledField("Language / زبان *", "For example: English or Urdu / مثلاً English یا Urdu", firstLanguageField),
                labeledField("Translated text / ترجمہ *", "Enter the first translation of this Hadith / اس حدیث کا پہلا ترجمہ", firstTextArea),
                labeledField("Translator / source (optional) / مترجم یا ماخذ", "Person or documentary source / شخص یا ماخذ", firstTranslatorField));
        firstTranslationCard = FxUi.card(firstTitle, firstHelp, firstFields);

        VBox content = new VBox(16, original, optional, firstTranslationCard, errorLabel,
                FxUi.card(hadithBar.bar()));
        ScrollPane scroll = FxUi.scroll(content);
        editorPage.getChildren().setAll(heading, scroll);
        VBox.setVgrow(scroll, Priority.ALWAYS);
    }

    private void startNewHadith() {
        editingHadithId = 0;
        numberField.clear(); sourceField.clear(); arabicArea.clear();
        isnadArea.clear(); matnArea.clear(); notesArea.clear();
        firstLanguageField.clear(); firstTextArea.clear(); firstTranslatorField.clear();
        errorLabel.setText(" ");
        enableFirstTranslation(true);
        translationsButton.setVisible(false);
        translationsButton.setManaged(false);
        metadataButton.setVisible(false);
        metadataButton.setManaged(false);
        editorTitle.setText("Create a Hadith / نئی حدیث");
        editorDescription.setText("Step 1 of 2: save the Hadith and its first translation together."
                + " / مرحلہ 1 از 2: حدیث اور اس کا پہلا ترجمہ ایک ساتھ محفوظ کریں۔");
        hadithBar.addMode();
        setCenter(editorPage);
        numberField.requestFocus();
    }

    private void openHadith(int id) {
        HadithDTO dto = hadithBO.getHadith(id);
        if (dto == null) { loadHadith(); return; }
        editingHadithId = dto.getId();
        numberField.setText(dto.getHadithNumber());
        sourceField.setText(dto.getSourceReference());
        arabicArea.setText(dto.getArabicText());
        isnadArea.setText(dto.getIsnad());
        matnArea.setText(dto.getMatn());
        notesArea.setText(dto.getNotes());
        errorLabel.setText(" ");
        enableFirstTranslation(false);
        translationsButton.setVisible(true);
        translationsButton.setManaged(true);
        metadataButton.setVisible(true);
        metadataButton.setManaged(true);
        editorTitle.setText("Hadith " + dto.getHadithNumber() + " / حدیث " + dto.getHadithNumber());
        editorDescription.setText("Edit its original content or open translation management."
                + " / اصل متن میں ترمیم کریں یا تراجم کھولیں۔");
        hadithBar.editMode("Hadith " + dto.getHadithNumber());
        setCenter(editorPage);
    }

    private void saveHadith() {
        errorLabel.setText(" ");
        int savedId;
        try {
            HadithDTO dto = new HadithDTO(editingHadithId, chapterId, numberField.getText(),
                    arabicArea.getText(), sourceField.getText(), isnadArea.getText(), matnArea.getText(),
                    notesArea.getText());
            if (editingHadithId == 0) {
                TranslationDTO first = new TranslationDTO(0, 0, firstLanguageField.getText(),
                        firstTextArea.getText(), firstTranslatorField.getText());
                savedId = hadithBO.createHadith(dto, first);
            } else {
                hadithBO.updateHadith(dto);
                savedId = editingHadithId;
            }
        } catch (ValidationException e) {
            errorLabel.setText(e.getMessage());
            focusField(e.getField());
            return;
        } catch (RecordNotFoundException e) {
            ErrorHandler.showNotFound(this, e);
            loadHadith();
            return;
        } catch (DataAccessException e) {
            ErrorHandler.showDatabase(this, e);
            return;
        }
        dataChanges.publish(DataChangeType.HADITH);
        hadithRows.setAll(hadithBO.listHadith(chapterId));
        openHadith(savedId);
        hadithBar.saved();
    }

    private void deleteHadith() {
        if (editingHadithId <= 0) return;
        try {
            if (hadithBO.deleteHadith(editingHadithId, new FxConfirmer(this, hadithBar.editingName()))) {
                dataChanges.publish(DataChangeType.HADITH);
                loadHadith();
                FxUi.flash(listStatus, Messages.DELETED);
            }
        } catch (RecordNotFoundException e) {
            ErrorHandler.showNotFound(this, e);
            loadHadith();
        } catch (DataAccessException e) {
            ErrorHandler.showDatabase(this, e);
        }
    }

    private void loadHadith() {
        hadithRows.setAll(hadithBO.listHadith(chapterId));
        showList();
    }

    private void showList() {
        setCenter(listPage);
    }

    private void enableFirstTranslation(boolean enabled) {
        firstTranslationCard.setManaged(enabled);
        firstTranslationCard.setVisible(enabled);
    }

    private void focusField(String field) {
        if ("HadithNumber".equals(field)) numberField.requestFocus();
        else if ("SourceReference".equals(field)) sourceField.requestFocus();
        else if ("ArabicText".equals(field)) arabicArea.requestFocus();
        else if ("Language".equals(field)) firstLanguageField.requestFocus();
        else if ("TranslatedText".equals(field)) firstTextArea.requestFocus();
        else if ("Translator".equals(field)) firstTranslatorField.requestFocus();
    }

    private void updateFirstTranslationDirection() {
        boolean rtl = Boolean.TRUE.equals(TranslationDirection.forLanguage(firstLanguageField.getText()));
        if (rtl) FxUi.rightToLeft(firstTextArea);
        else FxUi.leftToRight(firstTextArea);
        firstTextArea.setFont(UiFonts.arabicCapable(rtl ? UiFonts.URDU : UiFonts.BODY));
    }

    private static void styleTextArea(TextArea area, boolean rtl, String styleClass) {
        area.setWrapText(true);
        area.setFont(UiFonts.arabicCapable(rtl ? UiFonts.ARABIC : UiFonts.BODY));
        area.getStyleClass().add(styleClass);
        if (rtl) FxUi.rightToLeft(area);
    }

    /** Keep each label directly above its field, even in narrow windows. */
    private static VBox labeledField(String title, String hint, Node field) {
        Label label = new Label(title);
        label.getStyleClass().add("field-label");
        label.setWrapText(true);
        label.setLabelFor(field);
        Label explanation = FxUi.hint(hint);
        if (field instanceof javafx.scene.control.Control) {
            javafx.scene.control.Control control = (javafx.scene.control.Control) field;
            control.setMaxWidth(Double.MAX_VALUE);
            control.setAccessibleText(title);
            control.setAccessibleHelp(hint);
        }
        VBox block = new VBox(6, label, explanation, field);
        block.setFillWidth(true);
        return block;
    }

    private static Region stretch() { Region spacer = new Region(); HBox.setHgrow(spacer, Priority.ALWAYS); return spacer; }
    private static String preview(String text) {
        if (text == null) return "";
        String oneLine = text.replace('\n', ' ').replace('\r', ' ');
        return oneLine.length() > 90 ? oneLine.substring(0, 90) + "…" : oneLine;
    }
}
