package hadithdb.server;

import java.rmi.RemoteException;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.function.IntFunction;
import java.util.function.ToIntFunction;

import hadithdb.bll.BLLFacade;
import hadithdb.bll.IConfirmer;
import hadithdb.bll.ValidationException;
import hadithdb.dto.BookDTO;
import hadithdb.dto.BrowseRow;
import hadithdb.dto.ChapterDTO;
import hadithdb.dto.CollectionDTO;
import hadithdb.dto.ContractVersionDTO;
import hadithdb.dto.DailyHadithViewDTO;
import hadithdb.dto.DeletionImpactDTO;
import hadithdb.dto.DeletionPreviewDTO;
import hadithdb.dto.DeletionTarget;
import hadithdb.dto.FailureCode;
import hadithdb.dto.FailureDTO;
import hadithdb.dto.GlossaryEntryDTO;
import hadithdb.dto.GradeDefinitionDTO;
import hadithdb.dto.HadithDTO;
import hadithdb.dto.HadithDetailsDTO;
import hadithdb.dto.HadithFilterCriteria;
import hadithdb.dto.HadithGradeDTO;
import hadithdb.dto.HadithNarratorDTO;
import hadithdb.dto.HadithSummaryDTO;
import hadithdb.dto.HadithTopicDTO;
import hadithdb.dto.NarratorDTO;
import hadithdb.dto.SearchResultDTO;
import hadithdb.dto.TopicDTO;
import hadithdb.dto.TranslationDTO;
import hadithdb.exception.RecordNotFoundException;
import hadithdb.remote.IRemoteHadithFacade;
import hadithdb.remote.RemoteBusinessException;

/**
 * The server side of the remote business contract (WP-02, AR-SV-03 to AR-SV-09).
 *
 * Every operation delegates to the existing business layer, which still owns validation, rules
 * and persistence through its DAOs; nothing here touches SQL. What this class adds is what only a
 * shared server needs:
 * <ul>
 * <li><b>Failure translation</b>: every exception becomes a {@link RemoteBusinessException} with a
 * {@code FailureDTO}; internals stay in the server log ({@link FailureTranslator}).</li>
 * <li><b>Conflict detection</b>: an update carries the state the client last saw. It is saved only
 * if the stored record still has exactly that state, checked and saved under a per-record lock,
 * so one client can never silently overwrite another's newer change (AR-CC-04).</li>
 * <li><b>Two-step deletion</b>: {@link #previewDeletion} reports what would be removed and returns a
 * single-use token; {@link #confirmDeletion} deletes only if the impact is still the same as the
 * preview showed, otherwise it fails with {@code LINKS_CHANGED}.</li>
 * <li><b>Search contexts</b>: search results are kept briefly under an id so the client can filter
 * them later without sending them back (UC-10 on search results, NFR-PF-05).</li>
 * <li><b>One Hadith of the Day</b>: the daily selection runs one request at a time, so clients asking
 * at the same moment always get the same Hadith (AR-FP-07, AR-CC-06).</li>
 * </ul>
 *
 * The class keeps no per-client state besides those bounded, expiring stores, so one instance
 * serves all connected clients (AR-CC-01, AR-CC-02). It is a plain object: {@link HadithServer}
 * exports it over RMI, and tests call it directly without a registry (NFR-MT-03, NFR-MT-06).
 */
public final class RemoteHadithFacade implements IRemoteHadithFacade {

    static final Duration DELETION_TOKEN_LIFETIME = Duration.ofMinutes(10);
    static final Duration SEARCH_CONTEXT_LIFETIME = Duration.ofMinutes(30);
    static final int MAX_PENDING_DELETIONS = 1000;
    static final int MAX_SEARCH_CONTEXTS = 500;

    static final String CONFLICT_MESSAGE = "Someone else changed this record after you opened it. "
            + "Reload it to see the latest version, then make your change again.";
    static final String LINKS_CHANGED_MESSAGE = "What this deletion would remove has changed since you "
            + "reviewed it. Review the deletion again before confirming.";
    static final String TOKEN_MESSAGE = "This delete request has expired or was already used. "
            + "Review the deletion again.";
    static final String SEARCH_EXPIRED_MESSAGE = "These search results have expired. Run the search again.";

    private final BLLFacade business;
    private final FailureTranslator failures;
    private final RecordLocks locks = new RecordLocks();
    private final ExpiringStore<PendingDeletion> deletions;
    private final ExpiringStore<List<HadithSummaryDTO>> searches;
    private final Map<DeletionTarget, Deletion> deletionTargets = new EnumMap<>(DeletionTarget.class);
    private final Object dailyLock = new Object();

    public RemoteHadithFacade(BLLFacade business) {
        this(business, new FailureTranslator(), Clock.systemUTC());
    }

    RemoteHadithFacade(BLLFacade business, FailureTranslator failures, Clock clock) {
        this.business = Objects.requireNonNull(business, "business");
        this.failures = Objects.requireNonNull(failures, "failures");
        this.deletions = new ExpiringStore<>(DELETION_TOKEN_LIFETIME, MAX_PENDING_DELETIONS, clock);
        this.searches = new ExpiringStore<>(SEARCH_CONTEXT_LIFETIME, MAX_SEARCH_CONTEXTS, clock);
        registerDeletions();
    }

    // ---------------------------------------------------------------- contract version

    @Override
    public ContractVersionDTO getContractVersion() throws RemoteException {
        return ContractVersionDTO.current();
    }

    // ---------------------------------------------------------------- collections

    @Override
    public CollectionDTO getCollection(int id) throws RemoteException, RemoteBusinessException {
        return call("getCollection", () -> business.collections().getCollection(id));
    }

    @Override
    public List<CollectionDTO> listCollections() throws RemoteException, RemoteBusinessException {
        return call("listCollections", () -> business.collections().listCollections());
    }

    @Override
    public int createCollection(CollectionDTO collection) throws RemoteException, RemoteBusinessException {
        return create("createCollection", collection, CollectionDTO::getId,
                c -> business.collections().saveCollection(c));
    }

    @Override
    public void updateCollection(CollectionDTO expected, CollectionDTO updated)
            throws RemoteException, RemoteBusinessException {
        update("updateCollection", DeletionTarget.COLLECTION, "Collection", expected, updated,
                CollectionDTO::getId, id -> business.collections().getCollection(id),
                CollectionDTO::hasSameState, c -> business.collections().saveCollection(c));
    }

    // ---------------------------------------------------------------- books

    @Override
    public BookDTO getBook(int id) throws RemoteException, RemoteBusinessException {
        return call("getBook", () -> business.books().getBook(id));
    }

    @Override
    public List<BookDTO> listBooks(int collectionId) throws RemoteException, RemoteBusinessException {
        return call("listBooks", () -> business.books().listBooks(collectionId));
    }

    @Override
    public int createBook(BookDTO book) throws RemoteException, RemoteBusinessException {
        return create("createBook", book, BookDTO::getId, b -> business.books().saveBook(b));
    }

    @Override
    public void updateBook(BookDTO expected, BookDTO updated) throws RemoteException, RemoteBusinessException {
        update("updateBook", DeletionTarget.BOOK, "Book", expected, updated, BookDTO::getId,
                id -> business.books().getBook(id), BookDTO::hasSameState, b -> business.books().saveBook(b));
    }

    // ---------------------------------------------------------------- chapters

    @Override
    public ChapterDTO getChapter(int id) throws RemoteException, RemoteBusinessException {
        return call("getChapter", () -> business.chapters().getChapter(id));
    }

    @Override
    public List<ChapterDTO> listChapters(int bookId) throws RemoteException, RemoteBusinessException {
        return call("listChapters", () -> business.chapters().listChapters(bookId));
    }

    @Override
    public int createChapter(ChapterDTO chapter) throws RemoteException, RemoteBusinessException {
        return create("createChapter", chapter, ChapterDTO::getId, c -> business.chapters().saveChapter(c));
    }

    @Override
    public void updateChapter(ChapterDTO expected, ChapterDTO updated)
            throws RemoteException, RemoteBusinessException {
        update("updateChapter", DeletionTarget.CHAPTER, "Chapter", expected, updated, ChapterDTO::getId,
                id -> business.chapters().getChapter(id), ChapterDTO::hasSameState,
                c -> business.chapters().saveChapter(c));
    }

    // ---------------------------------------------------------------- Hadith

    @Override
    public HadithDTO getHadith(int id) throws RemoteException, RemoteBusinessException {
        return call("getHadith", () -> business.hadith().getHadith(id));
    }

    @Override
    public List<HadithDTO> listHadith(int chapterId) throws RemoteException, RemoteBusinessException {
        return call("listHadith", () -> business.hadith().listHadith(chapterId));
    }

    /** The Hadith and its first translation are saved together, or neither is (AR-FH-07). */
    @Override
    public int createHadith(HadithDTO hadith, TranslationDTO firstTranslation)
            throws RemoteException, RemoteBusinessException {
        return call("createHadith", () -> {
            require(hadith, "hadith", "The Hadith to create is required.");
            require(firstTranslation, "translation", "The first translation is required.");
            requireNew(hadith.getId());
            return business.hadith().createHadith(hadith, firstTranslation);
        });
    }

    @Override
    public void updateHadith(HadithDTO expected, HadithDTO updated) throws RemoteException, RemoteBusinessException {
        update("updateHadith", DeletionTarget.HADITH, "Hadith", expected, updated, HadithDTO::getId,
                id -> business.hadith().getHadith(id), HadithDTO::hasSameState,
                h -> business.hadith().updateHadith(h));
    }

    // ---------------------------------------------------------------- translations

    @Override
    public TranslationDTO getTranslation(int id) throws RemoteException, RemoteBusinessException {
        return call("getTranslation", () -> business.translations().getTranslation(id));
    }

    @Override
    public List<TranslationDTO> listTranslations(int hadithId) throws RemoteException, RemoteBusinessException {
        return call("listTranslations", () -> business.translations().listTranslations(hadithId));
    }

    @Override
    public int createTranslation(TranslationDTO translation) throws RemoteException, RemoteBusinessException {
        return create("createTranslation", translation, TranslationDTO::getId,
                t -> business.translations().saveTranslation(t));
    }

    @Override
    public void updateTranslation(TranslationDTO expected, TranslationDTO updated)
            throws RemoteException, RemoteBusinessException {
        update("updateTranslation", DeletionTarget.TRANSLATION, "Translation", expected, updated,
                TranslationDTO::getId, id -> business.translations().getTranslation(id),
                TranslationDTO::hasSameState, t -> business.translations().saveTranslation(t));
    }

    // ---------------------------------------------------------------- glossary

    @Override
    public GlossaryEntryDTO getGlossaryEntry(int id) throws RemoteException, RemoteBusinessException {
        return call("getGlossaryEntry", () -> business.glossaries().getEntry(id));
    }

    @Override
    public List<GlossaryEntryDTO> listBookEntries(int bookId) throws RemoteException, RemoteBusinessException {
        return call("listBookEntries", () -> business.glossaries().listBookEntries(bookId));
    }

    @Override
    public List<GlossaryEntryDTO> listChapterEntries(int chapterId) throws RemoteException, RemoteBusinessException {
        return call("listChapterEntries", () -> business.glossaries().listChapterEntries(chapterId));
    }

    @Override
    public int createGlossaryEntry(GlossaryEntryDTO entry) throws RemoteException, RemoteBusinessException {
        return create("createGlossaryEntry", entry, GlossaryEntryDTO::getId, e -> business.glossaries().saveEntry(e));
    }

    @Override
    public void updateGlossaryEntry(GlossaryEntryDTO expected, GlossaryEntryDTO updated)
            throws RemoteException, RemoteBusinessException {
        update("updateGlossaryEntry", DeletionTarget.GLOSSARY_ENTRY, "Glossary entry", expected, updated,
                GlossaryEntryDTO::getId, id -> business.glossaries().getEntry(id), GlossaryEntryDTO::hasSameState,
                e -> business.glossaries().saveEntry(e));
    }

    // ---------------------------------------------------------------- narrators (UC-05)

    @Override
    public NarratorDTO getNarrator(int id) throws RemoteException, RemoteBusinessException {
        return call("getNarrator", () -> business.narrators().getNarrator(id));
    }

    @Override
    public List<NarratorDTO> listNarrators() throws RemoteException, RemoteBusinessException {
        return call("listNarrators", () -> business.narrators().listNarrators());
    }

    @Override
    public int createNarrator(NarratorDTO narrator) throws RemoteException, RemoteBusinessException {
        return create("createNarrator", narrator, NarratorDTO::getId, n -> business.narrators().saveNarrator(n));
    }

    @Override
    public void updateNarrator(NarratorDTO expected, NarratorDTO updated)
            throws RemoteException, RemoteBusinessException {
        update("updateNarrator", DeletionTarget.NARRATOR, "Narrator", expected, updated, NarratorDTO::getId,
                id -> business.narrators().getNarrator(id), NarratorDTO::hasSameState,
                n -> business.narrators().saveNarrator(n));
    }

    // ---------------------------------------------------------------- topics and grades (UC-06)

    @Override
    public TopicDTO getTopic(int id) throws RemoteException, RemoteBusinessException {
        return call("getTopic", () -> business.topics().getTopic(id));
    }

    @Override
    public List<TopicDTO> listTopics() throws RemoteException, RemoteBusinessException {
        return call("listTopics", () -> business.topics().listTopics());
    }

    @Override
    public int createTopic(TopicDTO topic) throws RemoteException, RemoteBusinessException {
        return create("createTopic", topic, TopicDTO::getId, t -> business.topics().saveTopic(t));
    }

    @Override
    public void updateTopic(TopicDTO expected, TopicDTO updated) throws RemoteException, RemoteBusinessException {
        update("updateTopic", DeletionTarget.TOPIC, "Topic", expected, updated, TopicDTO::getId,
                id -> business.topics().getTopic(id), TopicDTO::hasSameState, t -> business.topics().saveTopic(t));
    }

    @Override
    public GradeDefinitionDTO getGradeDefinition(int id) throws RemoteException, RemoteBusinessException {
        return call("getGradeDefinition", () -> business.grades().getGradeDefinition(id));
    }

    @Override
    public List<GradeDefinitionDTO> listGradeDefinitions() throws RemoteException, RemoteBusinessException {
        return call("listGradeDefinitions", () -> business.grades().listGradeDefinitions());
    }

    @Override
    public int createGradeDefinition(GradeDefinitionDTO grade) throws RemoteException, RemoteBusinessException {
        return create("createGradeDefinition", grade, GradeDefinitionDTO::getId,
                g -> business.grades().saveGradeDefinition(g));
    }

    @Override
    public void updateGradeDefinition(GradeDefinitionDTO expected, GradeDefinitionDTO updated)
            throws RemoteException, RemoteBusinessException {
        update("updateGradeDefinition", DeletionTarget.GRADE_DEFINITION, "Grade definition", expected, updated,
                GradeDefinitionDTO::getId, id -> business.grades().getGradeDefinition(id),
                GradeDefinitionDTO::hasSameState, g -> business.grades().saveGradeDefinition(g));
    }

    // ---------------------------------------------------------------- Hadith metadata (UC-07)

    @Override
    public HadithNarratorDTO getHadithNarrator(int id) throws RemoteException, RemoteBusinessException {
        return call("getHadithNarrator", () -> business.hadithNarrators().getHadithNarrator(id));
    }

    @Override
    public List<HadithNarratorDTO> listHadithNarrators(int hadithId) throws RemoteException, RemoteBusinessException {
        return call("listHadithNarrators", () -> business.hadithNarrators().listHadithNarrators(hadithId));
    }

    @Override
    public int createHadithNarrator(HadithNarratorDTO association) throws RemoteException, RemoteBusinessException {
        return create("createHadithNarrator", association, HadithNarratorDTO::getId,
                a -> business.hadithNarrators().saveHadithNarrator(a));
    }

    @Override
    public void updateHadithNarrator(HadithNarratorDTO expected, HadithNarratorDTO updated)
            throws RemoteException, RemoteBusinessException {
        update("updateHadithNarrator", DeletionTarget.HADITH_NARRATOR, "Hadith narrator link", expected, updated,
                HadithNarratorDTO::getId, id -> business.hadithNarrators().getHadithNarrator(id),
                HadithNarratorDTO::hasSameState, a -> business.hadithNarrators().saveHadithNarrator(a));
    }

    @Override
    public HadithTopicDTO getHadithTopic(int id) throws RemoteException, RemoteBusinessException {
        return call("getHadithTopic", () -> business.hadithTopics().getHadithTopic(id));
    }

    @Override
    public List<HadithTopicDTO> listHadithTopics(int hadithId) throws RemoteException, RemoteBusinessException {
        return call("listHadithTopics", () -> business.hadithTopics().listHadithTopics(hadithId));
    }

    @Override
    public int createHadithTopic(HadithTopicDTO association) throws RemoteException, RemoteBusinessException {
        return create("createHadithTopic", association, HadithTopicDTO::getId,
                a -> business.hadithTopics().saveHadithTopic(a));
    }

    @Override
    public void updateHadithTopic(HadithTopicDTO expected, HadithTopicDTO updated)
            throws RemoteException, RemoteBusinessException {
        update("updateHadithTopic", DeletionTarget.HADITH_TOPIC, "Hadith topic link", expected, updated,
                HadithTopicDTO::getId, id -> business.hadithTopics().getHadithTopic(id),
                HadithTopicDTO::hasSameState, a -> business.hadithTopics().saveHadithTopic(a));
    }

    @Override
    public HadithGradeDTO getHadithGrade(int id) throws RemoteException, RemoteBusinessException {
        return call("getHadithGrade", () -> business.hadithGrades().getHadithGrade(id));
    }

    @Override
    public List<HadithGradeDTO> listHadithGrades(int hadithId) throws RemoteException, RemoteBusinessException {
        return call("listHadithGrades", () -> business.hadithGrades().listHadithGrades(hadithId));
    }

    @Override
    public int createHadithGrade(HadithGradeDTO association) throws RemoteException, RemoteBusinessException {
        return create("createHadithGrade", association, HadithGradeDTO::getId,
                a -> business.hadithGrades().saveHadithGrade(a));
    }

    @Override
    public void updateHadithGrade(HadithGradeDTO expected, HadithGradeDTO updated)
            throws RemoteException, RemoteBusinessException {
        update("updateHadithGrade", DeletionTarget.HADITH_GRADE, "Hadith grade link", expected, updated,
                HadithGradeDTO::getId, id -> business.hadithGrades().getHadithGrade(id),
                HadithGradeDTO::hasSameState, a -> business.hadithGrades().saveHadithGrade(a));
    }

    // ---------------------------------------------------------------- deletion

    @Override
    public DeletionPreviewDTO previewDeletion(DeletionTarget target, int recordId)
            throws RemoteException, RemoteBusinessException {
        return call("previewDeletion", () -> {
            Deletion deletion = deletionFor(target);
            requireExisting(deletion, recordId);
            DeletionImpactDTO[] impact = new DeletionImpactDTO[1];
            // Ask the business object for its impact and answer "no": nothing is deleted, and the
            // impact is calculated exactly as the real deletion will calculate it.
            deletion.delete(recordId, seen -> {
                impact[0] = seen;
                return false;
            });
            if (impact[0] == null) {
                throw new RecordNotFoundException(deletion.label, recordId);
            }
            String token = deletions.put(new PendingDeletion(target, recordId, impact[0]));
            return new DeletionPreviewDTO(target, recordId, impact[0], token);
        });
    }

    @Override
    public void confirmDeletion(String confirmationToken) throws RemoteException, RemoteBusinessException {
        call("confirmDeletion", () -> {
            if (confirmationToken == null || confirmationToken.isBlank()) {
                throw new ValidationException("confirmationToken", TOKEN_MESSAGE);
            }
            PendingDeletion pending = deletions.take(confirmationToken);
            if (pending == null) {
                throw new ValidationException("confirmationToken", TOKEN_MESSAGE);
            }
            Deletion deletion = deletionFor(pending.target);
            synchronized (locks.of(pending.target.name(), pending.recordId)) {
                boolean[] changed = new boolean[1];
                boolean deleted = deletion.delete(pending.recordId, now -> {
                    if (sameImpact(now, pending.impact)) {
                        return true;
                    }
                    changed[0] = true;
                    return false;
                });
                if (changed[0]) {
                    throw failure(FailureCode.LINKS_CHANGED, LINKS_CHANGED_MESSAGE);
                }
                if (!deleted) {
                    throw new RecordNotFoundException(deletion.label, pending.recordId);
                }
            }
            return null;
        });
    }

    // ---------------------------------------------------------------- reader (UC-08)

    @Override
    public List<BrowseRow> browseCollections() throws RemoteException, RemoteBusinessException {
        return call("browseCollections", () -> business.reader().collectionRows());
    }

    @Override
    public List<BrowseRow> browseBooks(int collectionId) throws RemoteException, RemoteBusinessException {
        return call("browseBooks", () -> business.reader().bookRows(collectionId));
    }

    @Override
    public List<BrowseRow> browseChapters(int bookId) throws RemoteException, RemoteBusinessException {
        return call("browseChapters", () -> business.reader().chapterRows(bookId));
    }

    @Override
    public List<BrowseRow> browseHadith(int chapterId) throws RemoteException, RemoteBusinessException {
        return call("browseHadith", () -> business.reader().hadithRows(chapterId));
    }

    @Override
    public List<GlossaryEntryDTO> getBookGlossary(int bookId) throws RemoteException, RemoteBusinessException {
        return call("getBookGlossary", () -> business.reader().bookGlossary(bookId));
    }

    @Override
    public List<GlossaryEntryDTO> getChapterGlossary(int chapterId) throws RemoteException, RemoteBusinessException {
        return call("getChapterGlossary", () -> business.reader().chapterGlossary(chapterId));
    }

    // ---------------------------------------------------------------- details (UC-11) and daily (UC-12)

    @Override
    public HadithDetailsDTO getHadithDetails(int hadithId) throws RemoteException, RemoteBusinessException {
        return call("getHadithDetails", () -> business.hadithDetails().getDetails(hadithId));
    }

    /**
     * The server's daily selection. One request at a time, so the first request of a new day makes
     * the selection and every other client, however close in time, reads that same one.
     */
    @Override
    public DailyHadithViewDTO getDailyHadith() throws RemoteException, RemoteBusinessException {
        return call("getDailyHadith", () -> {
            synchronized (dailyLock) {
                return business.dailyHadith().getDailyHadith();
            }
        });
    }

    @Override
    public LocalDate getServerDate() throws RemoteException, RemoteBusinessException {
        return call("getServerDate", () -> business.dailyHadith().currentDate());
    }

    // ---------------------------------------------------------------- search (UC-09) and filters (UC-10)

    @Override
    public SearchResultDTO searchText(String query) throws RemoteException, RemoteBusinessException {
        return call("searchText", () -> remember(business.search().searchText(query)));
    }

    @Override
    public List<String> availableLanguages(int hadithId) throws RemoteException, RemoteBusinessException {
        return call("availableLanguages", () -> business.search().availableLanguages(hadithId));
    }

    @Override
    public SearchResultDTO findSimilar(int sourceHadithId, String language)
            throws RemoteException, RemoteBusinessException {
        return call("findSimilar", () -> remember(business.search().findSimilar(sourceHadithId, language)));
    }

    @Override
    public List<HadithSummaryDTO> filterHadith(HadithFilterCriteria criteria)
            throws RemoteException, RemoteBusinessException {
        return call("filterHadith", () -> {
            require(criteria, "filters", "Filter criteria are required.");
            return business.filter().filter(criteria);
        });
    }

    /** Filters a remembered search result set; its original rows, scores and order stay authoritative. */
    @Override
    public List<HadithSummaryDTO> filterSearchResults(String contextId, HadithFilterCriteria criteria,
            boolean originalOrder) throws RemoteException, RemoteBusinessException {
        return call("filterSearchResults", () -> {
            require(criteria, "filters", "Filter criteria are required.");
            List<HadithSummaryDTO> rows = searches.get(contextId);
            if (rows == null) {
                throw failure(FailureCode.NOT_FOUND, SEARCH_EXPIRED_MESSAGE);
            }
            return business.filter().filter(criteria, rows, originalOrder);
        });
    }

    // ---------------------------------------------------------------- helpers

    @FunctionalInterface
    private interface Work<T> {
        T run() throws Exception;
    }

    /** Runs one business task and translates any failure (AR-SV-07, NFR-RL-03). */
    private <T> T call(String operation, Work<T> work) throws RemoteBusinessException {
        try {
            return work.run();
        } catch (RemoteBusinessException e) {
            throw e;
        } catch (Exception e) {
            throw failures.translate(operation, e);
        }
    }

    private <D> int create(String operation, D dto, ToIntFunction<D> id, ToIntFunction<D> save)
            throws RemoteBusinessException {
        return call(operation, () -> {
            require(dto, "record", "The record to create is required.");
            requireNew(id.applyAsInt(dto));
            return save.applyAsInt(dto);
        });
    }

    /**
     * Saves {@code updated} only if the stored record still has the {@code expected} state. The check
     * and the save run under the record's lock, so two clients cannot both pass the check.
     */
    private <D> void update(String operation, DeletionTarget kind, String label, D expected, D updated,
            ToIntFunction<D> id, IntFunction<D> load, BiPredicate<D, D> sameState, Consumer<D> save)
            throws RemoteBusinessException {
        call(operation, () -> {
            require(expected, "expected", "The record as you last saw it is required.");
            require(updated, "record", "The changed record is required.");
            int key = id.applyAsInt(expected);
            if (key <= 0 || key != id.applyAsInt(updated)) {
                throw new ValidationException("id", "The record to update is not identified correctly.");
            }
            synchronized (locks.of(kind.name(), key)) {
                D current = load.apply(key);
                if (current == null) {
                    throw new RecordNotFoundException(label, key);
                }
                if (!sameState.test(current, expected)) {
                    throw failure(FailureCode.CONFLICT, CONFLICT_MESSAGE);
                }
                save.accept(updated);
            }
            return null;
        });
    }

    private SearchResultDTO remember(List<HadithSummaryDTO> rows) {
        List<HadithSummaryDTO> copy = List.copyOf(rows);
        return new SearchResultDTO(searches.put(copy), copy);
    }

    private static void require(Object value, String field, String message) {
        if (value == null) {
            throw new ValidationException(field, message);
        }
    }

    private static void requireNew(int id) {
        if (id != 0) {
            throw new ValidationException("id", "A new record must not have an id yet.");
        }
    }

    private Deletion deletionFor(DeletionTarget target) {
        Deletion deletion = target == null ? null : deletionTargets.get(target);
        if (deletion == null) {
            throw new ValidationException("target", "Choose what kind of record to delete.");
        }
        return deletion;
    }

    private static void requireExisting(Deletion deletion, int recordId) {
        if (recordId <= 0 || deletion.load.apply(recordId) == null) {
            throw new RecordNotFoundException(deletion.label, Math.max(recordId, 0));
        }
    }

    private static boolean sameImpact(DeletionImpactDTO a, DeletionImpactDTO b) {
        return a != null && b != null
                && a.getBooks() == b.getBooks()
                && a.getChapters() == b.getChapters()
                && a.getGlossaryEntries() == b.getGlossaryEntries()
                && a.getHadith() == b.getHadith()
                && a.getTranslations() == b.getTranslations()
                && a.getHadithAssociations() == b.getHadithAssociations();
    }

    private static RemoteBusinessException failure(FailureCode code, String message) {
        return new RemoteBusinessException(new FailureDTO(code, message));
    }

    /** Which business object deletes each kind of record, and how to check that one exists. */
    private void registerDeletions() {
        add(DeletionTarget.COLLECTION, "Collection", id -> business.collections().getCollection(id),
                (id, c) -> business.collections().deleteCollection(id, c));
        add(DeletionTarget.BOOK, "Book", id -> business.books().getBook(id),
                (id, c) -> business.books().deleteBook(id, c));
        add(DeletionTarget.CHAPTER, "Chapter", id -> business.chapters().getChapter(id),
                (id, c) -> business.chapters().deleteChapter(id, c));
        add(DeletionTarget.HADITH, "Hadith", id -> business.hadith().getHadith(id),
                (id, c) -> business.hadith().deleteHadith(id, c));
        add(DeletionTarget.TRANSLATION, "Translation", id -> business.translations().getTranslation(id),
                (id, c) -> business.translations().deleteTranslation(id, c));
        add(DeletionTarget.GLOSSARY_ENTRY, "Glossary entry", id -> business.glossaries().getEntry(id),
                (id, c) -> business.glossaries().deleteEntry(id, c));
        add(DeletionTarget.NARRATOR, "Narrator", id -> business.narrators().getNarrator(id),
                (id, c) -> business.narrators().deleteNarrator(id, c));
        add(DeletionTarget.TOPIC, "Topic", id -> business.topics().getTopic(id),
                (id, c) -> business.topics().deleteTopic(id, c));
        add(DeletionTarget.GRADE_DEFINITION, "Grade definition", id -> business.grades().getGradeDefinition(id),
                (id, c) -> business.grades().deleteGradeDefinition(id, c));
        add(DeletionTarget.HADITH_NARRATOR, "Hadith narrator link",
                id -> business.hadithNarrators().getHadithNarrator(id),
                (id, c) -> business.hadithNarrators().deleteHadithNarrator(id, c));
        add(DeletionTarget.HADITH_TOPIC, "Hadith topic link", id -> business.hadithTopics().getHadithTopic(id),
                (id, c) -> business.hadithTopics().deleteHadithTopic(id, c));
        add(DeletionTarget.HADITH_GRADE, "Hadith grade link", id -> business.hadithGrades().getHadithGrade(id),
                (id, c) -> business.hadithGrades().deleteHadithGrade(id, c));
    }

    private void add(DeletionTarget target, String label, IntFunction<Object> load, Deleter deleter) {
        deletionTargets.put(target, new Deletion(label, load, deleter));
    }

    @FunctionalInterface
    private interface Deleter {
        boolean delete(int id, IConfirmer confirmer);
    }

    private static final class Deletion {
        private final String label;
        private final IntFunction<Object> load;
        private final Deleter deleter;

        private Deletion(String label, IntFunction<Object> load, Deleter deleter) {
            this.label = label;
            this.load = load;
            this.deleter = deleter;
        }

        boolean delete(int id, IConfirmer confirmer) {
            return deleter.delete(id, confirmer);
        }
    }

    /** What a preview promised, held until the matching confirmation or until it expires. */
    private static final class PendingDeletion {
        private final DeletionTarget target;
        private final int recordId;
        private final DeletionImpactDTO impact;

        private PendingDeletion(DeletionTarget target, int recordId, DeletionImpactDTO impact) {
            this.target = target;
            this.recordId = recordId;
            this.impact = impact;
        }
    }
}
