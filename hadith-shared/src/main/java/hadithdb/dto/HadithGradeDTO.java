package hadithdb.dto;

import java.io.Serializable;
import java.util.Objects;

public class HadithGradeDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private int id;
    private int hadithId;
    private int gradeId;
    private String gradingAuthority;
    private String citation;

    public HadithGradeDTO()
    {
    }

    public HadithGradeDTO(int id, int hadithId, int gradeId, String gradingAuthority, String citation)
    {
        this.id = id;
        this.hadithId = hadithId;
        this.gradeId = gradeId;
        this.gradingAuthority = gradingAuthority;
        this.citation = citation;
    }

    /** Creates an independent snapshot without changing any field values. */
    public HadithGradeDTO(HadithGradeDTO source) {
        this(Objects.requireNonNull(source, "Source is required.").getId(),
                source.getHadithId(),
                source.getGradeId(),
                source.getGradingAuthority(),
                source.getCitation());
    }

    /** Compares all stored DTO fields exactly, including optional values. */
    public boolean hasSameState(HadithGradeDTO other) {
        return other != null
                && id == other.id
                && hadithId == other.hadithId
                && gradeId == other.gradeId
                && Objects.equals(gradingAuthority, other.gradingAuthority)
                && Objects.equals(citation, other.citation);
    }

    public int getId()
    {
        return id;
    }

    public void setId(int id)
    {
        this.id = id;
    }

    public int getHadithId()
    {
        return hadithId;
    }

    public void setHadithId(int hadithId)
    {
        this.hadithId = hadithId;
    }

    public int getGradeId()
    {
        return gradeId;
    }

    public void setGradeId(int gradeId)
    {
        this.gradeId = gradeId;
    }

    public String getGradingAuthority()
    {
        return gradingAuthority;
    }

    public void setGradingAuthority(String gradingAuthority)
    {
        this.gradingAuthority = gradingAuthority;
    }

    public String getCitation()
    {
        return citation;
    }

    public void setCitation(String citation)
    {
        this.citation = citation;
    }
}
