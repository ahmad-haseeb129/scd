package hadithdb.dto;

import java.io.Serializable;
import java.util.Objects;

public class HadithTopicDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private int id;
    private int hadithId;
    private int topicId;

    public HadithTopicDTO()
    {
    }

    public HadithTopicDTO(int id, int hadithId, int topicId)
    {
        this.id = id;
        this.hadithId = hadithId;
        this.topicId = topicId;
    }

    /** Creates an independent snapshot without changing any field values. */
    public HadithTopicDTO(HadithTopicDTO source) {
        this(Objects.requireNonNull(source, "Source is required.").getId(),
                source.getHadithId(),
                source.getTopicId());
    }

    /** Compares all stored DTO fields exactly, including optional values. */
    public boolean hasSameState(HadithTopicDTO other) {
        return other != null
                && id == other.id
                && hadithId == other.hadithId
                && topicId == other.topicId;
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

    public int getTopicId()
    {
        return topicId;
    }

    public void setTopicId(int topicId)
    {
        this.topicId = topicId;
    }
}
