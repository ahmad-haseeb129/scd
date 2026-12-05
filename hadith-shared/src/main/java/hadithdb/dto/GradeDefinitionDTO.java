package hadithdb.dto;

import java.io.Serializable;
import java.util.Objects;

public class GradeDefinitionDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private int id;
    private String label;
    private String urduExplanation;

    public GradeDefinitionDTO()
    {
    }

    public GradeDefinitionDTO(int id, String label, String urduExplanation)
    {
        this.id = id;
        this.label = label;
        this.urduExplanation = urduExplanation;
    }

    /** Creates an independent snapshot without changing any field values. */
    public GradeDefinitionDTO(GradeDefinitionDTO source) {
        this(Objects.requireNonNull(source, "Source is required.").getId(),
                source.getLabel(),
                source.getUrduExplanation());
    }

    /** Compares all stored DTO fields exactly, including optional values. */
    public boolean hasSameState(GradeDefinitionDTO other) {
        return other != null
                && id == other.id
                && Objects.equals(label, other.label)
                && Objects.equals(urduExplanation, other.urduExplanation);
    }

    public int getId()
    {
        return id;
    }

    public void setId(int id)
    {
        this.id = id;
    }

    public String getLabel()
    {
        return label;
    }

    public void setLabel(String label)
    {
        this.label = label;
    }

    public String getUrduExplanation()
    {
        return urduExplanation;
    }

    public void setUrduExplanation(String urduExplanation)
    {
        this.urduExplanation = urduExplanation;
    }

    public static Builder builder()
    {
        return new Builder();
    }

    public static class Builder
    {
        private int id;
        private String label;
        private String urduExplanation;

        public Builder id(int id)
        {
            this.id = id;
            return this;
        }

        public Builder label(String label)
        {
            this.label = label;
            return this;
        }

        public Builder urduExplanation(String urduExplanation)
        {
            this.urduExplanation = urduExplanation;
            return this;
        }

        public GradeDefinitionDTO build()
        {
            return new GradeDefinitionDTO(id, label, urduExplanation);
        }
    }
}
