package hadithdb.pl;

import java.util.EnumMap;
import java.util.Map;

import javafx.application.Platform;
import javafx.beans.value.ChangeListener;
import javafx.scene.Node;

/** Subscribes only while a reader view is attached; cached views catch up on return. */
final class ReaderViewObserver
{
    private ReaderViewObserver() { }

    static void observe(Node view, DataChangeModel model, Runnable refresh, DataChangeType... types)
    {
        Map<DataChangeType, Long> seen = new EnumMap<>(DataChangeType.class);
        for (DataChangeType type : types) seen.put(type, model.getRevision(type));
        Runnable check = () -> {
            if (view.getScene() == null) return;
            boolean changed = false;
            for (DataChangeType type : types)
            {
                long revision = model.getRevision(type);
                if (seen.put(type, revision) != revision) changed = true;
            }
            if (changed) refresh.run();
        };
        ChangeListener<Number> listener = (observable, before, after) -> check.run();
        view.sceneProperty().addListener((observable, before, after) -> {
            if (before != null)
                for (DataChangeType type : types) model.revisionProperty(type).removeListener(listener);
            if (after != null)
            {
                for (DataChangeType type : types) model.revisionProperty(type).addListener(listener);
                // Wait until the parent has completed navigation before refreshing a cached page.
                Platform.runLater(check);
            }
        });
        if (view.getScene() != null)
            for (DataChangeType type : types) model.revisionProperty(type).addListener(listener);
    }
}
