package hadithdb.remote;

import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;

import hadithdb.dto.BookDTO;
import hadithdb.dto.BrowseRow;
import hadithdb.dto.ChapterDTO;
import hadithdb.dto.CollectionDTO;
import hadithdb.dto.ContractVersionDTO;
import hadithdb.dto.GlossaryEntryDTO;
import hadithdb.dto.GradeDefinitionDTO;
import hadithdb.dto.HadithDTO;
import hadithdb.dto.HadithFilterCriteria;
import hadithdb.dto.HadithGradeDTO;
import hadithdb.dto.HadithNarratorDTO;
import hadithdb.dto.HadithSummaryDTO;
import hadithdb.dto.HadithTopicDTO;
import hadithdb.dto.NarratorDTO;
import hadithdb.dto.SearchResultDTO;
import hadithdb.dto.TopicDTO;
import hadithdb.dto.TranslationDTO;

import java.time.LocalDate;

import hadithdb.dto.DailyHadithViewDTO;
import hadithdb.dto.HadithDetailsDTO;


import hadithdb.dto.DeletionPreviewDTO;
import hadithdb.dto.DeletionTarget;
/**
 * Shared remote business contract for the Hadith Database.
 */
public interface IRemoteHadithFacade extends Remote {

    // Contract version

    ContractVersionDTO getContractVersion()
            throws RemoteException;


    // Collection administration

    CollectionDTO getCollection(int id)
            throws RemoteException, RemoteBusinessException;

    List<CollectionDTO> listCollections()
            throws RemoteException, RemoteBusinessException;

    int createCollection(CollectionDTO collection)
            throws RemoteException, RemoteBusinessException;


    // Administration updates

    void updateCollection(
            CollectionDTO expected, CollectionDTO updated)
            throws RemoteException, RemoteBusinessException;

    void updateBook(
            BookDTO expected, BookDTO updated)
            throws RemoteException, RemoteBusinessException;

    void updateChapter(
            ChapterDTO expected, ChapterDTO updated)
            throws RemoteException, RemoteBusinessException;

    void updateHadith(
            HadithDTO expected, HadithDTO updated)
            throws RemoteException, RemoteBusinessException;

    void updateTranslation(
            TranslationDTO expected, TranslationDTO updated)
            throws RemoteException, RemoteBusinessException;

    void updateGlossaryEntry(
            GlossaryEntryDTO expected, GlossaryEntryDTO updated)
            throws RemoteException, RemoteBusinessException;


    // Deletion preview and confirmation

    DeletionPreviewDTO previewDeletion(
            DeletionTarget target, int recordId)
            throws RemoteException, RemoteBusinessException;

    void confirmDeletion(String confirmationToken)
            throws RemoteException, RemoteBusinessException;
    
    // Metadata definition updates — UC-05 and UC-06

    void updateNarrator(
            NarratorDTO expected, NarratorDTO updated)
            throws RemoteException, RemoteBusinessException;

    void updateTopic(
            TopicDTO expected, TopicDTO updated)
            throws RemoteException, RemoteBusinessException;

    void updateGradeDefinition(
            GradeDefinitionDTO expected,
            GradeDefinitionDTO updated)
            throws RemoteException, RemoteBusinessException;


    // Metadata association updates — UC-07

    void updateHadithNarrator(
            HadithNarratorDTO expected,
            HadithNarratorDTO updated)
            throws RemoteException, RemoteBusinessException;

    void updateHadithTopic(
            HadithTopicDTO expected,
            HadithTopicDTO updated)
            throws RemoteException, RemoteBusinessException;

    void updateHadithGrade(
            HadithGradeDTO expected,
            HadithGradeDTO updated)
            throws RemoteException, RemoteBusinessException;
    
    // Book administration

    BookDTO getBook(int id)
            throws RemoteException, RemoteBusinessException;

    List<BookDTO> listBooks(int collectionId)
            throws RemoteException, RemoteBusinessException;

    int createBook(BookDTO book)
            throws RemoteException, RemoteBusinessException;


    // Chapter administration

    ChapterDTO getChapter(int id)
            throws RemoteException, RemoteBusinessException;

    List<ChapterDTO> listChapters(int bookId)
            throws RemoteException, RemoteBusinessException;

    int createChapter(ChapterDTO chapter)
            throws RemoteException, RemoteBusinessException;


    // Hadith administration

    HadithDTO getHadith(int id)
            throws RemoteException, RemoteBusinessException;

    List<HadithDTO> listHadith(int chapterId)
            throws RemoteException, RemoteBusinessException;

    int createHadith(HadithDTO hadith,
                     TranslationDTO firstTranslation)
            throws RemoteException, RemoteBusinessException;


    // Translation administration

    TranslationDTO getTranslation(int id)
            throws RemoteException, RemoteBusinessException;

    List<TranslationDTO> listTranslations(int hadithId)
            throws RemoteException, RemoteBusinessException;

    int createTranslation(TranslationDTO translation)
            throws RemoteException, RemoteBusinessException;


    // Glossary administration

    GlossaryEntryDTO getGlossaryEntry(int id)
            throws RemoteException, RemoteBusinessException;

    List<GlossaryEntryDTO> listBookEntries(int bookId)
            throws RemoteException, RemoteBusinessException;

    List<GlossaryEntryDTO> listChapterEntries(int chapterId)
            throws RemoteException, RemoteBusinessException;

    int createGlossaryEntry(GlossaryEntryDTO entry)
            throws RemoteException, RemoteBusinessException;


    // Narrator administration — UC-05

    NarratorDTO getNarrator(int id)
            throws RemoteException, RemoteBusinessException;

    List<NarratorDTO> listNarrators()
            throws RemoteException, RemoteBusinessException;

    int createNarrator(NarratorDTO narrator)
            throws RemoteException, RemoteBusinessException;


    // Topic administration — UC-06

    TopicDTO getTopic(int id)
            throws RemoteException, RemoteBusinessException;

    List<TopicDTO> listTopics()
            throws RemoteException, RemoteBusinessException;

    int createTopic(TopicDTO topic)
            throws RemoteException, RemoteBusinessException;


    // Authenticity-grade administration — UC-06

    GradeDefinitionDTO getGradeDefinition(int id)
            throws RemoteException, RemoteBusinessException;

    List<GradeDefinitionDTO> listGradeDefinitions()
            throws RemoteException, RemoteBusinessException;

    int createGradeDefinition(GradeDefinitionDTO grade)
            throws RemoteException, RemoteBusinessException;


    // Hadith narrator associations — UC-07

    HadithNarratorDTO getHadithNarrator(int id)
            throws RemoteException, RemoteBusinessException;

    List<HadithNarratorDTO> listHadithNarrators(int hadithId)
            throws RemoteException, RemoteBusinessException;

    int createHadithNarrator(HadithNarratorDTO association)
            throws RemoteException, RemoteBusinessException;


    // Hadith topic associations — UC-07

    HadithTopicDTO getHadithTopic(int id)
            throws RemoteException, RemoteBusinessException;

    List<HadithTopicDTO> listHadithTopics(int hadithId)
            throws RemoteException, RemoteBusinessException;

    int createHadithTopic(HadithTopicDTO association)
            throws RemoteException, RemoteBusinessException;


    // Hadith grade associations — UC-07

    HadithGradeDTO getHadithGrade(int id)
            throws RemoteException, RemoteBusinessException;

    List<HadithGradeDTO> listHadithGrades(int hadithId)
            throws RemoteException, RemoteBusinessException;

    int createHadithGrade(HadithGradeDTO association)
            throws RemoteException, RemoteBusinessException;


    // Hierarchical browsing — UC-08

    List<BrowseRow> browseCollections()
            throws RemoteException, RemoteBusinessException;

    List<BrowseRow> browseBooks(int collectionId)
            throws RemoteException, RemoteBusinessException;

    List<BrowseRow> browseChapters(int bookId)
            throws RemoteException, RemoteBusinessException;

    List<BrowseRow> browseHadith(int chapterId)
            throws RemoteException, RemoteBusinessException;


    // Reader glossary retrieval — UC-08

    List<GlossaryEntryDTO> getBookGlossary(int bookId)
            throws RemoteException, RemoteBusinessException;

    List<GlossaryEntryDTO> getChapterGlossary(int chapterId)
            throws RemoteException, RemoteBusinessException;
    
    // Hadith details — UC-11

    HadithDetailsDTO getHadithDetails(int hadithId)
            throws RemoteException, RemoteBusinessException;


    // Hadith of the Day — UC-12

    DailyHadithViewDTO getDailyHadith()
            throws RemoteException, RemoteBusinessException;

    LocalDate getServerDate()
            throws RemoteException, RemoteBusinessException;


    // Text and similarity search — UC-09

    SearchResultDTO searchText(String query)
            throws RemoteException, RemoteBusinessException;

    List<String> availableLanguages(int hadithId)
            throws RemoteException, RemoteBusinessException;

    SearchResultDTO findSimilar(int sourceHadithId,
                               String language)
            throws RemoteException, RemoteBusinessException;


    // Filtering and sorting — UC-10

    List<HadithSummaryDTO> filterHadith(
            HadithFilterCriteria criteria)
            throws RemoteException, RemoteBusinessException;

    List<HadithSummaryDTO> filterSearchResults(
            String contextId,
            HadithFilterCriteria criteria,
            boolean originalOrder)
            throws RemoteException, RemoteBusinessException;
}