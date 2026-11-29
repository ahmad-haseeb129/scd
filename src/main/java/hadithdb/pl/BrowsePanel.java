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
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TitledPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import hadithdb.bll.BLLFacade;
import hadithdb.dto.BrowseRow;
import hadithdb.dto.HadithFilterCriteria;
import hadithdb.dto.HadithSummaryDTO;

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
    // English / Urdu labels, Urdu written with unicode escapes so the file does not depend on encoding.
    private static final String OPEN = "Open / "
            + "\u06A9\u06BE\u0648\u0644\u06CC\u06BA";
    private static final String OPEN_GLOSSARY = "Open Glossary / "
            + "\u0644\u063A\u062A \u06A9\u06BE\u0648\u0644\u06CC\u06BA";
    private static final String NUMBER = "Number / "
            + "\u0646\u0645\u0628\u0631";
    private static final String DETAILS = "Details / "
            + "\u062A\u0641\u0635\u06CC\u0644";

    private final TableView<BrowseRow> table = FxUi.table();
    private final SearchTable<BrowseRow> rows;
    private final Button openButton = new Button(OPEN);
    private final Button glossaryButton = new Button(OPEN_GLOSSARY);

    private final BooleanProperty filtering = new SimpleBooleanProperty(false);
    private final Consumer<Integer> onOpen;
    private final Consumer<Integer> onGlossary;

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
        this.onOpen = onOpen;
        this.onGlossary = onGlossary;

        addColumns(titleHeader, items);
        rows = new SearchTable<>(table, emptyMessage,
                row -> SearchTable.join(row.getNumber(), row.getTitle(), row.getDetail()));
        rows.setAll(items);

        setPadding(FxUi.PAGE_PADDING);
        Node header = FxUi.pageHeader(heading, rows.field());
        setTop(business == null ? header : new VBox(8, header, createFilters(business, items, scope)));
        setCenter(table);
        BorderPane.setMargin(table, new Insets(10, 0, 10, 0));
        Node buttons = buildButtons(scopeAction, onScope);
        if (buttons != null)
        {
            setBottom(buttons);
        }
        wireActions();
    }

    // ---------- UC-10 (Hadith lists only) ----------

    private TitledPane createFilters(BLLFacade business, List<BrowseRow> items, HadithFilterCriteria scope)
    {
        // Retain the unfiltered hierarchy list, not the currently displayed rows.
        Map<Integer, BrowseRow> originals = new LinkedHashMap<>();
        List<HadithSummaryDTO> base = new ArrayList<>();
        for (BrowseRow row : items)
        {
            originals.put(row.getId(), row);
            base.add(new HadithSummaryDTO(row.getId(), row.getNumber(), row.getTitle(), "",
                    row.getDetail(), "", null, ""));
        }
        List<HadithSummaryDTO> originalRows = List.copyOf(base);
        TitledPane section = new TitledPane();
        section.setId("browse-filters");
        table.setId("browse-hadith-results");
        section.setExpanded(false);
        int[] activeCount = {0};
        int[] metadataCount = {items.size()};
        table.getItems().addListener((ListChangeListener<BrowseRow>) change ->
                section.setText(filterTitle(activeCount[0], metadataCount[0], table.getItems().size())));
        HadithFilterPanel[] holder = new HadithFilterPanel[1];
        holder[0] = new HadithFilterPanel(business, true, (criteria, originalOrder) ->
        {
            if (filtering.get()) return;
            BrowseRow selected = table.getSelectionModel().getSelectedItem();
            filtering.set(true);
            Task<List<HadithSummaryDTO>> task = new Task<List<HadithSummaryDTO>>()
            {
                @Override
                protected List<HadithSummaryDTO> call()
                {
                    return business.filter().filter(criteria, originalRows, originalOrder);
                }
            };
            task.setOnSucceeded(event ->
            {
                List<BrowseRow> matches = new ArrayList<>();
                for (HadithSummaryDTO summary : task.getValue())
                {
                    BrowseRow row = originals.get(summary.getHadithId());
                    if (row != null) matches.add(row);
                }
                activeCount[0] = holder[0].activeFilterCount(criteria);
                metadataCount[0] = matches.size();
                rows.setAll(matches);
                if (selected != null && table.getItems().contains(selected))
                    table.getSelectionModel().select(selected);
                else table.getSelectionModel().clearSelection();
                holder[0].showResult(criteria, matches.size(), originalOrder);
                section.setText(filterTitle(activeCount[0], metadataCount[0], table.getItems().size()));
                filtering.set(false);
            });
            task.setOnFailed(event ->
            {
                filtering.set(false);
                holder[0].showError(task.getException());
            });
            task.setOnCancelled(event -> filtering.set(false));
            Thread worker = new Thread(task, "hadith-browse-filter");
            worker.setDaemon(true);
            worker.start();
        }, scope);
        HadithFilterPanel panel = holder[0];
        HadithFilterCriteria initial = scope;
        panel.showResult(initial, items.size());
        section.setText(filterTitle(0, items.size(), table.getItems().size()));
        ScrollPane scroll = new ScrollPane(panel);
        scroll.setFitToWidth(true);
        scroll.setPrefViewportHeight(240);
        scroll.setMaxHeight(260);
        section.setContent(scroll);
        section.disableProperty().bind(filtering);
        table.disableProperty().bind(filtering);
        rows.field().disableProperty().bind(filtering);
        return section;
    }

    private static String filterTitle(int activeCount, int count, int visible)
    {
        return "Filter and sort / فلٹر اور ترتیب — " + activeCount
                + " active | " + count + " results"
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

        if (showNumber)
        {
            TableColumn<BrowseRow, String> number = FxUi.column(NUMBER, BrowseRow::getNumber);
            UiText.column(number);
            number.setMinWidth(130);
            number.setMaxWidth(170);
            table.getColumns().add(number);
        }
        TableColumn<BrowseRow, String> title = FxUi.column(titleHeader, BrowseRow::getTitle);
        UiText.column(title);
        table.getColumns().add(title);
        if (showDetail)
        {
            TableColumn<BrowseRow, String> detail = FxUi.column(DETAILS, BrowseRow::getDetail);
            UiText.column(detail);
            table.getColumns().add(detail);
        }
    }

    // ---------- buttons and actions ----------

    /** Open and Open Glossary only exist when the caller gave an action for them. */
    private Node buildButtons(String scopeAction, Runnable onScope)
    {
        List<Node> buttons = new ArrayList<>();
        if (onOpen != null)
        {
            buttons.add(openButton);
        }
        if (onGlossary != null)
        {
            buttons.add(glossaryButton);
        }
        if (onScope != null)
        {
            Button view = new Button(scopeAction);
            view.setId("browse-view-hadith");
            view.setOnAction(event -> onScope.run());
            buttons.add(view);
        }
        if (buttons.isEmpty())
        {
            return null;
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
            Button back = new Button("Back / \u0648\u0627\u067E\u0633");
            back.setId("browse-back");
            back.setOnAction(event -> action.run());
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