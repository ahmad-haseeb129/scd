package hadithdb.dto;

import java.io.Serializable;
import java.util.Objects;

public class TranslationDTO implements Serializable {

    private static final long serialVersionUID = 1L;

	
	private int id;
	private int hadithId;
	private String language;
	private String translatedText;
	private String translator;
	
	public TranslationDTO(int id, int hadithId, String language,
			String translatedText, String translator) {
		this.id=id;
		this.hadithId=hadithId;
		this.language=language;
		this.translatedText=translatedText;
		this.translator=translator;
		
	}

    /** Creates an independent snapshot without changing any field values. */
    public TranslationDTO(TranslationDTO source) {
        this(Objects.requireNonNull(source, "Source is required.").getId(),
                source.getHadithId(),
                source.getLanguage(),
                source.getTranslatedText(),
                source.getTranslator());
    }

    /** Compares all stored DTO fields exactly, including optional values. */
    public boolean hasSameState(TranslationDTO other) {
        return other != null
                && id == other.id
                && hadithId == other.hadithId
                && Objects.equals(language, other.language)
                && Objects.equals(translatedText, other.translatedText)
                && Objects.equals(translator, other.translator);
    }

	
	public int getId() {
		return id;
	}
	
	public void setId(int id) {
		this.id=id;
	}
	
	public int getHadithId() {
		return hadithId;
	}
	
	public void setHadithId(int hadithId) {
		this.hadithId=hadithId;
	}
	
	public String getLanguage() {
		return language;
	}
	
	public void setLanguage(String language) {
		this.language=language;
	}
	
	public String getTranslatedText() {
		return translatedText;
	}
	
	public void setTranslatedText(String translatedText) {
		this.translatedText=translatedText;
	}
	
	public String getTranslator() {
		return translator;
	}
	
	public void setTranslator(String translator) {
		this.translator=translator;
	}
	
	
}
