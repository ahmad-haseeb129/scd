package hadithdb.pl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

import javafx.beans.value.ChangeListener;

class DataChangeModelTest
{
    @Test
    void allCategoriesStartAtZero()
    {
        DataChangeModel model = new DataChangeModel();
        for (DataChangeType type : DataChangeType.values())
        {
            assertEquals(0L, model.getRevision(type));
            assertEquals(0L, model.revisionProperty(type).get());
        }
    }

    @Test
    void repeatedChangesNotifyEveryTime()
    {
        DataChangeModel model = new DataChangeModel();
        List<Long> revisions = new ArrayList<>();
        model.revisionProperty(DataChangeType.TOPIC).addListener(
                (observable, before, after) -> revisions.add(after.longValue()));

        model.publish(DataChangeType.TOPIC);
        model.publish(DataChangeType.TOPIC);
        model.publish(DataChangeType.TOPIC);

        assertEquals(Arrays.asList(1L, 2L, 3L), revisions);
        assertEquals(3L, model.getRevision(DataChangeType.TOPIC));
    }

    @Test
    void onlyAffectedCategoryNotifies()
    {
        DataChangeModel model = new DataChangeModel();
        AtomicInteger calls = new AtomicInteger();
        model.revisionProperty(DataChangeType.NARRATOR).addListener(
                (observable, before, after) -> calls.incrementAndGet());

        model.publish(DataChangeType.GRADE);
        assertEquals(0, calls.get());
        assertEquals(0L, model.getRevision(DataChangeType.NARRATOR));
        model.publish(DataChangeType.NARRATOR);
        assertEquals(1, calls.get());
        assertEquals(1L, model.getRevision(DataChangeType.GRADE));
    }

    @Test
    void multipleObserversReceiveSameChange()
    {
        DataChangeModel model = new DataChangeModel();
        AtomicInteger first = new AtomicInteger();
        AtomicInteger second = new AtomicInteger();
        model.revisionProperty(DataChangeType.BOOK).addListener(
                (observable, before, after) -> first.incrementAndGet());
        model.revisionProperty(DataChangeType.BOOK).addListener(
                (observable, before, after) -> second.incrementAndGet());

        model.publish(DataChangeType.BOOK);
        assertEquals(1, first.get());
        assertEquals(1, second.get());
    }

    @Test
    void removedObserverNoLongerReceivesChanges()
    {
        DataChangeModel model = new DataChangeModel();
        AtomicInteger calls = new AtomicInteger();
        ChangeListener<Number> listener = (observable, before, after) -> calls.incrementAndGet();
        model.revisionProperty(DataChangeType.CHAPTER).addListener(listener);
        model.publish(DataChangeType.CHAPTER);
        model.revisionProperty(DataChangeType.CHAPTER).removeListener(listener);
        model.publish(DataChangeType.CHAPTER);

        assertEquals(1, calls.get());
        assertEquals(2L, model.getRevision(DataChangeType.CHAPTER));
    }

    @Test
    void propertyIsStableAcrossRequests()
    {
        DataChangeModel model = new DataChangeModel();
        assertSame(model.revisionProperty(DataChangeType.COLLECTION),
                model.revisionProperty(DataChangeType.COLLECTION));
    }

    @Test
    void modelInstancesAreIndependent()
    {
        DataChangeModel first = new DataChangeModel();
        DataChangeModel second = new DataChangeModel();
        first.publish(DataChangeType.TOPIC);
        assertEquals(0L, second.getRevision(DataChangeType.TOPIC));
    }

    @Test
    void nullChangeTypeIsRejected()
    {
        DataChangeModel model = new DataChangeModel();
        assertThrows(NullPointerException.class, () -> model.publish(null));
        assertThrows(NullPointerException.class, () -> model.revisionProperty(null));
        assertThrows(NullPointerException.class, () -> model.getRevision(null));
    }
}
