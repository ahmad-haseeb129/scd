package hadithdb.dto;

import java.io.Serializable;
import java.util.Objects;

public class GlossaryEntryDTO implements Serializable {

    private static final long serialVersionUID = 1L;


    private int id;
    private int bookId;      // 0 when the entry is for a chapter
    private int chapterId;   // 0 when the entry is for a book
    private String arabicTerm;
    private String urduMeaning;
    private String urduExplanation;   

    public GlossaryEntryDTO(int id, int bookId, int chapterId, String arabicTerm, String urduMeaning, String urduExplanation) 
    {
        this.id = id;
        this.bookId = bookId;
        this.chapterId = chapterId;
        this.arabicTerm = arabicTerm;
        this.urduMeaning = urduMeaning;
        this.urduExplanation = urduExplanation;
    }

    /** Creates an independent snapshot without changing any field values. */
    public GlossaryEntryDTO(GlossaryEntryDTO source) {
        this(Objects.requireNonNull(source, "Source is required.").getId(),
                source.getBookId(),
                source.getChapterId(),
                source.getArabicTerm(),
                source.getUrduMeaning(),
                source.getUrduExplanation());
    }

    /** Compares all stored DTO fields exactly, including optional values. */
    public boolean hasSameState(GlossaryEntryDTO other) {
        return other != null
                && id == other.id
                && bookId == other.bookId
                && chapterId == other.chapterId
                && Objects.equals(arabicTerm, other.arabicTerm)
                && Objects.equals(urduMeaning, other.urduMeaning)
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

    public int getBookId() 
    {
        return bookId;
    }

    public void setBookId(int bookId) 
    {
        this.bookId = bookId;
    }

    public int getChapterId() 
    {
        return chapterId;
    }

    public void setChapterId(int chapterId) 
    {
        this.chapterId = chapterId;
    }

    public String getArabicTerm() 
    {
        return arabicTerm;
    }

    public void setArabicTerm(String arabicTerm) 
    {
        this.arabicTerm = arabicTerm;
    }

    public String getUrduMeaning() 
    {
        return urduMeaning;
    }

    public void setUrduMeaning(String urduMeaning) 
    {
        this.urduMeaning = urduMeaning;
    }

    public String getUrduExplanation() 
    {
        return urduExplanation;
    }

    public void setUrduExplanation(String urduExplanation) 
    {
        this.urduExplanation = urduExplanation;
    }
}