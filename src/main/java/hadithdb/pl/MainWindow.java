package hadithdb.pl;

import java.beans.PropertyChangeListener;
import javafx.concurrent.Task;
import hadithdb.dto.HadithDetailsDTO;
import hadithdb.exception.RecordNotFoundException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.concurrent.atomic.AtomicReference;

import hadithdb.bll.BLLFacade;
import hadithdb.bll.BookBO;
import hadithdb.bll.ChapterBO;
import hadithdb.bll.CollectionBO;
import hadithdb.dto.BookDTO;
import hadithdb.dto.ChapterDTO;
import hadithdb.dto.CollectionDTO;
import hadithdb.exception.DataAccessException;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.text.TextAlignment;
import javafx.stage.Stage;
import javafx.stage.WindowEvent;

public class MainWindow {

    private static final String ADMIN_MODE = Messages.ADMIN_MODE;
    private static final String READER_MODE = Messages.READER_MODE;
    private static final String BROWSE = Messages.NAV_BROWSE;
    private static final String SEARCH = Messages.NAV_SEARCH;
    private static final String MODE_CAPTION = Messages.MODE;
    private static final double MIN_WIDTH = 900;
    private static final double MIN_HEIGHT = 600;

    private final Stage stage;
    private final BLLFacade business;
    private final DataChangeModel dataChanges;
    private final boolean readerOnly;
    private Stage independentReaderStage;
    private boolean definitionBridgeAttached;
    private final PropertyChangeListener topicChange = event -> forwardDefinitionChange(DataChangeType.TOPIC);
    private final PropertyChangeListener gradeChange = event -> forwardDefinitionChange(DataChangeType.GRADE);
    private final CollectionBO collectionBO;
    private final BookBO bookBO;
    private final ChapterBO chapterBO;

    private final BorderPane content = new BorderPane();
    private final HBox crumbs = new HBox(6);
    private List<Crumb> lastTrail = List.of();
    private final ToggleGroup nav = new ToggleGroup();
    private final ToggleButton collectionsNav;
    private final ToggleButton narratorsNav;
    private final ToggleButton topicsNav;
    private final ToggleButton gradesNav;
    private final ToggleButton readerNav;
    private final ToggleButton dailyHadithNav;
    private final ToggleButton searchNav;
    private final ReaderController reader;
    private final VBox navBox = new VBox(6);
    private final ToggleGroup modes = new ToggleGroup();
    private final ToggleButton adminMode = new ToggleButton(ADMIN_MODE);
    private final ToggleButton readerMode = new ToggleButton(READER_MODE);

    public MainWindow(Stage stage, BLLFacade business)
    {
        this(stage, business, new DataChangeModel());
    }

    MainWindow(Stage stage, BLLFacade business, DataChangeModel dataChanges)
    {
        this(stage, business, dataChanges, false);
    }

    private MainWindow(Stage stage, BLLFacade business, DataChangeModel dataChanges, boolean readerOnly)
    {
        this.stage = stage;
        this.business = business;
        this.dataChanges = dataChanges;
        this.readerOnly = readerOnly;
        this.collectionBO = business.collections();
        this.bookBO = business.books();
        this.chapterBO = business.chapters();

        collectionsNav = navButton(Messages.NAV_COLLECTIONS, this::showCollections);
        narratorsNav = navButton(Messages.NAV_NARRATORS, this::showNarrators);
        topicsNav = navButton(Messages.NAV_TOPICS, this::showTopics);
        gradesNav = navButton(Messages.NAV_GRADES, this::showGrades);
        reader = new ReaderController(business.reader(), business.dailyHadith(), business.search(), this, business, dataChanges);
        reader.setHadithDetailsOpener(this::showHadithDetails);
        readerNav = navButton(BROWSE, reader::showCollections);
        dailyHadithNav = navButton(Messages.NAV_DAILY, reader::showDailyHadith);
        dailyHadithNav.setId("daily-nav");
        searchNav = navButton(SEARCH, reader::showSearch);
        searchNav.setId("reader-search-nav");
        readerNav.setId("reader-browse-nav");
        readerMode.setId("reader-mode");

        Label appTitle = new Label(Messages.APP_TITLE);
        appTitle.getStyleClass().add("app-title");
        appTitle.setWrapText(true);
        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);
        Button exit = FxUi.secondary(new Button(readerOnly ? Messages.CLOSE : Messages.EXIT));
        exit.setMaxWidth(Double.MAX_VALUE);
        FxUi.tip(exit, readerOnly ? "Close this reader window / یہ ونڈو بند کریں"
                : "Close the application / ایپلیکیشن بند کریں");
        exit.setOnAction(e -> {
            if (readerOnly) stage.close();
            else Platform.exit();
        });

        VBox sidebar = new VBox(6, appTitle);
        if (readerOnly) {
            navBox.getChildren().addAll(readerNav, searchNav, dailyHadithNav);
        } else {
            navBox.getChildren().addAll(collectionsNav, narratorsNav, topicsNav, gradesNav);
            Button openReader = FxUi.secondary(new Button(Messages.OPEN_READER_WINDOW));
            openReader.setId("open-reader-window");
            FxUi.tip(openReader, Messages.OPEN_READER_WINDOW_TIP);
            openReader.setWrapText(true);
            openReader.setMaxWidth(Double.MAX_VALUE);
            openReader.setOnAction(e -> openReaderWindow());
            sidebar.getChildren().addAll(buildModeSwitch(), openReader);
        }
        sidebar.getChildren().addAll(navBox, spacer, new Separator(), exit);
        sidebar.getStyleClass().add("sidebar");
        sidebar.setPrefWidth(214);
        sidebar.setMinWidth(180);

        crumbs.setAlignment(Pos.CENTER_LEFT);
        crumbs.getStyleClass().add("breadcrumbs");
        crumbs.setAccessibleText(Messages.CRUMBS);
        VBox main = new VBox(crumbs, content);
        VBox.setVgrow(content, Priority.ALWAYS);

        BorderPane shell = new BorderPane();
        shell.setLeft(sidebar);
        shell.setCenter(main);

        stage.setTitle(readerOnly ? Messages.READER_WINDOW_TITLE : Messages.APP_TITLE);
        Scene scene = new Scene(shell, 1100, 720);
        FxUi.applyTheme(scene);
        installShortcuts(scene);
        stage.setScene(scene);
        stage.setMinWidth(MIN_WIDTH);
        stage.setMinHeight(MIN_HEIGHT);
        stage.centerOnScreen();
        if (!readerOnly) {
            attachDefinitionBridge();
            stage.addEventHandler(WindowEvent.WINDOW_SHOWING, event -> attachDefinitionBridge());
        }
        stage.addEventHandler(WindowEvent.WINDOW_HIDDEN, event -> {
            if (!readerOnly) {
                if (independentReaderStage != null) independentReaderStage.close();
                detachDefinitionBridge();
            }
            reader.closeDailyHadith();
            // Hiding a Stage does not detach its Scene. Remove the active view so
            // filter observers unsubscribe and detail-loading tasks are cancelled.
            content.setCenter(null);
        });
    }

    private void openReaderWindow() {
        if (independentReaderStage != null && independentReaderStage.isShowing()) {
            independentReaderStage.setIconified(false);
            independentReaderStage.toFront();
            independentReaderStage.requestFocus();
            return;
        }
        Stage child = new Stage();
        child.initOwner(stage);
        MainWindow readerWindow = new MainWindow(child, business, dataChanges, true);
        independentReaderStage = child;
        child.addEventHandler(WindowEvent.WINDOW_HIDDEN, event -> {
            if (independentReaderStage == child) independentReaderStage = null;
        });
        child.show();
        readerWindow.reader.showCollections();
    }

    private void attachDefinitionBridge()
    {
        if (definitionBridgeAttached) return;
        business.changes().listen("topic", topicChange);
        business.changes().listen("grade", gradeChange);
        definitionBridgeAttached = true;
    }

    private void detachDefinitionBridge()
    {
        if (!definitionBridgeAttached) return;
        definitionBridgeAttached = false;
        business.changes().stopListening("topic", topicChange);
        business.changes().stopListening("grade", gradeChange);
    }

    private void forwardDefinitionChange(DataChangeType type)
    {
        Runnable publish = () -> {
            if (definitionBridgeAttached) dataChanges.publish(type);
        };
        if (Platform.isFxApplicationThread()) publish.run();
        else Platform.runLater(publish);
    }

    public void showCollections() {
        show(collectionsNav, new CollectionPanel(collectionBO, this, dataChanges), new ArrayList<>());
    }

    public void showBooks(int collectionId) {
        show(collectionsNav, new BookPanel(bookBO, this, collectionId, dataChanges), collectionTrail(collectionId));
    }

    public void showChapters(int bookId) {
        show(collectionsNav, new ChapterPanel(chapterBO, this, bookId, dataChanges), bookTrail(bookId));
    }

    public void showHadith(int chapterId) {
        show(collectionsNav, new HadithPanel(business, chapterId, dataChanges),
                chapterTrail(chapterId));
    }

    public void showBookGlossary(int bookId) {
        List<Crumb> trail = bookTrail(bookId);
        trail.add(new Crumb(Messages.GLOSSARY, null));
        show(collectionsNav, new GlossaryPanel(business.glossaries(), bookId, 0, dataChanges), trail);
    }

    public void showChapterGlossary(int chapterId) {
        List<Crumb> trail = chapterTrail(chapterId);
        trail.add(new Crumb(Messages.GLOSSARY, null));
        show(collectionsNav, new GlossaryPanel(business.glossaries(), 0, chapterId, dataChanges), trail);
    }

    public void showNarrators() {
        show(narratorsNav, new NarratorPanel(business.narrators(), dataChanges), new ArrayList<>());
    }

    public void showTopics() {
        show(topicsNav, new TopicPanel(business.topics(), business.changes()), new ArrayList<>());
    }

    public void showGrades() {
        show(gradesNav, new GradePanel(business.grades(), business.changes()), new ArrayList<>());
    }

    void showReaderPanel(Node panel, List<Crumb> trail) {
        show(readerNav, panel, trail);
    }

    void showSearchReaderPanel(Node panel, List<Crumb> trail) {
        show(searchNav, panel, trail);
    }

    void showDailyReaderPanel(Node panel, List<Crumb> trail) {
        show(dailyHadithNav, panel, trail);
    }

    public void setHadithDetailsOpener(BiConsumer<Integer, Runnable> opener) {
        reader.setHadithDetailsOpener(opener);
    }

    public String getPreferredReaderLanguage() {
        return reader.getPreferredReaderLanguage();
    }

    public void setPreferredReaderLanguage(String language) {
        reader.setPreferredReaderLanguage(language);
    }

    private VBox buildModeSwitch() {
        Label caption = new Label(MODE_CAPTION);
        caption.getStyleClass().add("hint");
        adminMode.setToggleGroup(modes);
        readerMode.setToggleGroup(modes);
        modes.selectedToggleProperty().addListener((o, was, now) -> {
            if (now == null && was != null) {
                was.setSelected(true);
            }
        });
        for (ToggleButton button : new ToggleButton[] {adminMode, readerMode}) {
            button.setMaxWidth(Double.MAX_VALUE);
            button.setTextAlignment(TextAlignment.CENTER);
            HBox.setHgrow(button, Priority.ALWAYS);
            button.getStyleClass().add("mode-button");
        }
        adminMode.setOnAction(e -> showCollections());
        readerMode.setOnAction(e -> reader.showCollections());
        FxUi.tip(adminMode, "Manage collections, narrators, topics and grades / مجموعے، راوی، موضوعات اور درجات کا انتظام");
        FxUi.tip(readerMode, "Read, search and browse the Hadith / احادیث پڑھیں، تلاش کریں اور براؤز کریں");
        adminMode.setSelected(true);
        HBox switcher = new HBox(0, adminMode, readerMode);
        return new VBox(3, caption, switcher);
    }

    private void setMode(boolean reading) {
        if (readerOnly) return;
        (reading ? readerMode : adminMode).setSelected(true);
        navBox.getChildren().setAll(reading
                ? List.of(readerNav, searchNav, dailyHadithNav)
                : List.of(collectionsNav, narratorsNav, topicsNav, gradesNav));
    }

    private void show(ToggleButton section, Node panel, List<Crumb> trail) {
        Node previous = content.getCenter();
        if (previous instanceof DailyHadithPanel && previous != panel) {
            reader.closeDailyHadith((DailyHadithPanel) previous);
        }
        setMode(section == readerNav || section == dailyHadithNav || section == searchNav);
        nav.selectToggle(section);
        content.setCenter(panel);
        lastTrail = List.copyOf(trail);
        showCrumbs(trail);
        if (!stage.isShowing()) {
            stage.show();
        }
    }

    private List<Crumb> collectionTrail(int collectionId) {
        List<Crumb> trail = new ArrayList<>();
        trail.add(new Crumb(Messages.COLLECTIONS, this::showCollections));
        String name = "…";
        try {
            CollectionDTO collection = collectionBO.getCollection(collectionId);
            if (collection != null) {
                name = collection.getName();
            }
        } catch (DataAccessException e) {
            name = "…";
        }
        trail.add(new Crumb(name, () -> showBooks(collectionId)));
        return trail;
    }

    private List<Crumb> bookTrail(int bookId) {
        BookDTO book = null;
        try {
            book = bookBO.getBook(bookId);
        } catch (DataAccessException e) {
            book = null;
        }
        List<Crumb> trail = book != null ? collectionTrail(book.getCollectionId()) : unknownTrail();
        String label = book != null ? Messages.numbered("Book", "کتاب", book.getBookNumber(), book.getTitle()) : "…";
        trail.add(new Crumb(label, () -> showChapters(bookId)));
        return trail;
    }

    private List<Crumb> chapterTrail(int chapterId) {
        ChapterDTO chapter = null;
        try {
            chapter = chapterBO.getChapter(chapterId);
        } catch (DataAccessException e) {
            chapter = null;
        }
        List<Crumb> trail = chapter != null ? bookTrail(chapter.getBookId()) : unknownTrail();
        String label = chapter != null
                ? Messages.numbered("Chapter", "باب", chapter.getChapterNumber(), chapter.getTitle()) : "…";
        trail.add(new Crumb(label, () -> showHadith(chapterId)));
        return trail;
    }

    private List<Crumb> unknownTrail() {
        List<Crumb> trail = new ArrayList<>();
        trail.add(new Crumb(Messages.COLLECTIONS, this::showCollections));
        return trail;
    }

    void updateReaderTrail(Node panel, List<Crumb> trail) {
        if (content.getCenter() == panel) showCrumbs(trail);
    }

    private void showCrumbs(List<Crumb> trail) {
        crumbs.getChildren().clear();
        // shown whenever a screen gives a trail; the reader's top level gives just "Collections"
        boolean visible = !trail.isEmpty();
        crumbs.setVisible(visible);
        crumbs.setManaged(visible);
        for (int i = 0; i < trail.size(); i++) {
            Crumb crumb = trail.get(i);
            boolean last = i == trail.size() - 1;
            if (i > 0) {
                Label separator = new Label(">");
                separator.getStyleClass().add("crumb-separator");
                crumbs.getChildren().add(separator);
            }
            if (last || crumb.go == null) {
                Label current = new Label(crumb.text);
                current.getStyleClass().add("crumb-current");
                crumbs.getChildren().add(current);
            } else {
                Hyperlink link = new Hyperlink(crumb.text);
                link.getStyleClass().add("crumb");
                link.setOnAction(e -> crumb.go.run());
                crumbs.getChildren().add(link);
            }
        }
    }

    private ToggleButton navButton(String text, Runnable open) {
        ToggleButton button = new ToggleButton(text);
        button.setToggleGroup(nav);
        button.setMaxWidth(Double.MAX_VALUE);
        button.setAlignment(Pos.CENTER_LEFT);
        button.setWrapText(true);
        button.getStyleClass().add("nav-button");
        button.setAccessibleText(text.replace('\n', ' '));
        button.setOnAction(e -> open.run());
        return button;
    }

    static final class Crumb {
        private final String text;
        private final Runnable go;

        Crumb(String text, Runnable go) {
            this.text = text;
            this.go = go;
        }

        Runnable action() {
            return go;
        }
    }

    /** Keyboard shortcuts; each one only triggers an action that already has a button. */
    private void installShortcuts(Scene scene) {
        scene.getAccelerators().put(new KeyCodeCombination(KeyCode.F, KeyCombination.SHORTCUT_DOWN), this::focusSearch);
        scene.getAccelerators().put(new KeyCodeCombination(KeyCode.LEFT, KeyCombination.ALT_DOWN), this::goBack);
        KeyCode[] digits = {KeyCode.DIGIT1, KeyCode.DIGIT2, KeyCode.DIGIT3, KeyCode.DIGIT4, KeyCode.DIGIT5};
        for (int i = 0; i < digits.length; i++) {
            int index = i;
            scene.getAccelerators().put(new KeyCodeCombination(digits[i], KeyCombination.SHORTCUT_DOWN),
                    () -> openSidebarItem(index));
        }
        navBox.setAccessibleHelp(Messages.SHORTCUTS_TIP);
    }

    /** Ctrl+F: the reader opens its Search screen; an admin list focuses its own search box. */
    private void focusSearch() {
        boolean reading = readerOnly || readerMode.isSelected();
        if (reading && !(content.getCenter() instanceof SearchPanel)) {
            reader.showSearch();
        }
        Node page = content.getCenter();
        if (page == null) return;
        Node field = page.lookup("#search-query");
        if (field == null) field = page.lookup(".page-search");
        if (field != null && !field.isDisabled()) field.requestFocus();
    }

    /** Alt+Left: presses the Back button of the screen being shown, if it has one. */
    private void goBack() {
        Node page = content.getCenter();
        if (page == null) return;
        for (String selector : new String[] {"#details-back", "#browse-back", ".back-button"}) {
            for (Node node : page.lookupAll(selector)) {
                if (node instanceof Button && shownAndEnabled(node)) {
                    ((Button) node).fire();
                    return;
                }
            }
        }
    }

    private static boolean shownAndEnabled(Node node) {
        if (node.isDisabled() || node.getScene() == null) return false;
        for (Node current = node; current != null; current = current.getParent()) {
            if (!current.isVisible()) return false;
        }
        return true;
    }

    /** Ctrl+1 … Ctrl+5: the sidebar items of the current mode, top to bottom. */
    private void openSidebarItem(int index) {
        if (index < navBox.getChildren().size() && navBox.getChildren().get(index) instanceof ToggleButton) {
            ToggleButton item = (ToggleButton) navBox.getChildren().get(index);
            item.fire();
            item.requestFocus();
        }
    }

    /** The details page continues the trail it was opened from; its last step leads Back. */
    private List<Crumb> detailsTrail(Runnable onBack) {
        List<Crumb> trail = new ArrayList<>();
        List<Crumb> from = lastTrail;
        if (from.isEmpty() && content.getCenter() instanceof DailyHadithPanel) {
            from = List.of(new Crumb(DailyHadithPanel.HEADING, null));
        }
        for (int i = 0; i < from.size(); i++) {
            Crumb crumb = from.get(i);
            trail.add(i == from.size() - 1 ? new Crumb(crumb.text, onBack) : crumb);
        }
        trail.add(new Crumb(Messages.HADITH_DETAILS, null));
        return trail;
    }

    void showHadithDetails(int hadithId, Runnable onBack) {
        HadithDetailsPanel panel = new HadithDetailsPanel(onBack);
        List<Crumb> trail = detailsTrail(onBack);
        AtomicReference<Task<HadithDetailsDTO>> current = new AtomicReference<>();
        Runnable reload = () -> {
            Task<HadithDetailsDTO> task = new Task<HadithDetailsDTO>() {
                @Override
                protected HadithDetailsDTO call() {
                    return business.hadithDetails().getDetails(hadithId);
                }
            };
            Task<HadithDetailsDTO> previous = current.getAndSet(task);
            if (previous != null) previous.cancel(true);
            panel.setLoading(true);
            task.setOnSucceeded(event -> {
                if (current.compareAndSet(task, null) && panel.getScene() != null) {
                    panel.display(task.getValue(), getPreferredReaderLanguage(), this::setPreferredReaderLanguage);
                }
            });
            task.setOnFailed(event -> {
                if (!current.compareAndSet(task, null) || panel.getScene() == null) return;
                Throwable failure = task.getException();
                if (failure instanceof RecordNotFoundException) {
                    panel.message("Hadith unavailable. Go back and choose another. / واپس جا کر دوسری حدیث منتخب کریں۔");
                } else if (failure instanceof DataAccessException) {
                    panel.message("Could not load details. Go back and try again. / واپس جا کر دوبارہ کوشش کریں۔");
                } else {
                    panel.message("Could not load details. Go back and try again. / واپس جا کر دوبارہ کوشش کریں۔");
                    ErrorHandler.showUnexpected(panel, failure);
                }
            });
            Thread worker = new Thread(task, "hadith-details-reader");
            worker.setDaemon(true);
            worker.start();
        };
        panel.sceneProperty().addListener((source, before, now) -> {
            if (now == null) {
                Task<HadithDetailsDTO> task = current.getAndSet(null);
                if (task != null) task.cancel(true);
            }
        });
        ReaderViewObserver.observe(panel, dataChanges, reload,
                DataChangeType.COLLECTION, DataChangeType.BOOK, DataChangeType.CHAPTER,
                DataChangeType.HADITH, DataChangeType.TRANSLATION, DataChangeType.METADATA,
                DataChangeType.NARRATOR, DataChangeType.TOPIC, DataChangeType.GRADE);
        showReaderPanel(panel, trail);
        reload.run();
    }
}
