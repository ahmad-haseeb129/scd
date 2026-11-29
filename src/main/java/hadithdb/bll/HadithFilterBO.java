package hadithdb.bll;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.HashSet;
import java.util.Set;

import hadithdb.dal.IDALFacade;
import hadithdb.dto.BookDTO;
import hadithdb.dto.ChapterDTO;
import hadithdb.dto.HadithFilterCriteria;
import hadithdb.dto.HadithSummaryDTO;
import hadithdb.dto.SearchRecordDTO;

/** Read-only filtering and ordering of reader results (UC-10). */
public class HadithFilterBO
{
    private final IDALFacade dal;

    public HadithFilterBO(IDALFacade dal)
    {
        this.dal = Objects.requireNonNull(dal, "dal");
    }

    /** Filter database records and construct summary rows in the requested order. */
    public List<HadithSummaryDTO> filter(HadithFilterCriteria criteria)
    {
        validate(criteria);
        List<HadithSummaryDTO> result = new ArrayList<>();
        if (criteria.hasBaseSet() && criteria.getBaseHadithIds().isEmpty()) return result;
        for (SearchRecordDTO row : HadithOrdering.sorted(dal.findMatchingHadith(criteria), criteria.getSortOrder()))
        {
            result.add(summary(row));
        }
        return result;
    }

    /**
     * Filter a current result set. Its original rows are authoritative: the base IDs are
     * derived from them, never from the already filtered display. Reuse the original rows
     * to preserve scores, matched languages and previews. Use originalOrder until the
     * reader explicitly selects a sort option.
     */
    public List<HadithSummaryDTO> filter(HadithFilterCriteria criteria,
            List<HadithSummaryDTO> originalRows, boolean originalOrder)
    {
        Objects.requireNonNull(originalRows, "originalRows");
        validate(criteria);
        Map<Integer, HadithSummaryDTO> originals = new LinkedHashMap<>();
        for (HadithSummaryDTO row : originalRows)
        {
            originals.putIfAbsent(row.getHadithId(), row);
        }
        List<HadithSummaryDTO> result = new ArrayList<>();
        if (originals.isEmpty()) return result;
        if (!criteria.isFiltered() && originalOrder) return new ArrayList<>(originals.values());
        HadithFilterCriteria scoped = criteria.toBuilder()
                .baseHadithIds(new ArrayList<>(originals.keySet())).build();
        List<SearchRecordDTO> matches = dal.findMatchingHadith(scoped);
        Set<Integer> included = new HashSet<>();
        if (originalOrder)
        {
            for (SearchRecordDTO row : matches) included.add(row.getHadithId());
            for (HadithSummaryDTO row : originals.values())
            {
                if (included.contains(row.getHadithId())) result.add(row);
            }
        }
        else
        {
            for (SearchRecordDTO row : HadithOrdering.sorted(matches, scoped.getSortOrder()))
            {
                HadithSummaryDTO original = originals.get(row.getHadithId());
                if (original != null && included.add(row.getHadithId())) result.add(original);
            }
        }
        return result;
    }

    private void validate(HadithFilterCriteria c)
    {
        if (c == null) throw new ValidationException("filters", "Filter criteria are required.");
        if (c.getCollectionId() > 0 && !dal.collectionExists(c.getCollectionId()))
            throw new ValidationException("collection", "Select an existing collection.");
        if (c.getBookId() > 0)
        {
            BookDTO book = dal.getBookById(c.getBookId());
            if (book == null || c.getCollectionId() == 0 || book.getCollectionId() != c.getCollectionId())
                throw new ValidationException("book", "Select a book in the selected collection.");
        }
        if (c.getChapterId() > 0)
        {
            ChapterDTO chapter = dal.getChapterById(c.getChapterId());
            if (chapter == null || c.getBookId() == 0 || chapter.getBookId() != c.getBookId())
                throw new ValidationException("chapter", "Select a chapter in the selected book.");
        }
        if (c.getNarratorId() > 0 && !dal.narratorExists(c.getNarratorId()))
            throw new ValidationException("narrator", "Select an existing narrator.");
        if (c.getTopicId() > 0 && !dal.topicExists(c.getTopicId()))
            throw new ValidationException("topic", "Select an existing topic.");
        if (c.getGradeId() > 0 && !dal.gradeDefinitionExists(c.getGradeId()))
            throw new ValidationException("grade", "Select an existing authenticity grade.");
    }

    private static HadithSummaryDTO summary(SearchRecordDTO row)
    {
        String location = HadithSearchBO.location(row);
        return new HadithSummaryDTO(row.getHadithId(), row.getHadithNumber(), row.getSourceReference(),
                location, ReaderBO.preview(row.getArabicText()), "", null, "");
    }
}
