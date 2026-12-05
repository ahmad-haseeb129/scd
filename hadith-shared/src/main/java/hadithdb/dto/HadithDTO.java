package hadithdb.dto;

import java.io.Serializable;
import java.util.Objects;

public class HadithDTO implements Serializable {

    private static final long serialVersionUID = 1L;

	private int id;
	private int chapterId;
	private String hadithNumber;
	private String arabicText;
	private String sourceReference;
	private String isnad;
	private String matn;
	private String notes;
	
	public HadithDTO(int id, int chapterId, String hadithNumber, String arabicText, 
			String sourceReference, String isnad, String matn, String notes) {
		this.id=id;
		this.chapterId=chapterId;
		this.hadithNumber=hadithNumber;
		this.arabicText=arabicText;
		this.sourceReference=sourceReference;
		this.isnad=isnad;
		this.matn= matn;
		this.notes=notes;
		
	}

    /** Creates an independent snapshot without changing any field values. */
    public HadithDTO(HadithDTO source) {
        this(Objects.requireNonNull(source, "Source is required.").getId(),
                source.getChapterId(),
                source.getHadithNumber(),
                source.getArabicText(),
                source.getSourceReference(),
                source.getIsnad(),
                source.getMatn(),
                source.getNotes());
    }

    /** Compares all stored DTO fields exactly, including optional values. */
    public boolean hasSameState(HadithDTO other) {
        return other != null
                && id == other.id
                && chapterId == other.chapterId
                && Objects.equals(hadithNumber, other.hadithNumber)
                && Objects.equals(arabicText, other.arabicText)
                && Objects.equals(sourceReference, other.sourceReference)
                && Objects.equals(isnad, other.isnad)
                && Objects.equals(matn, other.matn)
                && Objects.equals(notes, other.notes);
    }

	
	public int getId() {
		return id;
	}
	
	public void setId(int id) {
		this.id= id;
	}
	
	public int getChapterId() {
		return chapterId;
	}
	
	public void setChapterId(int chapterId) {
		this.chapterId=chapterId;
	}
	
	public String getHadithNumber() {
		return hadithNumber;
	}
	
	public void setHadithNumber(String hadithNumber) {
		this.hadithNumber=hadithNumber;
	}
	
	public String getArabicText() {
	    return arabicText;
	}
	
	public void setArabicText(String arabicText) {
		this.arabicText=arabicText;
	}
	
	public String getSourceReference() {
		return sourceReference;
	}
	
	public void setSourceReference(String sourceReference) {
		this.sourceReference=sourceReference;
	}
	
	public String getIsnad() {
		return isnad;
	}
	
	public void setIsnad(String isnad) {
		this.isnad=isnad;
	}
	
	public String getMatn() {
		return matn;
	}
	
	public void setMatn(String matn) {
		this.matn=matn;
	}
	
	public String getNotes() {
		return notes;
	}
	
	public void setNotes(String notes) {
		this.notes=notes;
	}
	
	
	
	
	
}
