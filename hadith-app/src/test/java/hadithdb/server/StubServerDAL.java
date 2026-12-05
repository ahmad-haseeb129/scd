package hadithdb.server;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import hadithdb.dal.DALFacade;
import hadithdb.dto.DailyHadithDTO;
import hadithdb.dto.DeletionImpactDTO;
import hadithdb.dto.HadithDTO;
import hadithdb.dto.TopicDTO;
import hadithdb.dto.TranslationDTO;
import hadithdb.exception.DataAccessException;

/**
 * An in-memory data layer for the server tests: topics (with a deletion impact) and the daily
 * Hadith. Thread-safe, because the concurrency tests call it from several threads at once.
 */
class StubServerDAL extends DALFacade {

    final Map<Integer, TopicDTO> topics = new ConcurrentHashMap<>();
    final Map<LocalDate, DailyHadithDTO> daily = new ConcurrentHashMap<>();
    final AtomicInteger nextId = new AtomicInteger(1);
    final AtomicInteger updateCalls = new AtomicInteger();
    final AtomicInteger deleteCalls = new AtomicInteger();
    volatile int topicLinks;
    volatile boolean databaseDown;
    volatile long writeDelayMillis;
    final List<Integer> eligibleHadith = new ArrayList<>(List.of(1, 2, 3, 4, 5, 6, 7, 8, 9, 10));

    StubServerDAL() {
        super(null, null, null, null, null, null, null);
    }

    private void checkDatabase() {
        if (databaseDown) {
            throw new DataAccessException("Communications link failure to jdbc:mysql://db-host:3306 user=root", null);
        }
    }

    private void pause() {
        if (writeDelayMillis > 0) {
            try {
                Thread.sleep(writeDelayMillis);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    @Override
    public int insertTopic(TopicDTO topic) {
        checkDatabase();
        int id = nextId.getAndIncrement();
        topics.put(id, new TopicDTO(id, topic.getName(), topic.getDescription()));
        return id;
    }

    @Override
    public boolean updateTopic(TopicDTO topic) {
        checkDatabase();
        pause();
        updateCalls.incrementAndGet();
        return topics.replace(topic.getId(), new TopicDTO(topic)) != null;
    }

    @Override
    public boolean deleteTopic(int id, int expectedLinks) {
        checkDatabase();
        deleteCalls.incrementAndGet();
        return expectedLinks == topicLinks && topics.remove(id) != null;
    }

    @Override
    public TopicDTO getTopicById(int id) {
        checkDatabase();
        TopicDTO topic = topics.get(id);
        return topic == null ? null : new TopicDTO(topic);
    }

    @Override
    public List<TopicDTO> getAllTopics() {
        checkDatabase();
        return new ArrayList<>(topics.values());
    }

    @Override
    public boolean topicExists(int id) {
        checkDatabase();
        return topics.containsKey(id);
    }

    @Override
    public DeletionImpactDTO impactOfTopic(int id) {
        return new DeletionImpactDTO(topicLinks);
    }

    // ---------------------------------------------------------------- daily Hadith

    @Override
    public DailyHadithDTO getDailyHadithByDate(LocalDate date) {
        return daily.get(date);
    }

    @Override
    public List<Integer> getEligibleHadithIds() {
        return new ArrayList<>(eligibleHadith);
    }

    @Override
    public boolean insertDailyHadith(DailyHadithDTO selection) {
        pause();
        return daily.putIfAbsent(selection.getSelectionDate(), selection) == null;
    }

    @Override
    public HadithDTO getHadithById(int id) {
        return eligibleHadith.contains(id)
                ? new HadithDTO(id, 1, String.valueOf(id), "نص " + id, "Ref " + id, null, null, null)
                : null;
    }

    @Override
    public List<TranslationDTO> getTranslationByHadithId(int id) {
        return List.of(new TranslationDTO(id, id, "English", "Text " + id, null));
    }
}
