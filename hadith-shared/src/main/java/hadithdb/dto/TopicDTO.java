package hadithdb.dto;

import java.io.Serializable;
import java.util.Objects;

public class TopicDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private int id;
    private String name;
    private String description;

    public TopicDTO()
    {
    }

    public TopicDTO(int id, String name, String description)
    {
        this.id = id;
        this.name = name;
        this.description = description;
    }

    /** Creates an independent snapshot without changing any field values. */
    public TopicDTO(TopicDTO source) {
        this(Objects.requireNonNull(source, "Source is required.").getId(),
                source.getName(),
                source.getDescription());
    }

    /** Compares all stored DTO fields exactly, including optional values. */
    public boolean hasSameState(TopicDTO other) {
        return other != null
                && id == other.id
                && Objects.equals(name, other.name)
                && Objects.equals(description, other.description);
    }

    public int getId()
    {
        return id;
    }

    public void setId(int id)
    {
        this.id = id;
    }

    public String getName()
    {
        return name;
    }

    public void setName(String name)
    {
        this.name = name;
    }

    public String getDescription()
    {
        return description;
    }

    public void setDescription(String description)
    {
        this.description = description;
    }

    public static Builder builder()
    {
        return new Builder();
    }

    public static class Builder
    {
        private int id;
        private String name;
        private String description;

        public Builder id(int id)
        {
            this.id = id;
            return this;
        }

        public Builder name(String name)
        {
            this.name = name;
            return this;
        }

        public Builder description(String description)
        {
            this.description = description;
            return this;
        }

        public TopicDTO build()
        {
            return new TopicDTO(id, name, description);
        }
    }
}
