package hadithdb.dal;

import java.util.List;

import hadithdb.dto.HadithFilterCriteria;
import hadithdb.dto.SearchRecordDTO;

/** Read-only metadata filtering for UC-10. Sorting is the business layer's responsibility. */
public interface IHadithFilterDAO
{
    /**
     * Returns one record per matching Hadith, satisfying all active filters and the optional
     * base set. Null base ids mean unrestricted; empty base ids mean no matches.
     * The returned order is not part of this contract. Criteria must not be null.
     */
    List<SearchRecordDTO> findMatchingHadith(HadithFilterCriteria criteria);
}
