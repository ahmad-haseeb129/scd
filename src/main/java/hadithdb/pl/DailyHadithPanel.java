package hadithdb.pl;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;
import java.util.function.IntConsumer;
import java.util.stream.Collectors;

import javafx.beans.value.ChangeListener;
import javafx.geometry.Insets;
import javafx.geometry.NodeOrientation;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import hadithdb.bll.TranslationDirection;
import hadithdb.dto.HadithDTO;
import hadithdb.dto.TranslationDTO;

public class DailyHadithPanel extends BorderPane
{
    public static final String HEADING = "Hadith of the Day / آج کی حدیث";

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd-MM-uuuu");

    private final DailyHadithModel model;
    private final IntConsumer onOpenDetails;
    private final ChangeListener<DailyHadithModel.State> observer =
        (source, before, now) -> render(now);

    private final Label date = textLabel("daily-date");
    private final Label message = textLabel("daily-message");
    private final ProgressIndicator progress = new ProgressIndicator();
    private final Label arabic = textLabel("daily-arabic");
    private final Label reference = textLabel("daily-reference");
    private final ComboBox<String> languages = new ComboBox<>();
    private final Label translation = textLabel("daily-translation");
    private final Label displayedLanguage = textLabel("daily-displayed-language");
    private final Label translator = textLabel("daily-translator");
    private final Label fallback = textLabel("daily-fallback");
    private final Button details = new Button("View Complete Details / مکمل تفصیل دیکھیں");
    private final VBox record;
    private boolean rendering;
    private boolean disposed;

    public DailyHadithPanel(DailyHadithModel model, IntConsumer onOpenDetails)
    {
        this.model = Objects.requireNonNull(model);
        this.onOpenDetails = Objects.requireNonNull(onOpenDetails);

        setId("daily-panel");
        setPadding(FxUi.PAGE_PADDING);
        getStyleClass().add("page");

        Label title = FxUi.pageTitle(HEADING);
        BorderPane.setMargin(title, new Insets(0, 0, 10, 0));
        setTop(title);

        date.getStyleClass().add("hint");
        date.setFont(UiFonts.arabicCapable(UiFonts.UI));
        arabic.setFont(UiFonts.arabicCapable(UiFonts.ARABIC));
        arabic.getStyleClass().add("arabic-text");
        arabic.setNodeOrientation(NodeOrientation.RIGHT_TO_LEFT);
        arabic.setAlignment(Pos.CENTER_LEFT);
        translation.setFont(UiFonts.arabicCapable(UiFonts.URDU));
        translation.setPadding(new Insets(4, 0, 4, 0));
        displayedLanguage.getStyleClass().add("hint");
        translator.getStyleClass().add("hint");
        fallback.getStyleClass().add("warning-text");

        languages.setId("daily-languages");
        languages.setPromptText("Language / زبان");
        languages.setPrefWidth(260);
        languages.setMaxWidth(320);
        languages.setMinWidth(0);
        languages.setCellFactory(list -> languageCell());
        languages.setButtonCell(languageCell());

        details.setId("daily-details");
        FxUi.primary(details);
        FxUi.tip(details, "Open the full record: narrators, topics, grades and notes"
            + " / مکمل ریکارڈ: راوی، موضوعات، درجات اور حواشی");
        details.setWrapText(true);
        details.setMinWidth(0);
        HBox actions = new HBox(details);
        actions.setAlignment(Pos.CENTER_RIGHT);
        actions.setPadding(new Insets(4, 0, 0, 0));

        progress.setId("daily-progress");
        progress.setMaxSize(32, 32);

        VBox arabicBlock = new VBox(arabic);
        arabicBlock.getStyleClass().add("arabic-block");
        Label languageCaption = textLabelWithValue("Translation language / ترجمے کی زبان");
        languageCaption.getStyleClass().add("field-label");
        languageCaption.setLabelFor(languages);
        languages.setAccessibleText("Translation language / ترجمے کی زبان");
        VBox original = new VBox(8,
            heading("Arabic text / عربی متن"), arabicBlock,
            heading("Source reference / حوالہ"), reference);
        VBox translationSection = new VBox(8,
            heading("Translation / ترجمہ"),
            languageCaption,
            languages, displayedLanguage, fallback, translation, translator);

        record = new VBox(16, original, new Separator(),
            translationSection, new Separator(), actions);
        VBox body = new VBox(14, date, new Separator(), progress, message, record);
        body.getStyleClass().add("card");
        body.setPadding(new Insets(22));
        ScrollPane scroll = new ScrollPane(body);
        scroll.getStyleClass().add("transparent-scroll");
        scroll.setFitToWidth(true);
        scroll.setFitToHeight(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        setCenter(scroll);

        languages.valueProperty().addListener((source, before, now) ->
        {
            if (!rendering && !disposed && model.getState().hasHadith() && now != null)
            {
                model.selectLanguage(now);
            }
        });
        details.setOnAction(event ->
        {
            if (!disposed && model.getState().hasHadith())
            {
                onOpenDetails.accept(model.getState().getSelectedHadith().getId());
            }
        });

        model.stateProperty().addListener(observer);
        render(model.getState());
    }

    /** Stop observing when navigation removes this view. */
    public void dispose()
    {
        if (!disposed)
        {
            disposed = true;
            model.stateProperty().removeListener(observer);
            details.setDisable(true);
            languages.setDisable(true);
        }
    }

    private void render(DailyHadithModel.State state)
    {
        rendering = true;
        try
        {
            date.setText("Date / تاریخ: " + state.getSelectionDate().format(DATE_FORMAT));
            boolean ready = state.hasHadith();
            visible(record, ready);
            visible(progress, state.isLoading());
            languages.setDisable(!ready);
            details.setDisable(!ready);
            String notice;
            switch (state.getStatus())
            {
                case IDLE:
                    notice = "Waiting to load / لوڈ ہونے کا انتظار";
                    break;
                case LOADING:
                    notice = "Loading Hadith of the Day… / آج کی حدیث لوڈ ہو رہی ہے۔";
                    break;
                case READY:
                    notice = "";
                    break;
                default:
                    notice = state.getMessage();
                    break;
            }
            message.setText(notice);
            visible(message, !notice.isEmpty());
            if (ready)
            {
                showRecord(state);
            }
            else
            {
                arabic.setText("");
                reference.setText("");
                languages.getItems().clear();
                languages.setValue(null);
                translation.setText("");
                displayedLanguage.setText("");
                translator.setText("");
                fallback.setText("");
                visible(translator, false);
                visible(fallback, false);
            }
        }
        finally
        {
            rendering = false;
        }
    }

    private void showRecord(DailyHadithModel.State state)
    {
        HadithDTO hadith = state.getSelectedHadith();
        TranslationDTO selected = state.getSelectedTranslation();
        arabic.setText(hadith.getArabicText());
        setDirectedText(reference, hadith.getSourceReference(),
            UiText.direction(hadith.getSourceReference()));

        List<String> available = state.getAvailableTranslations().stream()
            .map(TranslationDTO::getLanguage).collect(Collectors.toList());
        if (!languages.getItems().equals(available))
        {
            languages.getItems().setAll(available);
        }
        languages.setValue(selected.getLanguage());
        displayedLanguage.setText("Displayed language / موجودہ زبان: " + selected.getLanguage());
        NodeOrientation direction = translationDirection(selected);
        setDirectedText(translation, selected.getTranslatedText(), direction);
        boolean rtl = direction == NodeOrientation.RIGHT_TO_LEFT;
        translation.setFont(UiFonts.arabicCapable(rtl ? UiFonts.URDU : UiFonts.BODY));
        translation.getStyleClass().removeAll("urdu-text", "body-text");
        translation.getStyleClass().add(rtl ? "urdu-text" : "body-text");
        String attribution = selected.getTranslator();
        boolean hasTranslator = attribution != null && !attribution.isBlank();
        translator.setText(hasTranslator ? "Translator / مترجم: " + attribution : "");
        visible(translator, hasTranslator);
        fallback.setText(state.isFallbackTranslation()
            ? "Preferred language unavailable / پسندیدہ زبان دستیاب نہیں: "
                + state.getPreferredLanguage() + " → " + selected.getLanguage()
            : "");
        visible(fallback, state.isFallbackTranslation());
    }

    private static NodeOrientation translationDirection(TranslationDTO translation)
    {
        // Known language names and codes decide the direction; other languages use text bidi.
        Boolean rtl = TranslationDirection.forLanguage(translation.getLanguage());
        if (rtl == null)
        {
            return UiText.direction(translation.getTranslatedText());
        }
        return rtl ? NodeOrientation.RIGHT_TO_LEFT : NodeOrientation.LEFT_TO_RIGHT;
    }

    private static void setDirectedText(Label label, String text, NodeOrientation orientation)
    {
        label.setNodeOrientation(orientation);
        label.setAlignment(Pos.CENTER_LEFT);
        label.setText(text);
    }

    private static ListCell<String> languageCell()
    {
        return new ListCell<String>()
        {
            @Override
            protected void updateItem(String item, boolean empty)
            {
                super.updateItem(item, empty);
                setFont(UiFonts.arabicCapable(UiFonts.UI));
                setText(empty ? null : item);
                setGraphic(null);
            }
        };
    }

    private static Label textLabel(String id)
    {
        Label label = textLabelWithValue("");
        label.setId(id);
        return label;
    }

    private static Label textLabelWithValue(String text)
    {
        Label label = new Label(text);
        label.setWrapText(true);
        label.setMaxWidth(Double.MAX_VALUE);
        label.setMinWidth(0);
        label.setMinHeight(Region.USE_PREF_SIZE);
        label.setFont(UiFonts.arabicCapable(UiFonts.BODY));
        return label;
    }

    private static Label heading(String text)
    {
        Label label = textLabelWithValue(text);
        label.getStyleClass().add("section-title");
        return label;
    }

    private static void visible(Node node, boolean show)
    {
        node.setVisible(show);
        node.setManaged(show);
    }
}
