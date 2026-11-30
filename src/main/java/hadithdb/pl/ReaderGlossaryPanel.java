package hadithdb.pl;

import java.util.List;

import javafx.geometry.Insets;
import javafx.scene.control.Label;
import javafx.scene.control.Button;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.VBox;

import hadithdb.dto.GlossaryEntryDTO;

/**
 * Read-only glossary screen for the reader (UC-08).
 * Shows the entries of one book or one chapter. Every row shows its own scope
 * (Book or Chapter), taken from the entry itself, so a book entry is never shown as a
 * chapter entry or the other way round. The Urdu explanation of the selected row is shown
 * in a read-only box under the table. There is no form and no New, Save or Delete.
 * If there are no entries, the empty message is shown in the table area.
 * Back returns to the parent browsing screen.
 */
public class ReaderGlossaryPanel extends BorderPane
{
    // English / Urdu labels, sources are compiled as UTF-8.
    private static final String SCOPE = "Scope / "
            + "دائرہ کار";
    private static final String ARABIC_TERM = "Arabic term / "
            + "عربی اصطلاح";
    private static final String URDU_MEANING = "Urdu meaning / "
            + "اردو معنی";
    private static final String URDU_EXPLANATION = "Urdu explanation / "
            + "اردو وضاحت";
    private static final String BOOK_SCOPE = "Book / "
            + "کتاب";
    private static final String CHAPTER_SCOPE = "Chapter / "
            + "باب";

    private final TableView<GlossaryEntryDTO> table = FxUi.table();
    private final SearchTable<GlossaryEntryDTO> rows;
    private final TextArea explanationArea = new TextArea();

    /**
     * @param heading      title of the screen, for example "Book glossary"
     * @param entries      the entries to show, in display order
     * @param emptyMessage shown in the table area when there are no entries
     */
    public ReaderGlossaryPanel(String heading, List<GlossaryEntryDTO> entries, String emptyMessage)
    {
        addColumns();
        rows = new SearchTable<>(table, emptyMessage, entry -> SearchTable.join(scopeOf(entry),
                entry.getArabicTerm(), entry.getUrduMeaning(), entry.getUrduExplanation()));
        rows.setAll(entries);
        table.getSelectionModel().selectedItemProperty().addListener((o, was, now) -> showExplanation(now));

        setPadding(FxUi.PAGE_PADDING);
        getStyleClass().add("page");
        setTop(FxUi.pageHeader(heading, rows.field()));
        setCenter(table);
        BorderPane.setMargin(table, new Insets(10, 0, 10, 0));
        VBox explanation = buildExplanationBox();
        explanation.visibleProperty().bind(javafx.beans.binding.Bindings.isNotEmpty(table.getItems()));
        explanation.managedProperty().bind(explanation.visibleProperty());
        setBottom(explanation);
    }

    void replaceEntries(List<GlossaryEntryDTO> entries)
    {
        GlossaryEntryDTO selected = table.getSelectionModel().getSelectedItem();
        rows.setAll(entries);
        table.getSelectionModel().clearSelection();
        if (selected != null)
            for (GlossaryEntryDTO entry : table.getItems())
                if (entry.getId() == selected.getId())
                {
                    table.getSelectionModel().select(entry);
                    break;
                }
    }

    void setBackAction(Runnable action)
    {
        if (action == null) return;
        Button back = FxUi.backButton(action);
        back.setId("browse-back");
        VBox bottom = new VBox(8);
        if (getBottom() != null)
        {
            javafx.scene.Node explanation = getBottom();
            setBottom(null);
            bottom.getChildren().add(explanation);
        }
        bottom.getChildren().add(FxUi.buttonRow(back));
        setBottom(bottom);
    }

    // ---------- table ----------

    private void addColumns()
    {
        TableColumn<GlossaryEntryDTO, String> scope = FxUi.column(SCOPE, ReaderGlossaryPanel::scopeOf);
        UiText.column(scope);
        scope.setMinWidth(150);
        scope.setMaxWidth(190);
        TableColumn<GlossaryEntryDTO, String> term = FxUi.column(ARABIC_TERM, GlossaryEntryDTO::getArabicTerm);
        UiText.column(term);
        TableColumn<GlossaryEntryDTO, String> meaning = FxUi.column(URDU_MEANING, GlossaryEntryDTO::getUrduMeaning);
        UiText.column(meaning);
        table.getColumns().add(scope);
        table.getColumns().add(term);
        table.getColumns().add(meaning);
    }

    /** The original scope of the entry: a book entry stays a book entry. */
    private static String scopeOf(GlossaryEntryDTO entry)
    {
        return entry.getBookId() > 0 ? BOOK_SCOPE : CHAPTER_SCOPE;
    }

    // ---------- explanation box ----------

    private VBox buildExplanationBox()
    {
        UiText.field(explanationArea);
        explanationArea.setFont(UiFonts.arabicCapable(UiFonts.URDU));
        explanationArea.setEditable(false);
        explanationArea.setWrapText(true);
        explanationArea.setPrefRowCount(4);
        // the explanation is commentary, so it looks different from the term and meaning
        explanationArea.getStyleClass().add("commentary-editor");
        Label caption = new Label(URDU_EXPLANATION);
        caption.getStyleClass().add("field-label");
        caption.setLabelFor(explanationArea);
        explanationArea.setAccessibleText(URDU_EXPLANATION);
        return new VBox(4, caption, explanationArea);
    }

    private void showExplanation(GlossaryEntryDTO entry)
    {
        String explanation = entry == null ? null : entry.getUrduExplanation();
        explanationArea.setText(explanation == null ? "" : explanation);
    }
}