package hadithdb.dto;

import java.io.Serializable;
import java.util.Objects;

public class CollectionDTO implements Serializable {

    private static final long serialVersionUID = 1L;


    private int id;
    private String name;
    private String compiler;
    private String description;
    private String edition;
    private String publicationInfo;

    public CollectionDTO(int id, String name, String compiler, String description,
                         String edition, String publicationInfo) {
        this.id = id;
        this.name = name;
        this.compiler = compiler;
        this.description = description;
        this.edition = edition;
        this.publicationInfo = publicationInfo;
    }

    /** Creates an independent snapshot without changing any field values. */
    public CollectionDTO(CollectionDTO source) {
        this(Objects.requireNonNull(source, "Source is required.").getId(),
                source.getName(),
                source.getCompiler(),
                source.getDescription(),
                source.getEdition(),
                source.getPublicationInfo());
    }

    /** Compares all stored DTO fields exactly, including optional values. */
    public boolean hasSameState(CollectionDTO other) {
        return other != null
                && id == other.id
                && Objects.equals(name, other.name)
                && Objects.equals(compiler, other.compiler)
                && Objects.equals(description, other.description)
                && Objects.equals(edition, other.edition)
                && Objects.equals(publicationInfo, other.publicationInfo);
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCompiler() {
        return compiler;
    }

    public void setCompiler(String compiler) {
        this.compiler = compiler;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getEdition() {
        return edition;
    }

    public void setEdition(String edition) {
        this.edition = edition;
    }

    public String getPublicationInfo() {
        return publicationInfo;
    }

    public void setPublicationInfo(String publicationInfo) {
        this.publicationInfo = publicationInfo;
    }
}
