package hadithdb.pl;

import java.util.List;

import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.text.Font;

import hadithdb.bll.GlossaryBO;
import hadithdb.bll.IConfirmer;
import hadithdb.bll.ValidationException;
import hadithdb.dto.GlossaryEntryDTO;
import hadithdb.exception.DataAccessException;
import hadithdb.exception.RecordNotFoundException;

public class GlossaryPanel extends BorderPane
{
    private final GlossaryBO bo;
    private final int bookId;
    private final int chapterId;

    private final TableView<GlossaryEntryDTO> table = FxUi.table();
    private final SearchTable<GlossaryEntryDTO> rows;
    private final TextField termField = new TextField();
    private final TextArea meaningArea = FxUi.area(2);
    private final TextArea explanationArea = FxUi.area(3);
    private final Label errorLabel = FxUi.errorLabel();
    private final FormBar bar;
    private int editingId;

    private final Font glossaryFont = UiFonts.pickArabicFont();

    private final DataChangeModel dataChanges;

    public GlossaryPanel(GlossaryBO bo, int bookId, int chapterId)
    {
        this(bo, bookId, chapterId, new DataChangeModel());
    }

    public GlossaryPanel(GlossaryBO bo, int bookId, int chapterId, DataChangeModel dataChanges)
    {
        this.dataChanges = java.util.Objects.requireNonNull(dataChanges);
        this.bo = bo;
        this.bookId = bookId;
        this.chapterId = chapterId;

        TableColumn<GlossaryEntryDTO, String> termColumn = FxUi.column(Messages.ARABIC_TERM, GlossaryEntryDTO::getArabicTerm);
        TableColumn<GlossaryEntryDTO, String> meaningColumn = FxUi.column(Messages.URDU_MEANING, GlossaryEntryDTO::getUrduMeaning);
        Font tableFont = UiFonts.arabicCapable(UiFonts.TABLE_RTL);
        FxUi.makeRightToLeft(termColumn, tableFont);
        FxUi.makeRightToLeft(meaningColumn, tableFont);
        table.getColumns().add(termColumn);
        table.getColumns().add(meaningColumn);
        table.setFixedCellSize(44);
        rows = new SearchTable<>(table, Messages.GLOSSARY_EMPTY,
                g -> SearchTable.join(g.getArabicTerm(), g.getUrduMeaning()));
        table.getSelectionModel().selectedItemProperty().addListener((o, was, now) ->
        {
            if (now != null)
            {
                edit(now.getId());
            }
        });

        Font f = UiFonts.arabicCapable(UiFonts.URDU);
        termField.setFont(f);
        meaningArea.setFont(f);
        explanationArea.setFont(f);
        FxUi.rightToLeft(termField);
        FxUi.rightToLeft(meaningArea);
        FxUi.rightToLeft(explanationArea);
        explanationArea.getStyleClass().add("commentary-editor");

        bar = new FormBar("glossary entry", this::onSave, this::onDelete, this::clearForm)
            .texts(Messages.newHeading("glossary entry", "لغت کا اندراج"), Messages.addNew("entry", "اندراج"),
                Messages.SAVE_CHANGES, Messages.DELETE, Messages.CANCEL, Messages.EDITING);
        bar.cancelOnEscape(this);

        FxUi.adminPage(this, FxUi.pageHeader(bookId != 0 ? Messages.BOOK_GLOSSARY : Messages.CHAPTER_GLOSSARY,
                rows.field()), table, Messages.ADMIN_EDIT_HINT,
                bar.heading(), FxUi.hint(Messages.REQUIRED_NOTE), buildForm(), bar.bar());

        loadEntries();
    }

    private void onSave()
    {
        errorLabel.setText(" ");
        GlossaryEntryDTO dto = new GlossaryEntryDTO(editingId, bookId, chapterId,
                termField.getText(), meaningArea.getText(), explanationArea.getText());
        int savedId;
        try
        {
            savedId = bo.saveEntry(dto);
        }
        catch (ValidationException e)
        {
            showError(e);
            return;
        }
        catch (RecordNotFoundException e)
        {
            // the entry, book or chapter was deleted meanwhile: say so and show what is left
            ErrorHandler.showNotFound(this, e);
            reload();
            return;
        }
        catch (DataAccessException e)
        {
            ErrorHandler.showDatabase(this, e);
            return;
        }
        dataChanges.publish(DataChangeType.GLOSSARY);
        loadEntries();
        rows.reveal(g -> g.getId() == savedId);
        bar.saved();
    }

    private void onDelete()
    {
        IConfirmer confirmer = new FxConfirmer(this, bar.editingName());
        try
        {
            if (bo.deleteEntry(editingId, confirmer))
            {
                dataChanges.publish(DataChangeType.GLOSSARY);
                loadEntries();
                bar.deleted();
            }
        }
        catch (RecordNotFoundException e)
        {
            ErrorHandler.showNotFound(this, e);
            reload();
        }
        catch (DataAccessException e)
        {
            ErrorHandler.showDatabase(this, e);
        }
    }

    private void edit(int id)
    {
        GlossaryEntryDTO dto = bo.getEntry(id);
        if (dto == null)
        {
            loadEntries();
            return;
        }
        editingId = id;
        termField.setText(dto.getArabicTerm());
        meaningArea.setText(dto.getUrduMeaning());
        explanationArea.setText(dto.getUrduExplanation());
        errorLabel.setText(" ");
        bar.editMode(dto.getArabicTerm());
    }

    /** Refreshes the list after a not-found error. A database failure here is reported, not thrown. */
    private void reload()
    {
        try
        {
            loadEntries();
        }
        catch (DataAccessException e)
        {
            ErrorHandler.showDatabase(this, e);
        }
    }

    private void loadEntries()
    {
        List<GlossaryEntryDTO> entries = bookId != 0
                ? bo.listBookEntries(bookId)
                : bo.listChapterEntries(chapterId);
        rows.setAll(entries);
        clearForm();
    }

    private void showError(ValidationException e)
    {
        errorLabel.setText(e.getMessage());
        if ("Arabic term".equals(e.getField()))
        {
            termField.requestFocus();
        }
        else if ("Urdu meaning".equals(e.getField()))
        {
            meaningArea.requestFocus();
        }
    }

    private void clearForm()
    {
        editingId = 0;
        table.getSelectionModel().clearSelection();
        termField.setText("");
        meaningArea.setText("");
        explanationArea.setText("");
        errorLabel.setText(" ");
        bar.addMode();
    }

    private GridPane buildForm()
    {
        GridPane form = FxUi.form();
        FxUi.addRow(form, 0, Messages.ARABIC_TERM + " *", termField);
        FxUi.addRow(form, 1, Messages.URDU_MEANING + " *", meaningArea);
        form.add(errorLabel, 1, 2);
        FxUi.addRow(form, 3, Messages.URDU_EXPLANATION, explanationArea);
        return form;
    }
}