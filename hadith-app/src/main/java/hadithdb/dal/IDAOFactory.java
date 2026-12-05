
package hadithdb.dal;

public interface IDAOFactory {

    ICollectionDAO createCollectionDAO();

    IBookDAO createBookDAO();

    IChapterDAO createChapterDAO();

    IHadithDAO createHadithDAO();

    ITranslationDAO createTranslationDAO();

    IGlossaryDAO createGlossaryDAO();

    IDeletionImpactDAO createDeletionImpactDAO();

    ITopicDAO createTopicDAO();

    IGradeDefinitionDAO createGradeDefinitionDAO();

    IClassificationImpactDAO createClassificationImpactDAO();

    INarratorDAO createNarratorDAO();

    IHadithNarratorDAO createHadithNarratorDAO();

    IHadithTopicDAO createHadithTopicDAO();

    IHadithGradeDAO createHadithGradeDAO();
    
    IDailyHadithDAO createDailyHadithDAO();

    IHadithDetailsDAO createHadithDetailsDAO();

    ISearchDAO createSearchDAO();

    IHadithFilterDAO createHadithFilterDAO();
}
