package hadithdb.pl;

import java.util.List;
import java.util.ArrayList;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.ToIntFunction;

import hadithdb.bll.BLLFacade;
import hadithdb.dto.HadithFilterCriteria;
import hadithdb.dto.HadithSortOrder;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;

/** Shared UC-10 controls. The host owns the original rows and executes filtering. */
public final class HadithFilterPanel extends VBox
{
    private static final class Choice
    {
        final int id;
        final String label;
        Choice(int id, String label) { this.id = id; this.label = label; }
        @Override public String toString() { return label; }
    }

    private final BLLFacade business;
    private final BiConsumer<HadithFilterCriteria, Boolean> onApply;
    private final ComboBox<Choice> collection = choices("filter-collection");
    private final ComboBox<Choice> book = choices("filter-book");
    private final ComboBox<Choice> chapter = choices("filter-chapter");
    private final ComboBox<Choice> narrator = choices("filter-narrator");
    private final ComboBox<Choice> topic = choices("filter-topic");
    private final ComboBox<Choice> grade = choices("filter-grade");
    private final ComboBox<String> sort = new ComboBox<>();
    private final Label status = new Label();
    private final Label error = FxUi.errorLabel();
    private boolean updating;
    private boolean optionsReady;
    private final HadithFilterCriteria scope;

    /** originalOrder selects the initial ordering for the host's current result set. */
    public HadithFilterPanel(BLLFacade business, boolean originalOrder,
            BiConsumer<HadithFilterCriteria, Boolean> onApply)
    {
        this(business, originalOrder, onApply, HadithFilterCriteria.builder().build());
    }

    /** Fixed hierarchy of the host list; these selections are not removable filters. */
    public HadithFilterPanel(BLLFacade business, boolean originalOrder,
            BiConsumer<HadithFilterCriteria, Boolean> onApply, HadithFilterCriteria scope)
    {
        this.scope = Objects.requireNonNull(scope);
        this.business = Objects.requireNonNull(business);
        this.onApply = Objects.requireNonNull(onApply);
        setSpacing(6);
        setPadding(new Insets(6));
        GridPane form = FxUi.form();
        FxUi.addRow(form, 0, "Collection / مجموعہ", collection);
        FxUi.addRow(form, 1, "Book / کتاب", book);
        FxUi.addRow(form, 2, "Chapter / باب", chapter);
        FxUi.addRow(form, 3, "Narrator / راوی", narrator);
        FxUi.addRow(form, 4, "Topic / موضوع", topic);
        FxUi.addRow(form, 5, "Grade / درجہ", grade);
        sort.setId("filter-sort");
        sort.getItems().addAll("Original result order / اصل ترتیب", "Source order / ماخذ کی ترتیب",
                "Hadith reference / حوالہ حدیث");
        sort.getSelectionModel().select(originalOrder ? 0 : 1);
        FxUi.addRow(form, 6, "Sort / ترتیب", sort);
        Button apply = new Button("Apply / لاگو کریں");
        apply.setId("filter-apply");
        Button clear = new Button("Clear filters / فلٹر ختم کریں");
        clear.setId("filter-clear");
        status.setId("filter-status");
        status.setWrapText(true);
        error.setId("filter-error");
        getChildren().addAll(form, FxUi.buttonRow(apply, clear), status, error);
        collection.valueProperty().addListener((obs, old, value) -> {
            if (!updating) loadBooks();
        });
        book.valueProperty().addListener((obs, old, value) -> {
            if (!updating) loadChapters();
        });
        apply.setOnAction(event -> submit());
        clear.setOnAction(event -> {
            try { clearSelections(); submit(); }
            catch (RuntimeException ex) { showError(ex); }
        });
        // Refresh on demand and when a cached reader screen is reopened.
        for (ComboBox<Choice> box : List.of(collection, book, chapter, narrator, topic, grade))
            box.setOnShowing(event -> reloadOptions());
        sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene != null && newScene != oldScene) reloadOptions();
        });
        reloadOptions();
    }

    /** Refresh definitions, preserving valid draft selections. Applied results are unchanged. */
    public void reloadOptions()
    {
        HadithFilterCriteria draft = criteria();
        boolean previouslyReady = optionsReady;
        updating = true;
        optionsReady = false;
        error.setText("");
        try
        {
            reset(collection); reset(book); reset(chapter);
            reset(narrator); reset(topic); reset(grade);
            fill(collection, business.reader().collectionRows(), r -> r.getId(), r -> r.getTitle());
            fill(narrator, business.narrators().listNarrators(), r -> r.getId(), r -> r.getDisplayName());
            fill(topic, business.topics().listTopics(), r -> r.getId(), r -> r.getName());
            fill(grade, business.grades().listGradeDefinitions(), r -> r.getId(), r -> r.getLabel());
            restoreScope();
            if (scope.getCollectionId() == 0) selectIfPresent(collection, draft.getCollectionId());
            if (scope.getBookId() == 0 && id(collection) > 0)
            {
                reset(book);
                fill(book, business.reader().bookRows(id(collection)), r -> r.getId(),
                        r -> r.getNumber() + ": " + r.getTitle());
                selectIfPresent(book, draft.getBookId());
            }
            if (scope.getChapterId() == 0 && id(book) > 0)
            {
                reset(chapter);
                fill(chapter, business.reader().chapterRows(id(book)), r -> r.getId(),
                        r -> r.getNumber() + ": " + r.getTitle());
                selectIfPresent(chapter, draft.getChapterId());
            }
            selectIfPresent(narrator, draft.getNarratorId());
            selectIfPresent(topic, draft.getTopicId());
            selectIfPresent(grade, draft.getGradeId());
            optionsReady = true;
            if (previouslyReady && !draft.equals(criteria()))
                error.setText("Some selections changed. Apply to update results. / نتائج کے لیے دوبارہ لاگو کریں۔");
        }
        catch (RuntimeException ex) { showError(ex); }
        finally { updating = false; updateHierarchy(); }
    }

    private void loadBooks()
    {
        updating = true;
        error.setText("");
        try
        {
            reset(book); reset(chapter);
            if (id(collection) > 0)
                fill(book, business.reader().bookRows(id(collection)), r -> r.getId(),
                        r -> r.getNumber() + ": " + r.getTitle());
        }
        catch (RuntimeException ex) { showError(ex); }
        finally { updating = false; updateHierarchy(); }
    }

    private void loadChapters()
    {
        updating = true;
        error.setText("");
        try
        {
            reset(chapter);
            if (id(book) > 0)
                fill(chapter, business.reader().chapterRows(id(book)), r -> r.getId(),
                        r -> r.getNumber() + ": " + r.getTitle());
        }
        catch (RuntimeException ex) { showError(ex); }
        finally { updating = false; updateHierarchy(); }
    }

    private void restoreScope()
    {
        selectId(collection, scope.getCollectionId());
        reset(book); reset(chapter);
        if (scope.getCollectionId() > 0)
            fill(book, business.reader().bookRows(scope.getCollectionId()), r -> r.getId(),
                    r -> r.getNumber() + ": " + r.getTitle());
        selectId(book, scope.getBookId());
        if (scope.getBookId() > 0)
            fill(chapter, business.reader().chapterRows(scope.getBookId()), r -> r.getId(),
                    r -> r.getNumber() + ": " + r.getTitle());
        selectId(chapter, scope.getChapterId());
    }

    private static void selectId(ComboBox<Choice> box, int wanted)
    {
        if (!selectIfPresent(box, wanted))
            throw new IllegalStateException("The browsing scope no longer exists. Reopen the list.");
    }

    private static boolean selectIfPresent(ComboBox<Choice> box, int wanted)
    {
        for (Choice choice : box.getItems())
            if (choice.id == wanted) { box.getSelectionModel().select(choice); return true; }
        return false;
    }

    private void updateHierarchy()
    {
        collection.setDisable(scope.getCollectionId() > 0);
        book.setDisable(scope.getBookId() > 0 || id(collection) == 0);
        chapter.setDisable(scope.getChapterId() > 0 || id(book) == 0);
    }

    int activeFilterCount(HadithFilterCriteria applied)
    {
        return applied.activeFilterCount() - scope.activeFilterCount();
    }

    /** Reset draft filters without submitting; retain the chosen sorting order. */
    public void clearSelections()
    {
        updating = true;
        try
        {
            restoreScope();
            narrator.getSelectionModel().selectFirst();
            topic.getSelectionModel().selectFirst();
            grade.getSelectionModel().selectFirst();
            error.setText("");
        }
        finally { updating = false; updateHierarchy(); }
    }

    public HadithFilterCriteria criteria()
    {
        return HadithFilterCriteria.builder().collection(id(collection)).book(id(book))
                .chapter(id(chapter)).narrator(id(narrator)).topic(id(topic)).grade(id(grade))
                .sortOrder(sort.getSelectionModel().getSelectedIndex() == 2
                        ? HadithSortOrder.HADITH_REFERENCE : HadithSortOrder.SOURCE_ORDER).build();
    }

    public boolean isOriginalOrder() { return sort.getSelectionModel().getSelectedIndex() == 0; }

    private void submit()
    {
        if (!optionsReady)
        {
            reloadOptions();
            if (!optionsReady) return;
            error.setText("Options refreshed. Review selections and apply again. / فلٹر دیکھ کر دوبارہ لاگو کریں۔");
            return;
        }
        error.setText("");
        try { onApply.accept(criteria(), isOriginalOrder()); }
        catch (RuntimeException ex) { showError(ex); }
    }

    /** Host calls after successful filtering; draft selections are intentionally not cleared. */
    public void showResult(HadithFilterCriteria applied, int count)
    {
        showResult(applied, count, isOriginalOrder());
    }

    public void showResult(HadithFilterCriteria applied, int count, boolean originalOrder)
    {
        List<String> active = new ArrayList<>();
        if (scope.getCollectionId() == 0) describe(active, "Collection", collection, applied.getCollectionId());
        if (scope.getBookId() == 0) describe(active, "Book", book, applied.getBookId());
        if (scope.getChapterId() == 0) describe(active, "Chapter", chapter, applied.getChapterId());
        describe(active, "Narrator", narrator, applied.getNarratorId());
        describe(active, "Topic", topic, applied.getTopicId());
        describe(active, "Grade", grade, applied.getGradeId());
        status.setText("Active filters / فعال فلٹر: " + (active.isEmpty() ? "None / کوئی نہیں" : String.join(", ", active))
                + " | Applied sort / لاگو ترتیب: " + sort.getItems().get(originalOrder ? 0
                        : applied.getSortOrder() == HadithSortOrder.HADITH_REFERENCE ? 2 : 1)
                + " | Metadata matches / نتائج: " + count
                + (count == 0 ? " — No matches. Revise or clear filters. / کوئی نتیجہ نہیں۔ فلٹر تبدیل کریں۔" : ""));
        error.setText("");
    }

    private static void describe(List<String> active, String name, ComboBox<Choice> box, int id)
    {
        if (id == 0) return;
        for (Choice choice : box.getItems())
        {
            if (choice.id == id) { active.add(name + ": " + choice.label); return; }
        }
        active.add(name + ": #" + id);
    }

    public void showError(Throwable ex)
    {
        error.setText((ex.getMessage() == null ? "Filtering failed." : ex.getMessage())
                + " / دوبارہ کوشش کریں۔");
    }

    private static ComboBox<Choice> choices(String id)
    {
        ComboBox<Choice> box = new ComboBox<>();
        box.setId(id);
        box.setMaxWidth(Double.MAX_VALUE);
        box.setStyle("-fx-font-family: \"" + UiFonts.arabicCapable(14).getFamily() + "\"; -fx-font-size: 14px;");
        reset(box);
        return box;
    }

    private static int id(ComboBox<Choice> box)
    {
        return box.getValue() == null ? 0 : box.getValue().id;
    }

    private static void reset(ComboBox<Choice> box)
    {
        box.getItems().setAll(new Choice(0, "All / تمام"));
        box.getSelectionModel().selectFirst();
    }

    private static <T> void fill(ComboBox<Choice> box, List<T> rows,
            ToIntFunction<T> id, Function<T, String> label)
    {
        for (T row : rows) box.getItems().add(new Choice(id.applyAsInt(row), label.apply(row)));
    }
}
