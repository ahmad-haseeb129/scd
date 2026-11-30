package hadithdb.pl;

import java.util.List;
import java.util.Objects;

import hadithdb.bll.BookBO;
import hadithdb.bll.IConfirmer;
import hadithdb.bll.ValidationException;
import hadithdb.dto.BookDTO;
import hadithdb.exception.DataAccessException;
import hadithdb.exception.RecordNotFoundException;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;

public class BookPanel extends BorderPane {

    private final BookBO bo;
    private final DataChangeModel dataChanges;
    private final MainWindow window;
    private final int collectionId;

    private final TableView<BookDTO> table = FxUi.table();
    private final SearchTable<BookDTO> rows;
    private final TextField numberField = new TextField();
    private final TextField titleField = new TextField();
    private final TextArea descriptionArea = new TextArea();
    private final Label errorLabel = FxUi.errorLabel();
    private final FormBar bar;
    private int editingId;

    public BookPanel(BookBO bo, MainWindow window, int collectionId) {
        this(bo, window, collectionId, new DataChangeModel());
    }

    public BookPanel(BookBO bo, MainWindow window, int collectionId, DataChangeModel dataChanges) {
        this.bo = bo;
        this.dataChanges = Objects.requireNonNull(dataChanges);
        this.window = window;
        this.collectionId = collectionId;

        table.getColumns().add(FxUi.column(Messages.NUMBER, (BookDTO b) -> String.valueOf(b.getBookNumber())));
        TableColumn<BookDTO, String> titleColumn = FxUi.column(Messages.TITLE, BookDTO::getTitle);
        UiText.column(titleColumn);
        table.getColumns().add(titleColumn);
        rows = new SearchTable<>(table, Messages.BOOK_EMPTY,
                b -> SearchTable.join(b.getBookNumber(), b.getTitle()));
        table.getSelectionModel().selectedItemProperty().addListener((o, was, now) -> {
            if (now != null) {
                edit(now.getId());
            }
        });
        table.setOnMouseClicked(e -> {
            if (e.getClickCount() == 2 && editingId != 0) {
                window.showChapters(editingId);
            }
        });

        UiText.field(titleField);
        descriptionArea.setPrefRowCount(4);
        UiText.description(descriptionArea);

        bar = new FormBar("book", this::onSave, this::onDelete, this::clearForm)
            .texts(Messages.newHeading("book", "کتاب"), Messages.addNew("book", "کتاب"),
                Messages.SAVE_CHANGES, Messages.DELETE, Messages.CANCEL, Messages.EDITING);
        Button openChapters = FxUi.secondary(new Button(Messages.OPEN_CHAPTERS));
        Button openGlossary = FxUi.secondary(new Button(Messages.OPEN_GLOSSARY));
        openChapters.setOnAction(e -> window.showChapters(editingId));
        openGlossary.setOnAction(e -> window.showBookGlossary(editingId));
        bar.extras(openChapters, openGlossary);
        bar.cancelOnEscape(this);

        FxUi.adminPage(this, FxUi.pageHeader(Messages.BOOKS, rows.field()), table, Messages.ADMIN_HINT,
                bar.heading(), FxUi.hint(Messages.REQUIRED_NOTE), buildForm(), bar.bar());

        loadBooks();
    }

    private void onSave() {
        errorLabel.setText(" ");
        int number;
        try {
            number = Integer.parseInt(numberField.getText().trim());
        } catch (NumberFormatException e) {
            errorLabel.setText(Messages.WHOLE_NUMBER_BOOK);
            numberField.requestFocus();
            return;
        }
        BookDTO dto = new BookDTO(editingId, collectionId, number, titleField.getText(), descriptionArea.getText());
        int savedId;
        try {
            savedId = bo.saveBook(dto);
        } catch (ValidationException e) {
            showError(e);
            return;
        } catch (RecordNotFoundException e) {
            ErrorHandler.showNotFound(this, e);
            return;
        } catch (DataAccessException e) {
            ErrorHandler.showDatabase(this, e);
            return;
        }
        dataChanges.publish(DataChangeType.BOOK);
        loadBooks();
        rows.reveal(b -> b.getId() == savedId);
        bar.saved();
    }

    private void onDelete() {
        IConfirmer confirmer = new FxConfirmer(this, bar.editingName());
        try {
            if (bo.deleteBook(editingId, confirmer)) {
                dataChanges.publish(DataChangeType.BOOK);
                loadBooks();
                bar.deleted();
            }
        } catch (RecordNotFoundException e) {
            ErrorHandler.showNotFound(this, e);
        } catch (DataAccessException e) {
            ErrorHandler.showDatabase(this, e);
        }
    }

    private void edit(int id) {
        BookDTO dto;
        try {
            dto = bo.getBook(id);
        } catch (DataAccessException e) {
            ErrorHandler.showDatabase(this, e);
            return;
        }
        if (dto == null) {
            loadBooks();
            return;
        }
        editingId = id;
        numberField.setText(String.valueOf(dto.getBookNumber()));
        titleField.setText(dto.getTitle());
        descriptionArea.setText(dto.getDescription());
        errorLabel.setText(" ");
        bar.editMode(Messages.numbered("Book", "کتاب", dto.getBookNumber(), dto.getTitle()));
    }

    private void loadBooks() {
        List<BookDTO> records;
        try {
            records = bo.listBooks(collectionId);
        } catch (DataAccessException e) {
            ErrorHandler.showDatabase(this, e);
            return;
        }
        rows.setAll(records);
        clearForm();
    }

    private void showError(ValidationException e) {
        errorLabel.setText(e.getMessage());
        if ("BookNumber".equals(e.getField())) {
            numberField.requestFocus();
        } else if ("Title".equals(e.getField())) {
            titleField.requestFocus();
        } else if ("Description".equals(e.getField())) {
            descriptionArea.requestFocus();
        }
    }

    private void clearForm() {
        editingId = 0;
        table.getSelectionModel().clearSelection();
        numberField.setText("");
        titleField.setText("");
        descriptionArea.setText("");
        errorLabel.setText(" ");
        bar.addMode();
    }

    private GridPane buildForm() {
        GridPane form = FxUi.form();
        FxUi.addRow(form, 0, Messages.NUMBER + " *", numberField);
        FxUi.addRow(form, 1, Messages.TITLE + " *", titleField);
        form.add(errorLabel, 1, 2);
        FxUi.addRow(form, 3, Messages.DESCRIPTION, descriptionArea);
        return form;
    }
}
