package hadithdb.pl;

import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

import javafx.beans.property.ReadOnlyLongProperty;
import javafx.beans.property.ReadOnlyLongWrapper;

/**
 * Shared presentation-layer change notifications. Each category has its own
 * revision, so observers can subscribe only to the data they need and detect
 * repeated changes. This model neither stores records nor accesses the BLL.
 *
 * In the application, publishers and subscribers must use the JavaFX
 * application thread. Publish only after a successful persistence operation.
 */
public final class DataChangeModel
{
    private final Map<DataChangeType, ReadOnlyLongWrapper> revisions =
            new EnumMap<>(DataChangeType.class);

    public DataChangeModel()
    {
        for (DataChangeType type : DataChangeType.values())
        {
            revisions.put(type, new ReadOnlyLongWrapper(0));
        }
    }

    public ReadOnlyLongProperty revisionProperty(DataChangeType type)
    {
        return revision(type).getReadOnlyProperty();
    }

    public long getRevision(DataChangeType type)
    {
        return revision(type).get();
    }

    public void publish(DataChangeType type)
    {
        ReadOnlyLongWrapper property = revision(type);
        property.set(property.get() + 1);
    }

    private ReadOnlyLongWrapper revision(DataChangeType type)
    {
        return revisions.get(Objects.requireNonNull(type, "Change type is required."));
    }
}
