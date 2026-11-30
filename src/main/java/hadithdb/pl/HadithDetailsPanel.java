package hadithdb.pl;

import java.util.List;
import java.util.function.Consumer;

import hadithdb.bll.DetailTranslation;
import hadithdb.bll.TranslationDirection;
import hadithdb.dto.HadithDTO;
import hadithdb.dto.HadithDetailsDTO;
import hadithdb.dto.TranslationDTO;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.geometry.Insets;
import javafx.geometry.NodeOrientation;
import javafx.geometry.Pos;
import javafx.geometry.VPos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/**
 * Complete details of one Hadith (UC-11), in clear sections: reference, Arabic, translation,
 * narrators, topics, grades and the administrator's notes, which are boxed apart (FR-DV-07).
 */
public class HadithDetailsPanel extends BorderPane {
    private final VBox body = new VBox(16);
    private final VBox translationBody = new VBox(8);
    private final BooleanProperty loading = new SimpleBooleanProperty(true);

    public HadithDetailsPanel(Runnable onBack) {
        setPadding(FxUi.PAGE_PADDING);
        getStyleClass().add("page");
        Button back = FxUi.backButton(onBack);
        back.setId("details-back");
        HBox header = FxUi.pageHeader(Messages.HADITH_DETAILS, back);
        BorderPane.setMargin(header, new Insets(0, 0, 12, 0));
        setTop(header);
        ScrollPane scroll = FxUi.scroll(body);
        body.setPadding(new Insets(0, 4, 12, 0));
        setCenter(scroll);
        FxUi.busyOverlay(this, scroll, loading, "Loading Hadith… / حدیث لوڈ ہو رہی ہے…");
        message("Loading Hadith / حدیث لوڈ ہو رہی ہے");
        loading.set(true);
    }

    /** Shows the loading veil while the details are read in the background. */
    void setLoading(boolean value) {
        loading.set(value);
    }

    void message(String message) {
        loading.set(false);
        Label text = text(message);
        text.getStyleClass().add("notice-text");
        body.getChildren().setAll(text);
    }

    void display(HadithDetailsDTO details, String preferred, Consumer<String> remember) {
        loading.set(false);
        body.getChildren().clear();
        HadithDTO hadith = details.getHadith();

        GridPane reference = grid();
        int row = 0;
        row = row(reference, row, "Collection / مجموعہ", details.getCollection());
        row = row(reference, row, "Book / کتاب", details.getBook());
        row = row(reference, row, "Chapter / باب", details.getChapter());
        row = row(reference, row, "Hadith number / حدیث نمبر", hadith.getHadithNumber());
        row(reference, row, "Source reference / ماخذ", hadith.getSourceReference());
        body.getChildren().add(FxUi.card(FxUi.sectionTitle(Messages.DETAILS_REFERENCE), reference));

        VBox arabic = FxUi.card(FxUi.sectionTitle(Messages.DETAILS_ARABIC));
        arabic(arabic, "Arabic text / عربی متن", hadith.getArabicText());
        arabic(arabic, "Isnad / سند", hadith.getIsnad());
        arabic(arabic, "Matn / متن", hadith.getMatn());
        if (arabic.getChildren().size() > 1) {
            body.getChildren().add(arabic);
        }

        languages(details.getTranslations(), preferred, remember);

        List<String> narrators = details.getNarrators();
        if (!narrators.isEmpty()) {
            VBox list = new VBox(6);
            for (int i = 0; i < narrators.size(); i++) {
                Label number = new Label((i + 1) + ".");
                number.getStyleClass().add("hint");
                number.setMinWidth(Region.USE_PREF_SIZE);
                HBox entry = new HBox(8, number, text(narrators.get(i)));
                entry.setAlignment(Pos.TOP_LEFT);
                list.getChildren().add(entry);
            }
            body.getChildren().add(FxUi.card(FxUi.sectionTitle(Messages.DETAILS_NARRATORS), list));
        }

        List<String> topics = details.getTopics();
        if (!topics.isEmpty()) {
            FlowPane chips = new FlowPane(8, 8);
            for (String topic : topics) {
                Label chip = new Label(topic);
                chip.getStyleClass().add("chip");
                chip.setNodeOrientation(UiText.direction(topic));
                chips.getChildren().add(chip);
            }
            body.getChildren().add(FxUi.card(FxUi.sectionTitle(Messages.DETAILS_TOPICS), chips));
        }

        if (!details.getGrades().isEmpty()) {
            VBox grades = FxUi.card(FxUi.sectionTitle(Messages.DETAILS_GRADES));
            for (HadithDetailsDTO.Grade grade : details.getGrades()) {
                GridPane entry = grid();
                int line = 0;
                line = row(entry, line, "Recorded grade / درجہ", grade.getLabel());
                line = row(entry, line, "Grading authority / حکم کا ماخذ", grade.getAuthority());
                row(entry, line, "Citation / حوالہ", grade.getCitation());
                grades.getChildren().add(entry);
            }
            body.getChildren().add(grades);
        }

        if (present(hadith.getNotes())) {
            Label title = new Label(Messages.NOTES + " — administrator's notes, not part of the source"
                    + " / منتظم کے حواشی، ماخذ کا حصہ نہیں");
            title.getStyleClass().add("notes-title");
            title.setWrapText(true);
            VBox notes = new VBox(6, title, text(hadith.getNotes()));
            notes.getStyleClass().add("notes-box");
            body.getChildren().add(notes);
        }
    }

    private void languages(List<TranslationDTO> translations, String preferred, Consumer<String> remember) {
        VBox section = FxUi.card(FxUi.sectionTitle("Translation / ترجمہ"));
        body.getChildren().add(section);
        if (translations.isEmpty()) {
            section.getChildren().add(text("No translation available / کوئی ترجمہ دستیاب نہیں"));
            return;
        }
        DetailTranslation selection = new DetailTranslation(translations, preferred, remember);
        ComboBox<String> languages = new ComboBox<>();
        languages.setId("details-language");
        languages.setAccessibleText("Translation language / ترجمے کی زبان");
        FxUi.tip(languages, "Choose the translation language / ترجمے کی زبان منتخب کریں");
        for (TranslationDTO translation : translations) {
            languages.getItems().add(translation.getLanguage());
        }
        languages.setValue(selection.selected().getLanguage());
        renderTranslation(selection);
        languages.setOnAction(event -> {
            selection.choose(languages.getValue());
            renderTranslation(selection);
        });
        Label caption = new Label("Translation language / ترجمے کی زبان");
        caption.getStyleClass().add("field-label");
        caption.setLabelFor(languages);
        HBox picker = new HBox(10, caption, languages);
        picker.setAlignment(Pos.CENTER_LEFT);
        section.getChildren().addAll(picker, translationBody);
    }

    private void renderTranslation(DetailTranslation selection) {
        translationBody.getChildren().clear();
        TranslationDTO selected = selection.selected();
        String caption = "Displayed language / موجودہ زبان";
        if (selection.isFallback()) {
            caption = "Preferred language unavailable. Displaying / ترجیحی زبان دستیاب نہیں، موجودہ زبان";
        }
        field(translationBody, caption, selected.getLanguage(), selection.isFallback());
        Label translated = text(selected.getTranslatedText());
        translated.setId("details-translation");
        NodeOrientation direction = translationDirection(selected);
        translated.setNodeOrientation(direction);
        boolean rtl = direction == NodeOrientation.RIGHT_TO_LEFT;
        translated.setFont(UiFonts.arabicCapable(rtl ? UiFonts.URDU : UiFonts.BODY));
        translated.getStyleClass().remove("body-text");
        translated.getStyleClass().add(rtl ? "urdu-text" : "body-text");
        translationBody.getChildren().add(translated);
        field(translationBody, "Translator or source / مترجم یا ماخذ", selected.getTranslator(), false);
    }

    private NodeOrientation translationDirection(TranslationDTO translation) {
        Boolean rtl = TranslationDirection.forLanguage(translation.getLanguage());
        if (rtl == null) {
            return UiText.direction(translation.getTranslatedText());
        }
        return rtl ? NodeOrientation.RIGHT_TO_LEFT : NodeOrientation.LEFT_TO_RIGHT;
    }

    private void arabic(VBox section, String caption, String value) {
        if (present(value)) {
            Label content = text(value);
            content.setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);
            content.setFont(UiFonts.arabicCapable(UiFonts.ARABIC));
            content.getStyleClass().remove("body-text");
            content.getStyleClass().add("arabic-text");
            VBox block = new VBox(content);
            block.getStyleClass().add("arabic-block");
            section.getChildren().addAll(heading(caption), block);
        }
    }

    private void field(VBox box, String caption, String value, boolean warning) {
        if (present(value)) {
            Label heading = heading(caption);
            if (warning) {
                heading.getStyleClass().add("warning-text");
            }
            box.getChildren().addAll(heading, text(value));
        }
    }

    private static GridPane grid() {
        GridPane grid = new GridPane();
        grid.setHgap(16);
        grid.setVgap(8);
        ColumnConstraints captions = new ColumnConstraints();
        captions.setMinWidth(Region.USE_PREF_SIZE);
        ColumnConstraints values = new ColumnConstraints();
        values.setHgrow(Priority.ALWAYS);
        values.setFillWidth(true);
        grid.getColumnConstraints().addAll(captions, values);
        return grid;
    }

    /** Adds "caption  value" when the value is present; returns the next free row. */
    private int row(GridPane grid, int row, String caption, String value) {
        if (!present(value)) {
            return row;
        }
        Label name = heading(caption);
        GridPane.setValignment(name, VPos.TOP);
        Node shown = text(value);
        grid.add(name, 0, row);
        grid.add(shown, 1, row);
        return row + 1;
    }

    private static boolean present(String value) {
        return value != null && !value.isBlank();
    }

    private Label heading(String value) {
        Label label = new Label(value);
        label.setWrapText(true);
        label.getStyleClass().add("field-label");
        return label;
    }

    private Label text(String value) {
        Label label = new Label(value);
        label.setWrapText(true);
        label.setMaxWidth(Double.MAX_VALUE);
        label.setFont(UiFonts.arabicCapable(UiFonts.BODY));
        label.getStyleClass().add("body-text");
        label.setNodeOrientation(UiText.direction(value));
        return label;
    }
}
