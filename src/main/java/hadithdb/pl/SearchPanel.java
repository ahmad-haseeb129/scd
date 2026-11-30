package hadithdb.pl;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Supplier;

import javafx.beans.binding.Bindings;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TitledPane;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleGroup;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import hadithdb.bll.HadithSearchBO;
import hadithdb.bll.BLLFacade;
import hadithdb.dto.HadithFilterCriteria;
import hadithdb.bll.ValidationException;
import hadithdb.dto.HadithSummaryDTO;
import hadithdb.exception.DataAccessException;
import hadithdb.exception.RecordNotFoundException;

/**
 * The reader's search screen (UC-09): ordinary text search and "Similar Hadith" search.
 *
 * The panel holds no search logic: it calls {@link HadithSearchBO} and shows what comes back.
 * Everything it remembers (mode, query, source Hadith, language, current results) lives only in this
 * object for the running session; nothing is saved (BR-16). Searches run on a background thread so
 * the window stays responsive on a large database; the buttons are disabled while one runs.
 */
public class SearchPanel extends BorderPane
{
    // English / Urdu labels, sources are compiled as UTF-8.
    private static final String TITLE = "Search / تلاش";
    private static final String MODE_TEXT = "Text search / متن کی تلاش";
    private static final String MODE_SIMILAR = "Similar Hadith / مشابہ احادیث";
    private static final String SEARCH = "Search / تلاش";
    private static final String CLEAR = "Clear / صاف کریں";
    private static final String FIND = "Find / تلاش کریں";
    private static final String OPEN = "Open / کھولیں";
    private static final String FIND_SIMILAR = "Find similar / مشابہ تلاش کریں";
    private static final String LANGUAGE = "Comparison language / موازنہ کی زبان";
    private static final String QUERY_PROMPT =
            "Arabic text, translation, number, narrator or topic / عربی، ترجمہ، نمبر، راوی یا موضوع";
    private static final String NO_SOURCE =
            "No source Hadith yet. Run a text search, select a result and press \"Find similar\". / "
            + "ابھی کوئی بنیادی حدیث منتخب نہیں۔ پہلے تلاش کریں، نتیجہ منتخب کریں اور \"مشابہ تلاش کریں\" دبائیں۔";
    private static final String SOURCE = "Source Hadith / بنیادی حدیث: ";
    private static final String SEARCHING = "Searching… / تلاش جاری ہے…";
    private static final String SCORE = "Similarity / مشابہت";
    private static final String NUMBER = "Number / نمبر";
    private static final String REFERENCE = "Source reference / حوالہ";
    private static final String LOCATION = "Location / مقام";
    private static final String PREVIEW = "Preview / جھلک";
    private static final String LANGUAGE_COLUMN = "Language / زبان";
    private static final String MATCHED_IN = "Matched in / ملا";

    /** What one mode remembers between visits to the screen. */
    private static final class View
    {
        private List<HadithSummaryDTO> rows = new ArrayList<>();
        private List<HadithSummaryDTO> originalRows;
        private HadithFilterPanel filters;
        private HadithFilterCriteria applied = HadithFilterCriteria.builder().build();

        private void reset()
        {
            rows = new ArrayList<>();
            originalRows = null;
            filters = null;
            applied = HadithFilterCriteria.builder().build();
            status = "";
            emptyMessage = "";
        }

        private void setResults(List<HadithSummaryDTO> result)
        {
            reset();
            originalRows = List.copyOf(result);
            rows = originalRows;
        }
        private String status = "";
        private String emptyMessage = "";
    }

    private final HadithSearchBO bo;
    private final BLLFacade business;
    private final DataChangeModel dataChanges;
    private final TitledPane filterSection = new TitledPane();
    private final ScrollPane filterScroll = new ScrollPane();
    private final Consumer<Integer> onOpenHadith;

    private final RadioButton textMode = new RadioButton(MODE_TEXT);
    private final RadioButton similarMode = new RadioButton(MODE_SIMILAR);

    private final TextField queryField = new TextField();
    private final Button searchButton = new Button(SEARCH);
    private final Button clearTextButton = new Button(CLEAR);
    private final VBox textForm;

    private final Label sourceLabel = new Label(NO_SOURCE);
    private final ComboBox<String> languageBox = new ComboBox<>();
    private final Button findButton = new Button(FIND);
    private final Button clearSimilarButton = new Button(CLEAR);
    private final VBox similarForm;

    private final Label errorLabel = FxUi.errorLabel();
    private final Label statusLabel = new Label(" ");
    private final Label similarNote = new Label(HadithSearchBO.TEXTUALLY_SIMILAR);
    private final Label placeholder = new Label();

    private final TableView<HadithSummaryDTO> table = FxUi.table();
    private TableColumn<HadithSummaryDTO, String> scoreColumn;
    private TableColumn<HadithSummaryDTO, String> languageColumn;
    private TableColumn<HadithSummaryDTO, String> matchedColumn;
    private final Button openButton = new Button(OPEN);
    private final Button findSimilarButton = new Button(FIND_SIMILAR);

    private final View textView = new View();
    private final View similarView = new View();

    private int sourceId;
    private String sourceNumber = "";
    private String sourceReference = "";
    private String chosenLanguage;
    private final BooleanProperty busy = new SimpleBooleanProperty(false);
    private final BooleanProperty hasSource = new SimpleBooleanProperty(false);

    /**
     * @param bo           the search business object
     * @param onOpenHadith called with the Hadith id when the reader opens a result (UC-11)
     */
    public SearchPanel(HadithSearchBO bo, Consumer<Integer> onOpenHadith)
    {
        this(bo, onOpenHadith, null);
    }

    public SearchPanel(HadithSearchBO bo, Consumer<Integer> onOpenHadith, BLLFacade business)
    {
        this(bo, onOpenHadith, business, new DataChangeModel());
    }

    public SearchPanel(HadithSearchBO bo, Consumer<Integer> onOpenHadith, BLLFacade business,
            DataChangeModel dataChanges)
    {
        this.dataChanges = java.util.Objects.requireNonNull(dataChanges);
        this.bo = bo;
        this.business = business;
        this.onOpenHadith = onOpenHadith;

        textForm = buildTextForm();
        similarForm = buildSimilarForm();
        buildTable();

        ToggleGroup modes = new ToggleGroup();
        textMode.setToggleGroup(modes);
        similarMode.setToggleGroup(modes);
        textMode.setSelected(true);
        textMode.setFont(UiFonts.arabicCapable(14));
        similarMode.setFont(UiFonts.arabicCapable(14));
        modes.selectedToggleProperty().addListener((source, before, now) ->
        {
            if (now == null && before != null)
            {
                before.setSelected(true);
                return;
            }
            applyMode();
        });

        HBox modeRow = new HBox(16, textMode, similarMode);
        modeRow.setAlignment(Pos.CENTER_LEFT);

        errorLabel.setFont(UiFonts.arabicCapable(14));
        filterSection.setId("search-filters");
        filterSection.setText("Filter and sort / فلٹر اور ترتیب");
        filterSection.setExpanded(false);
        filterScroll.setFitToWidth(true);
        filterScroll.setPrefViewportHeight(240);
        filterScroll.setMaxHeight(260);
        filterSection.setContent(filterScroll);
        filterSection.disableProperty().bind(busy);
        VBox top = new VBox(8, FxUi.pageHeader(TITLE, modeRow), textForm, similarForm, errorLabel, filterSection);

        statusLabel.setFont(UiFonts.arabicCapable(14));
        statusLabel.setWrapText(true);
        similarNote.setFont(UiFonts.arabicCapable(14));
        similarNote.setWrapText(true);
        similarNote.getStyleClass().add("hint");
        statusLabel.getStyleClass().add("status-text");
        FxUi.primary(openButton);
        FxUi.secondary(findSimilarButton);
        FxUi.tip(openButton, "Open the selected Hadith (Enter or double-click) / منتخب حدیث کھولیں");
        FxUi.tip(findSimilarButton, "Find Hadith with similar wording to the selected one / منتخب حدیث سے ملتی جلتی احادیث");
        HBox buttons = FxUi.buttonRow(openButton, findSimilarButton,
                FxUi.selectionHint(table.getSelectionModel().selectedItemProperty().isNull()));
        VBox bottom = new VBox(6, statusLabel, similarNote, buttons);

        setPadding(FxUi.PAGE_PADDING);
        getStyleClass().add("page");
        setTop(top);
        setCenter(table);
        setBottom(bottom);
        BorderPane.setMargin(table, new Insets(10, 0, 10, 0));
        FxUi.busyOverlay(this, table, busy, SEARCHING);

        queryField.setId("search-query");
        searchButton.setId("search-submit");
        clearTextButton.setId("search-clear");
        table.setId("search-results");
        openButton.setId("search-open");
        findSimilarButton.setId("search-find-similar");
        findButton.setId("search-similar-submit");
        wireActions();
        applyMode();
    }

    // ---------- public entry point ----------

    /**
     * Starts a similarity search from a Hadith chosen elsewhere (for example a Hadith list): shows
     * the "Similar Hadith" mode with that Hadith as the source and its languages in the picker.
     */
    public void showSimilarTo(int hadithId, String hadithNumber, String reference)
    {
        if (busy.get()) return;
        List<String> languages;
        try
        {
            languages = bo.availableLanguages(hadithId);
        }
        catch (RecordNotFoundException e)
        {
            ErrorHandler.showNotFound(this, e);
            return;
        }
        catch (DataAccessException e)
        {
            ErrorHandler.showDatabase(this, e);
            return;
        }
        sourceId = hadithId;
        hasSource.set(true);
        sourceNumber = hadithNumber == null ? "" : hadithNumber;
        sourceReference = reference == null ? "" : reference;
        languageBox.getItems().setAll(languages);
        String keep = chosenLanguage != null && languages.contains(chosenLanguage) ? chosenLanguage : languages.get(0);
        languageBox.setValue(keep);
        similarView.reset();
        errorLabel.setText(" ");
        sourceLabel.setText(SOURCE + sourceNumber + "  —  " + sourceReference);
        similarMode.setSelected(true);
        applyMode();
    }

    // ---------- building the screen ----------

    private VBox buildTextForm()
    {
        UiText.field(queryField);
        queryField.setPromptText(QUERY_PROMPT);
        HBox.setHgrow(queryField, Priority.ALWAYS);
        searchButton.disableProperty().bind(busy.or(Bindings.createBooleanBinding(
                () -> isBlank(queryField.getText()), queryField.textProperty())));
        FxUi.primary(searchButton);
        FxUi.secondary(clearTextButton);
        queryField.setAccessibleText(QUERY_PROMPT);
        FxUi.tip(searchButton, "Search (Enter) / تلاش کریں (Enter)");
        FxUi.tip(clearTextButton, "Clear the query and results / تلاش اور نتائج صاف کریں");
        HBox row = new HBox(8, queryField, searchButton, clearTextButton);
        row.setAlignment(Pos.CENTER_LEFT);
        return new VBox(6, row);
    }

    private VBox buildSimilarForm()
    {
        sourceLabel.setFont(UiFonts.arabicCapable(14));
        sourceLabel.setWrapText(true);
        languageBox.setPromptText(LANGUAGE);
        languageBox.setMinWidth(220);
        Label languageCaption = new Label(LANGUAGE);
        languageCaption.setFont(UiFonts.arabicCapable(14));
        languageCaption.setLabelFor(languageBox);
        languageBox.setAccessibleText(LANGUAGE);
        FxUi.primary(findButton);
        FxUi.secondary(clearSimilarButton);
        FxUi.tip(findButton, "Find similar Hadith (Enter) / مشابہ احادیث تلاش کریں (Enter)");
        HBox row = new HBox(8, languageCaption, languageBox, findButton, clearSimilarButton);
        row.setAlignment(Pos.CENTER_LEFT);
        return new VBox(6, sourceLabel, row);
    }

    private void buildTable()
    {
        // The score is shown as a percentage (0.875 -> 87.5%); the order and value are unchanged.
        scoreColumn = FxUi.column(SCORE, row -> row.getScore() == null ? ""
                : String.format(Locale.ROOT, "%.1f%%", row.getScore() * 100));
        scoreColumn.setMinWidth(90);
        scoreColumn.setMaxWidth(100);
        TableColumn<HadithSummaryDTO, String> number = FxUi.column(NUMBER, HadithSummaryDTO::getHadithNumber);
        number.setMinWidth(90);
        number.setMaxWidth(130);
        TableColumn<HadithSummaryDTO, String> reference = FxUi.column(REFERENCE, HadithSummaryDTO::getSourceReference);
        TableColumn<HadithSummaryDTO, String> location = FxUi.column(LOCATION, HadithSummaryDTO::getLocation);
        TableColumn<HadithSummaryDTO, String> preview = FxUi.column(PREVIEW, HadithSummaryDTO::getPreview);
        languageColumn = FxUi.column(LANGUAGE_COLUMN, HadithSummaryDTO::getLanguage);
        languageColumn.setMinWidth(90);
        languageColumn.setMaxWidth(130);
        matchedColumn = FxUi.column(MATCHED_IN, HadithSummaryDTO::getMatchedIn);
        matchedColumn.setMinWidth(110);
        matchedColumn.setMaxWidth(180);

        List<TableColumn<HadithSummaryDTO, String>> all = new ArrayList<>();
        all.add(scoreColumn);
        all.add(number);
        all.add(reference);
        all.add(location);
        all.add(preview);
        all.add(languageColumn);
        all.add(matchedColumn);
        for (TableColumn<HadithSummaryDTO, String> column : all)
        {
            column.setSortable(false);
            UiText.column(column);
            table.getColumns().add(column);
        }
        placeholder.setWrapText(true);
        placeholder.setFont(UiFonts.arabicCapable(14));
        table.setPlaceholder(placeholder);
    }

    private void wireActions()
    {
        searchButton.setOnAction(e -> runTextSearch());
        // Enter searches in the visible mode: each mode's main button is the default button.
        searchButton.defaultButtonProperty().bind(textMode.selectedProperty());
        findButton.defaultButtonProperty().bind(similarMode.selectedProperty());
        queryField.setOnKeyPressed(e ->
        {
            if (e.getCode() == KeyCode.ENTER && !searchButton.isDisable())
            {
                e.consume();
                runTextSearch();
            }
        });
        clearTextButton.setOnAction(e -> clearText());

        findButton.disableProperty().bind(busy.or(hasSource.not()).or(languageBox.valueProperty().isNull()));
        queryField.disableProperty().bind(busy);
        clearTextButton.disableProperty().bind(busy);
        languageBox.disableProperty().bind(busy);
        clearSimilarButton.disableProperty().bind(busy);
        table.disableProperty().bind(busy);
        textMode.disableProperty().bind(busy);
        similarMode.disableProperty().bind(busy);
        findButton.setOnAction(e -> runSimilarSearch());
        clearSimilarButton.setOnAction(e -> clearSimilar());
        languageBox.valueProperty().addListener((source, before, now) ->
        {
            if (now != null)
            {
                chosenLanguage = now;
            }
        });

        openButton.disableProperty().bind(busy.or(table.getSelectionModel().selectedItemProperty().isNull()));
        findSimilarButton.disableProperty().bind(busy.or(table.getSelectionModel().selectedItemProperty().isNull()));
        openButton.setOnAction(e -> open());
        findSimilarButton.setOnAction(e -> findSimilarOfSelection());
        table.setOnMouseClicked(e ->
        {
            if (e.getClickCount() == 2)
            {
                open();
            }
        });
        table.setOnKeyPressed(e ->
        {
            if (e.getCode() == KeyCode.ENTER)
            {
                e.consume();
                open();
            }
        });
    }

    // ---------- modes ----------

    private boolean inSimilarMode()
    {
        return similarMode.isSelected();
    }

    /** Shows the form, columns and remembered results of the selected mode. */
    private void applyMode()
    {
        boolean similar = inSimilarMode();
        textForm.setVisible(!similar);
        textForm.setManaged(!similar);
        similarForm.setVisible(similar);
        similarForm.setManaged(similar);
        similarNote.setVisible(similar);
        similarNote.setManaged(similar);
        scoreColumn.setVisible(similar);
        languageColumn.setVisible(similar);
        matchedColumn.setVisible(!similar);
        errorLabel.setText(" ");

        View view = similar ? similarView : textView;
        if (!table.getItems().equals(view.rows))
        {
            HadithSummaryDTO selected = table.getSelectionModel().getSelectedItem();
            table.getItems().setAll(view.rows);
            if (selected != null && view.rows.contains(selected))
                table.getSelectionModel().select(selected);
        }
        placeholder.setText(view.emptyMessage);
        statusLabel.setText(view.status.isEmpty() ? " " : view.status
                + (view.applied.isFiltered() ? " | Filtered / فلٹر شدہ: " + count(view.rows.size()) : ""));
        showFilters(view);
    }

    // ---------- UC-10: filter the current mode's original result set ----------

    private void showFilters(View view)
    {
        boolean available = business != null && view.originalRows != null;
        filterSection.setVisible(available);
        filterSection.setManaged(available);
        if (!available)
        {
            filterScroll.setContent(null);
            return;
        }
        if (view.filters == null)
        {
            view.filters = new HadithFilterPanel(business, true,
                    (criteria, originalOrder) -> applyFilters(view, criteria, originalOrder),
                    HadithFilterCriteria.builder().build(), dataChanges);
            view.filters.showResult(view.applied, view.rows.size());
        }
        if (filterScroll.getContent() != view.filters)
            filterScroll.setContent(view.filters);
        filterSection.setText("Filter and sort / فلٹر اور ترتیب — "
                + view.applied.activeFilterCount() + " active | " + count(view.rows.size()));
    }

    private void applyFilters(View view, HadithFilterCriteria criteria, boolean originalOrder)
    {
        if (busy.get() || view.originalRows == null || view != (inSimilarMode() ? similarView : textView)) return;
        List<HadithSummaryDTO> original = view.originalRows;
        execute(() -> business.filter().filter(criteria, original, originalOrder), rows ->
        {
            view.rows = rows;
            view.applied = criteria;
            view.emptyMessage = rows.isEmpty()
                    ? "No matching Hadith. Revise or clear filters. / کوئی نتیجہ نہیں۔ فلٹر تبدیل کریں۔" : "";
            view.filters.showResult(criteria, rows.size(), originalOrder);
        });
    }

    // ---------- actions ----------

    private void runTextSearch()
    {
        String query = queryField.getText();
        execute(() -> bo.searchText(query), rows ->
        {
            textView.setResults(rows);
            textView.emptyMessage = rows.isEmpty() ? HadithSearchBO.NO_TEXT_RESULTS : "";
            textView.status = "Text search / متن کی تلاش: " + count(rows.size());
        });
    }

    private void runSimilarSearch()
    {
        int id = sourceId;
        String language = languageBox.getValue();
        execute(() -> bo.findSimilar(id, language), rows ->
        {
            similarView.setResults(rows);
            similarView.emptyMessage = rows.isEmpty() ? HadithSearchBO.NO_SIMILAR_RESULTS : "";
            similarView.status = LANGUAGE + ": " + language + "  |  " + count(rows.size());
        });
    }

    private void clearText()
    {
        queryField.clear();
        textView.reset();
        applyMode();
    }

    private void clearSimilar()
    {
        sourceId = 0;
        hasSource.set(false);
        sourceNumber = "";
        sourceReference = "";
        languageBox.getItems().clear();
        languageBox.setValue(null);
        sourceLabel.setText(NO_SOURCE);
        similarView.reset();
        applyMode();
    }

    private void findSimilarOfSelection()
    {
        if (busy.get()) return;
        HadithSummaryDTO row = table.getSelectionModel().getSelectedItem();
        if (row != null)
        {
            showSimilarTo(row.getHadithId(), row.getHadithNumber(), row.getSourceReference());
        }
    }

    private void open()
    {
        if (busy.get()) return;
        HadithSummaryDTO row = table.getSelectionModel().getSelectedItem();
        if (row != null && onOpenHadith != null)
        {
            onOpenHadith.accept(row.getHadithId());
        }
    }

    // ---------- running a search ----------

    /** Runs the search off the UI thread, then shows the rows or the matching error. */
    private void execute(Supplier<List<HadithSummaryDTO>> work, Consumer<List<HadithSummaryDTO>> done)
    {
        if (busy.get()) return;
        errorLabel.setText(" ");
        setBusy(true);
        statusLabel.setText(SEARCHING);
        Task<List<HadithSummaryDTO>> task = new Task<List<HadithSummaryDTO>>()
        {
            @Override
            protected List<HadithSummaryDTO> call()
            {
                return work.get();
            }
        };
        task.setOnSucceeded(event ->
        {
            done.accept(task.getValue());
            setBusy(false);
            applyMode();
        });
        task.setOnFailed(event ->
        {
            setBusy(false);
            applyMode();
            showFailure(task.getException());
        });
        Thread worker = new Thread(task, "hadith-search");
        worker.setDaemon(true);
        worker.start();
    }

    private void showFailure(Throwable failure)
    {
        if (failure instanceof ValidationException)
        {
            ErrorHandler.showValidation(errorLabel, (ValidationException) failure);
        }
        else if (failure instanceof RecordNotFoundException)
        {
            ErrorHandler.showNotFound(this, (RecordNotFoundException) failure);
        }
        else if (failure instanceof DataAccessException)
        {
            ErrorHandler.showDatabase(this, (DataAccessException) failure);
        }
        else
        {
            ErrorHandler.showUnexpected(this, failure);
        }
    }

    private void setBusy(boolean value)
    {
        busy.set(value);
    }

    // ---------- small helpers ----------

    private static boolean isBlank(String text)
    {
        return text == null || text.trim().isEmpty();
    }

    private static String count(int number)
    {
        return number + (number == 1 ? " result" : " results") + " / " + number + " نتائج";
    }
}
