package hadithdb.pl;

import java.util.List;
import java.util.Objects;

import hadithdb.bll.IConfirmer;
import hadithdb.bll.NarratorBO;
import hadithdb.bll.ValidationException;
import hadithdb.dto.NarratorDTO;
import hadithdb.exception.DataAccessException;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.text.Font;

public class NarratorPanel extends BorderPane {

    private final NarratorBO bo;
    private final DataChangeModel dataChanges;
    private final Font arabicFont = UiFonts.pickArabicFont();

    private final TableView<NarratorDTO> table = FxUi.table();
    private final SearchTable<NarratorDTO> rows;
    private final TextField displayNameField = new TextField();
    private final TextField arabicNameField = new TextField();
    private final TextField urduNameField = new TextField();
    private final TextArea alternativeNamesArea = FxUi.area(2);
    private final TextArea notesArea = FxUi.area(2);
    private final Label errorLabel = FxUi.errorLabel();
    private final FormBar bar;
    private int editingId;

    public NarratorPanel(NarratorBO bo) {
        this(bo, new DataChangeModel());
    }

    public NarratorPanel(NarratorBO bo, DataChangeModel dataChanges) {
        this.bo = bo;
        this.dataChanges = Objects.requireNonNull(dataChanges);

        table.getColumns().add(FxUi.column(Messages.DISPLAY_NAME, NarratorDTO::getDisplayName));
        TableColumn<NarratorDTO, String> arabicColumn = FxUi.column(Messages.ARABIC_NAME, NarratorDTO::getArabicName);
        FxUi.makeRightToLeft(arabicColumn, arabicFont);
        table.getColumns().add(arabicColumn);
        table.setFixedCellSize(44);
        rows = new SearchTable<>(table, Messages.NARRATOR_EMPTY,
                n -> SearchTable.join(n.getDisplayName(), n.getArabicName(), n.getUrduName(),
                        n.getAlternativeNames()));
        table.getSelectionModel().selectedItemProperty().addListener((o, was, now) -> {
            if (now != null) {
                edit(now.getId());
            }
        });

        Font font = UiFonts.arabicCapable(UiFonts.URDU);
        arabicNameField.setFont(font);
        urduNameField.setFont(font);
        alternativeNamesArea.setFont(font);
        notesArea.setFont(font);
        FxUi.rightToLeft(arabicNameField);
        FxUi.rightToLeft(urduNameField);

        bar = new FormBar("narrator", this::onSave, this::onDelete, this::clearForm)
            .texts(Messages.newHeading("narrator", "راوی"), Messages.addNew("narrator", "راوی"),
                Messages.SAVE_CHANGES, Messages.DELETE, Messages.CANCEL, Messages.EDITING);
        bar.cancelOnEscape(this);

        FxUi.adminPage(this, FxUi.pageHeader(Messages.NARRATORS, rows.field()), table, Messages.ADMIN_EDIT_HINT,
                bar.heading(), FxUi.hint(Messages.REQUIRED_NOTE), buildForm(), bar.bar());

        loadNarrators();
    }

    private void onSave() {
        errorLabel.setText(" ");
        NarratorDTO dto = new NarratorDTO(editingId, displayNameField.getText(),
                arabicNameField.getText(), urduNameField.getText(),
                alternativeNamesArea.getText(), notesArea.getText());
        int savedId;
        try {
            savedId = bo.saveNarrator(dto);
        } catch (ValidationException e) {
            showError(e);
            return;
        } catch (DataAccessException e) {
            ErrorHandler.showDatabase(this, e);
            return;
        }
        dataChanges.publish(DataChangeType.NARRATOR);
        loadNarrators();
        rows.reveal(n -> n.getId() == savedId);
        bar.saved();
    }

    private void onDelete() {
        IConfirmer confirmer = new FxConfirmer(this, bar.editingName());
        try {
            if (bo.deleteNarrator(editingId, confirmer)) {
                dataChanges.publish(DataChangeType.NARRATOR);
                loadNarrators();
                bar.deleted();
            }
        } catch (DataAccessException e) {
            ErrorHandler.showDatabase(this, e);
        }
    }

    private void edit(int id) {
        NarratorDTO dto;
        try {
            dto = bo.getNarrator(id);
        } catch (DataAccessException e) {
            ErrorHandler.showDatabase(this, e);
            return;
        }
        if (dto == null) {
            loadNarrators();
            return;
        }
        editingId = id;
        displayNameField.setText(dto.getDisplayName());
        arabicNameField.setText(dto.getArabicName());
        urduNameField.setText(dto.getUrduName());
        alternativeNamesArea.setText(dto.getAlternativeNames());
        notesArea.setText(dto.getNotes());
        errorLabel.setText(" ");
        bar.editMode(dto.getDisplayName());
    }

    private void loadNarrators() {
        List<NarratorDTO> narrators;
        try {
            narrators = bo.listNarrators();
        } catch (DataAccessException e) {
            ErrorHandler.showDatabase(this, e);
            return;
        }
        rows.setAll(narrators);
        clearForm();
    }

    private void showError(ValidationException e) {
        String field = ErrorHandler.showValidation(errorLabel, e);
        if ("Display name".equals(field)) {
            displayNameField.requestFocus();
        }
    }

    private void clearForm() {
        editingId = 0;
        table.getSelectionModel().clearSelection();
        displayNameField.setText("");
        arabicNameField.setText("");
        urduNameField.setText("");
        alternativeNamesArea.setText("");
        notesArea.setText("");
        errorLabel.setText(" ");
        bar.addMode();
    }

    private GridPane buildForm() {
        GridPane form = FxUi.form();
        FxUi.addRow(form, 0, Messages.DISPLAY_NAME + " *", displayNameField);
        form.add(errorLabel, 1, 1);
        FxUi.addRow(form, 2, Messages.ARABIC_NAME, arabicNameField);
        FxUi.addRow(form, 3, Messages.URDU_NAME, urduNameField);
        FxUi.addRow(form, 4, Messages.ALTERNATIVE_NAMES, alternativeNamesArea);
        FxUi.addRow(form, 5, Messages.NOTES, notesArea);
        return form;
    }
}
