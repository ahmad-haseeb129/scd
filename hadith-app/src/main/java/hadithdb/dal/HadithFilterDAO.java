package hadithdb.dal;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

import hadithdb.dto.HadithFilterCriteria;
import hadithdb.dto.SearchRecordDTO;
import hadithdb.exception.DataAccessException;

/** Applies compatible metadata constraints in a single read-only query (UC-10). */
public class HadithFilterDAO implements IHadithFilterDAO
{
    private static final Logger LOG = Logger.getLogger(HadithFilterDAO.class.getName());

    @Override
    public List<SearchRecordDTO> findMatchingHadith(HadithFilterCriteria criteria)
    {
        Objects.requireNonNull(criteria, "criteria");
        if (criteria.hasBaseSet() && criteria.getBaseHadithIds().isEmpty())
        {
            return new ArrayList<>();
        }

        StringBuilder sql = new StringBuilder("SELECT h.id, h.hadith_number, h.source_reference, h.arabic_text, "
                + "c.name AS collection_name, b.book_number, b.title AS book_title, "
                + "ch.chapter_number, ch.title AS chapter_title "
                + "FROM hadith h JOIN chapter ch ON ch.id = h.chapter_id "
                + "JOIN book b ON b.id = ch.book_id JOIN collection c ON c.id = b.collection_id WHERE 1 = 1");
        List<Integer> parameters = new ArrayList<>();
        addFilter(sql, parameters, "c.id = ?", criteria.getCollectionId());
        addFilter(sql, parameters, "b.id = ?", criteria.getBookId());
        addFilter(sql, parameters, "ch.id = ?", criteria.getChapterId());
        addFilter(sql, parameters, "EXISTS (SELECT 1 FROM hadith_narrator hn "
                + "WHERE hn.hadith_id = h.id AND hn.narrator_id = ?)", criteria.getNarratorId());
        addFilter(sql, parameters, "EXISTS (SELECT 1 FROM hadith_topic ht "
                + "WHERE ht.hadith_id = h.id AND ht.topic_id = ?)", criteria.getTopicId());
        addFilter(sql, parameters, "EXISTS (SELECT 1 FROM hadith_grade hg "
                + "WHERE hg.hadith_id = h.id AND hg.grade_id = ?)", criteria.getGradeId());

        if (criteria.hasBaseSet())
        {
            List<Integer> ids = new ArrayList<>(new LinkedHashSet<>(criteria.getBaseHadithIds()));
            sql.append(" AND h.id IN (")
                    .append(String.join(", ", Collections.nCopies(ids.size(), "?"))).append(")");
            parameters.addAll(ids);
        }

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql.toString()))
        {
            for (int i = 0; i < parameters.size(); i++)
            {
                statement.setInt(i + 1, parameters.get(i));
            }
            try (ResultSet rows = statement.executeQuery())
            {
                List<SearchRecordDTO> records = new ArrayList<>();
                while (rows.next())
                {
                    records.add(new SearchRecordDTO(rows.getInt("id"), rows.getString("hadith_number"),
                            rows.getString("source_reference"), rows.getString("arabic_text"),
                            rows.getString("collection_name"), rows.getInt("book_number"),
                            rows.getString("book_title"), rows.getInt("chapter_number"),
                            rows.getString("chapter_title")));
                }
                return records;
            }
        }
        catch (SQLException e)
        {
            String message = "Could not filter the Hadith records.";
            LOG.log(Level.SEVERE, message, e);
            throw new DataAccessException(message + " Please check that the database is running and try again.", e);
        }
    }

    private static void addFilter(StringBuilder sql, List<Integer> parameters, String condition, int id)
    {
        if (id > 0)
        {
            sql.append(" AND ").append(condition);
            parameters.add(id);
        }
    }
}
