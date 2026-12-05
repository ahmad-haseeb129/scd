package hadithdb.dto;

import java.io.Serializable;
import java.util.Objects;

public class HadithNarratorDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private int id;
    private int hadithId;
    private int narratorId;
    private Integer transmissionOrder;

    public HadithNarratorDTO()
    {
    }

    public HadithNarratorDTO(int id, int hadithId, int narratorId, Integer transmissionOrder)
    {
        this.id = id;
        this.hadithId = hadithId;
        this.narratorId = narratorId;
        this.transmissionOrder = transmissionOrder;
    }

    /** Creates an independent snapshot without changing any field values. */
    public HadithNarratorDTO(HadithNarratorDTO source) {
        this(Objects.requireNonNull(source, "Source is required.").getId(),
                source.getHadithId(),
                source.getNarratorId(),
                source.getTransmissionOrder());
    }

    /** Compares all stored DTO fields exactly, including optional values. */
    public boolean hasSameState(HadithNarratorDTO other) {
        return other != null
                && id == other.id
                && hadithId == other.hadithId
                && narratorId == other.narratorId
                && Objects.equals(transmissionOrder, other.transmissionOrder);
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

    public int getNarratorId()
    {
        return narratorId;
    }

    public void setNarratorId(int narratorId)
    {
        this.narratorId = narratorId;
    }

    public Integer getTransmissionOrder()
    {
        return transmissionOrder;
    }

    public void setTransmissionOrder(Integer transmissionOrder)
    {
        this.transmissionOrder = transmissionOrder;
    }
}
