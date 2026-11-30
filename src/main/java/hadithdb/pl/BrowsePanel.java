package hadithdb.pl;

import java.util.ArrayList;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.concurrent.Task;
import javafx.collections.ListChangeListener;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TitledPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import hadithdb.bll.BLLFacade;
import hadithdb.bll.ValidationException;
import hadithdb.dto.BrowseRow;
import hadithdb.dto.HadithFilterCriteria;
import hadithdb.dto.HadithSummaryDTO;
import hadithdb.exception.DataAccessException;
import hadithdb.exception.DomainException;
import hadithdb.exception.RecordNotFoundException;

/**
 * One read-only list screen, reused for collections, books, chapters and Hadith (UC-08).
 * It only draws what it is given: there is no form, no New, Save or Delete, and the table
 * cannot be edited. Rows are shown in the order they are given, never re-sorted by the table.
 * The search box only filters what is shown. If there are no rows, the empty-level message
 * is shown in the table area.
 * The controller supplies Back navigation for non-root lists.
 */
public class BrowsePanel extends BorderPane
{
    // English / Urdu labels, sources are compiled as UTF-8.
    private static final String OPEN = "Open / "
            + "کھولیں";
    private static final String OPEN_GLOSSARY = "Open Glossary / "
            + "لغت کھولیں";
    private static final String NUMBER = "Number / "
            + "نمبر";
    private static final String DETAILS = "Details / "
            + "تفصیل";

    private final TableView<BrowseRow> table = FxUi.table();
    private final SearchTable<BrowseRow> rows;
    private final Button openButton = new Button(OPEN);
    private final Button glossaryButton = new Button(OPEN_GLOSSARY);

    private final BooleanProperty filtering = new SimpleBooleanProperty(false);
    private final Consumer<Integer> onOpen;
    private final Consumer<Integer> onGlossary;
    private final String titleHeader;
    private final BLLFacade business;
    private final HadithFilterCriteria scope;
    private List<BrowseRow> baseRows;
    private HadithFilterPanel filters;
    private HadithFilterCriteria applied;
    private boolean appliedOriginalOrder = true;
    private Task<List<BrowseRow>> filterTask;
    private HadithFilterCriteria pendingCriteria;
    private boolean pendingOriginalOrder;
    private TitledPane filterSection;
    private int metadataCount;
    private boolean titleColumn;
    private boolean numberColumn;
    private boolean detailColumn;

    /**
     * @param heading      title of the screen, for example "Books"
     * @param titleHeader  header of the title column, for example "Title" or "Source reference"
     * @param items        what to show, in display order
     * @param emptyMessage shown in the table area when there are no rows
     * @param onOpen       called with the selected row id, or null when rows cannot be opened (Hadith list)
     * @param onGlossary   called with the selected row id, or null when the level has no glossary
     */
    public BrowsePanel(String heading, String titleHeader, List<BrowseRow> items, String emptyMessage,
            Consumer<Integer> onOpen, Consumer<Integer> onGlossary)
    {
        this(heading, titleHeader, items, emptyMessage, onOpen, onGlossary, null);
    }

    /** Only the Hadith level supplies a facade and receives the UC-10 controls. */
    public BrowsePanel(String heading, String titleHeader, List<BrowseRow> items, String emptyMessage,
            Consumer<Integer> onOpen, Consumer<Integer> onGlossary, BLLFacade business)
    {
        this(heading, titleHeader, items, emptyMessage, onOpen, onGlossary, business,
                HadithFilterCriteria.builder().build(), null, null);
    }

    BrowsePanel(String heading, String titleHeader, List<BrowseRow> items, String emptyMessage,
            Consumer<Integer> onOpen, Consumer<Integer> onGlossary, BLLFacade business,
            HadithFilterCriteria scope, String scopeAction, Runnable onScope)
    {
        this(heading, titleHeader, items, emptyMessage, onOpen, onGlossary, business,
                scope, scopeAction, onScope, new DataChangeModel());
    }

    BrowsePanel(String heading, String titleHeader, List<BrowseRow> items, String emptyMessage,
            Consumer<Integer> onOpen, Consumer<Integer> onGlossary, BLLFacade business,
            HadithFilterCriteria scope, String scopeAction, Runnable onScope, DataChangeModel dataChanges)
    {
        this.onOpen = onOpen;
        this.onGlossary = onGlossary;
        this.titleHeader = titleHeader;
        this.business = business;
        this.scope = scope;
        this.applied = scope;
        this.baseRows = List.copyOf(items);
        this.metadataCount = items.size();

        addColumns(titleHeader, items);
        rows = new SearchTable<>(table, emptyMessage,
                row -> SearchTable.join(row.getNumber(), row.getTitle(), row.getDetail()));
        rows.setAll(items);

        setPadding(FxUi.PAGE_PADDING);
        getStyleClass().add("page");
        Node header = FxUi.pageHeader(heading, rows.field());
        setTop(business == null ? header : new VBox(8, header, createFilters(dataChanges)));
        setCenter(table);
        BorderPane.setMargin(table, new Insets(10, 0, 10, 0));
        Node buttons = buildButtons(scopeAction, onScope);
        if (buttons != null)
        {
            setBottom(buttons);
        }
        wireActions();
        sceneProperty().addListener((observable, before, after) -> {
            if (before != null && after == null) cancelFilter();
        });
    }

    // ---------- UC-10 (Hadith lists only) ----------

    private TitledPane createFilters(DataChangeModel dataChanges)
    {
        filterSection = new TitledPane();
        filterSection.setId("browse-filters");
        table.setId("browse-hadith-results");
        filterSection.setExpanded(false);
        table.getItems().addListener((ListChangeListener<BrowseRow>) change -> updateFilterTitle());
        filters = new HadithFilterPanel(business, true, (criteria, originalOrder) ->
        {
            if (!filtering.get()) applyFilter(criteria, originalOrder, false);
        }, scope, dataChanges);
        filters.showResult(applied, metadataCount, appliedOriginalOrder);
        updateFilterTitle();
        ScrollPane scroll = new ScrollPane(filters);
        scroll.setFitToWidth(true);
        scroll.setPrefViewportHeight(240);
        scroll.setMaxHeight(260);
        filterSection.setContent(scroll);
        filterSection.disableProperty().bind(filtering);
        table.disableProperty().bind(filtering);
        rows.field().disableProperty().bind(filtering);
        FxUi.busyOverlay(this, table, filtering, Messages.FILTERING);
        return filterSection;
    }

    /** Update the authoritative rows, retaining the search text and applied criteria. */
    void replaceRows(List<BrowseRow> items)
    {
        baseRows = List.copyOf(items);
        addColumns(titleHeader, items);
        if (filters == null)
        {
            replaceDisplayedRows(baseRows);
            return;
        }
        refreshAppliedFilter();
    }

    void refreshAppliedFilter()
    {
        if (filters == null) return;
        HadithFilterCriteria criteria = filterTask == null ? applied : pendingCriteria;
        boolean original = filterTask == null ? appliedOriginalOrder : pendingOriginalOrder;
        cancelFilter();
        if (criteria.equals(scope) && original)
        {
            acceptRows(criteria, original, baseRows);
        }
        else
        {
            applyFilter(criteria, original, true);
        }
    }

    private void applyFilter(HadithFilterCriteria criteria, boolean originalOrder, boolean refreshing)
    {
        Map<Integer, BrowseRow> originals = new LinkedHashMap<>();
        List<HadithSummaryDTO> base = new ArrayList<>();
        for (BrowseRow row : baseRows)
        {
            originals.put(row.getId(), row);
            base.add(new HadithSummaryDTO(row.getId(), row.getNumber(), row.getTitle(), "",
                    row.getDetail(), "", null, ""));
        }
        List<HadithSummaryDTO> originalRows = List.copyOf(base);
        Task<List<BrowseRow>> task = new Task<List<BrowseRow>>()
        {
            @Override protected List<BrowseRow> call()
            {
                List<BrowseRow> matches = new ArrayList<>();
                for (HadithSummaryDTO summary : business.filter().filter(criteria, originalRows, originalOrder))
                {
                    BrowseRow row = originals.get(summary.getHadithId());
                    if (row != null) matches.add(row);
                }
                return matches;
            }
        };
        filterTask = task;
        pendingCriteria = criteria;
        pendingOriginalOrder = originalOrder;
        filtering.set(true);
        task.setOnSucceeded(event ->
        {
            if (filterTask != task) return;
            filterTask = null;
            acceptRows(criteria, originalOrder, task.getValue());
            filtering.set(false);
        });
        task.setOnFailed(event ->
        {
            if (filterTask != task) return;
            filterTask = null;
            filtering.set(false);
            Throwable failure = task.getException();
            if (failure instanceof ValidationException || failure instanceof RecordNotFoundException
                    || failure instanceof DataAccessException)
            {
                // Never leave deleted rows visible as if the live refresh had succeeded.
                // If a selected definition was deleted, keep the applied criteria visible
                // and require the reader to choose a valid filter or clear it.
                if (refreshing) acceptRows(criteria, originalOrder, List.of());
                filters.showError((DomainException) failure);
            }
            else
            {
                if (refreshing) acceptRows(criteria, originalOrder, List.of());
                ErrorHandler.showUnexpected(this, failure);
            }
        });
        task.setOnCancelled(event -> {
            if (filterTask == task)
            {
                filterTask = null;
                filtering.set(false);
            }
        });
        Thread worker = new Thread(task, "hadith-browse-filter");
        worker.setDaemon(true);
        worker.start();
    }

    private void cancelFilter()
    {
        Task<List<BrowseRow>> previous = filterTask;
        filterTask = null;
        if (previous != null) previous.cancel(true);
        filtering.set(false);
    }

    private void acceptRows(HadithFilterCriteria criteria, boolean originalOrder, List<BrowseRow> matches)
    {
        applied = criteria;
        appliedOriginalOrder = originalOrder;
        metadataCount = matches.size();
        replaceDisplayedRows(matches);
        filters.showResult(criteria, metadataCount, originalOrder);
        updateFilterTitle();
    }

    private void replaceDisplayedRows(List<BrowseRow> items)
    {
        BrowseRow selected = table.getSelectionModel().getSelectedItem();
        rows.setAll(items);
        table.getSelectionModel().clearSelection();
        if (selected != null)
            for (BrowseRow row : table.getItems())
                if (row.getId() == selected.getId())
                {
                    table.getSelectionModel().select(row);
                    break;
                }
    }

    private void updateFilterTitle()
    {
        if (filters != null)
            filterSection.setText(filterTitle(filters.activeFilterCount(applied), metadataCount, table.getItems().size()));
    }

    void showNotice(String message)
    {
        Label notice = new Label(message);
        notice.getStyleClass().add("notice-text");
        notice.setWrapText(true);
        notice.setMaxWidth(Double.MAX_VALUE);
        Node header = getTop();
        setTop(null);
        setTop(new VBox(8, header, notice));
    }

    private static String filterTitle(int activeCount, int count, int visible)
    {
        return "Filter and sort / فلٹر اور ترتیب — " + activeCount
                + " active / فعال | " + count + " results / نتائج"
                + (visible == count ? "" : " | " + visible + " shown / دکھائے گئے");
    }

    // ---------- table ----------

    private void addColumns(String titleHeader, List<BrowseRow> items)
    {
        boolean showNumber = false;
        boolean showDetail = false;
        for (BrowseRow row : items)
        {
            showNumber |= !row.getNumber().isEmpty();
            showDetail |= !row.getDetail().isEmpty();
        }

        if (showNumber && !numberColumn)
        {
            TableColumn<BrowseRow, String> number = FxUi.column(NUMBER, BrowseRow::getNumber);
            UiText.column(number);
            number.setMinWidth(130);
            number.setMaxWidth(170);
            table.getColumns().add(0, number);
            numberColumn = true;
        }
        if (!titleColumn)
        {
            TableColumn<BrowseRow, String> title = FxUi.column(titleHeader, BrowseRow::getTitle);
            UiText.column(title);
            table.getColumns().add(title);
            titleColumn = true;
        }
        if (showDetail && !detailColumn)
        {
            TableColumn<BrowseRow, String> detail = FxUi.column(DETAILS, BrowseRow::getDetail);
            UiText.column(detail);
            table.getColumns().add(detail);
            detailColumn = true;
        }
    }

    // ---------- buttons and actions ----------

    /** Open and Open Glossary only exist when the caller gave an action for them. */
    private Node buildButtons(String scopeAction, Runnable onScope)
    {
        List<Node> buttons = new ArrayList<>();
        if (onOpen != null)
        {
            FxUi.primary(openButton);
            FxUi.tip(openButton, "Open the selected row (Enter or double-click) / منتخب قطار کھولیں (Enter یا ڈبل کلک)");
            buttons.add(openButton);
        }
        if (onGlossary != null)
        {
            FxUi.secondary(glossaryButton);
            FxUi.tip(glossaryButton, "Show the glossary of the selected row / منتخب قطار کی لغت دیکھیں");
            buttons.add(glossaryButton);
        }
        if (onScope != null)
        {
            Button view = FxUi.secondary(new Button(scopeAction));
            view.setId("browse-view-hadith");
            view.setOnAction(event -> onScope.run());
            FxUi.tip(view, "List every Hadith at this level / اس درجے کی تمام احادیث دیکھیں");
            buttons.add(view);
        }
        if (buttons.isEmpty())
        {
            return null;
        }
        if (onOpen != null || onGlossary != null)
        {
            buttons.add(FxUi.selectionHint(table.getSelectionModel().selectedItemProperty().isNull()));
        }
        return FxUi.buttonRow(buttons.toArray(new Node[0]));
    }

    /** Keep Back immediately before Open, without changing the scope actions. */
    void setBackAction(Runnable action)
    {
        HBox buttons = (HBox) getBottom();
        if (buttons == null)
        {
            buttons = FxUi.buttonRow();
            setBottom(buttons);
        }
        buttons.getChildren().removeIf(node -> "browse-back".equals(node.getId()));
        if (action != null)
        {
            Button back = FxUi.backButton(action);
            back.setId("browse-back");
            buttons.getChildren().add(0, back);
        }
    }

    private void wireActions()
    {
        openButton.disableProperty().bind(filtering.or(table.getSelectionModel().selectedItemProperty().isNull()));
        glossaryButton.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
        openButton.setOnAction(e -> open());
        glossaryButton.setOnAction(e -> openGlossary());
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

    private void open()
    {
        if (filtering.get()) return;
        BrowseRow row = table.getSelectionModel().getSelectedItem();
        if (onOpen != null && row != null)
        {
            onOpen.accept(row.getId());
        }
    }

    private void openGlossary()
    {
        BrowseRow row = table.getSelectionModel().getSelectedItem();
        if (onGlossary != null && row != null)
        {
            onGlossary.accept(row.getId());
        }
    }
}