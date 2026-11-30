package hadithdb.pl;

import java.util.function.Supplier;

import hadithdb.bll.IConfirmer;
import hadithdb.dto.DeletionImpactDTO;
import javafx.scene.Node;

/** Delete confirmation for a topic or grade definition; uses the shared dialog of FxConfirmer. */
public class ClassificationConfirmer implements IConfirmer
{
    private final Node parent;
    private final String links;
    private final Supplier<String> name;

    public ClassificationConfirmer(Node parent, String links)
    {
        this(parent, links, () -> null);
    }

    /** @param name supplies the definition being deleted, so the question can name it */
    public ClassificationConfirmer(Node parent, String links, Supplier<String> name)
    {
        this.parent = parent;
        this.links = links;
        this.name = name;
    }

    @Override
    public boolean confirm(DeletionImpactDTO impact)
    {
        return FxConfirmer.ask(parent, Messages.CONFIRM_DELETE_TITLE, message(name.get(), links, impact));
    }

    static String message(String name, String links, DeletionImpactDTO impact)
    {
        String message = Messages.deleteQuestion(name);
        message += "\n\n" + links + " (" + impact.getHadithAssociations() + ")";
        message += "\n" + Messages.LINKS_REMOVED;
        message += "\nHadith records are kept. احادیث محفوظ رہیں گی۔";
        message += "\n\n" + Messages.CANNOT_UNDO;
        return message;
    }
}
