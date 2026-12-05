package hadithdb.dto;

import java.io.Serializable;
import java.util.Objects;

public class BookDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private int id;
    private int collectionId;
    private int bookNumber;
    private String title;
    private String description;

    public BookDTO() {
    }

    public BookDTO(int id, int collectionId, int bookNumber, String title, String description) {
        this.id = id;
        this.collectionId = collectionId;
        this.bookNumber = bookNumber;
        this.title = title;
        this.description = description;
    }

    /** Creates an independent snapshot without changing any field values. */
    public BookDTO(BookDTO source) {
        this(Objects.requireNonNull(source, "Source is required.").getId(),
                source.getCollectionId(),
                source.getBookNumber(),
                source.getTitle(),
                source.getDescription());
    }

    /** Compares all stored DTO fields exactly, including optional values. */
    public boolean hasSameState(BookDTO other) {
        return other != null
                && id == other.id
                && collectionId == other.collectionId
                && bookNumber == other.bookNumber
                && Objects.equals(title, other.title)
                && Objects.equals(description, other.description);
    }

    public int getId() { 
    	return id; 
    	}
    public void setId(int id) { 
    	this.id = id; 
    	}

    public int getCollectionId() {
    	return collectionId; 
    	}
    public void setCollectionId(int collectionId) { 
    	this.collectionId = collectionId;
    	}

    public int getBookNumber() { 
    	return bookNumber; 
    	}
    public void setBookNumber(int bookNumber) { 
    	this.bookNumber = bookNumber;
    	}

    public String getTitle() { 
    	return title; 
    	}
    public void setTitle(String title) { 
    	this.title = title; 
    	}

    public String getDescription() { 
    	return description; 
    	}
    public void setDescription(String description) { 
    	this.description = description; 
    	}
}