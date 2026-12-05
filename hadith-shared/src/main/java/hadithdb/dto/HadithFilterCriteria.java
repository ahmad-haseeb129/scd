package hadithdb.dto;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Immutable UC-10 filter criteria. Zero means an unset filter.
 * A null base set means all Hadith; an empty base set means no Hadith.
 * Clearing filters preserves the base set and sort order.
 */
public final class HadithFilterCriteria implements Serializable {

    private static final long serialVersionUID = 1L;

    private final int collectionId;
    private final int bookId;
    private final int chapterId;
    private final int narratorId;
    private final int topicId;
    private final int gradeId;
    private final HadithSortOrder sortOrder;
    private final List<Integer> baseHadithIds;

    private HadithFilterCriteria(Builder builder) {
        this.collectionId = builder.collectionId;
        this.bookId = builder.bookId;
        this.chapterId = builder.chapterId;
        this.narratorId = builder.narratorId;
        this.topicId = builder.topicId;
        this.gradeId = builder.gradeId;
        this.sortOrder = builder.sortOrder;
        this.baseHadithIds = builder.baseHadithIds == null
                ? null
                : Collections.unmodifiableList(
                        new ArrayList<>(builder.baseHadithIds));
    }

    public static Builder builder() {
        return new Builder();
    }

    public Builder toBuilder() {
        Builder builder = new Builder();
        builder.collectionId = collectionId;
        builder.bookId = bookId;
        builder.chapterId = chapterId;
        builder.narratorId = narratorId;
        builder.topicId = topicId;
        builder.gradeId = gradeId;
        builder.sortOrder = sortOrder;
        builder.baseHadithIds = baseHadithIds;
        return builder;
    }

    public HadithFilterCriteria cleared() {
        return toBuilder().collection(0).book(0).chapter(0)
                .narrator(0).topic(0).grade(0).build();
    }

    public int getCollectionId() {
        return collectionId;
    }

    public int getBookId() {
        return bookId;
    }

    public int getChapterId() {
        return chapterId;
    }

    public int getNarratorId() {
        return narratorId;
    }

    public int getTopicId() {
        return topicId;
    }

    public int getGradeId() {
        return gradeId;
    }

    public HadithSortOrder getSortOrder() {
        return sortOrder;
    }

    public boolean hasBaseSet() {
        return baseHadithIds != null;
    }

    /** Unmodifiable list, or null for all Hadith. */
    public List<Integer> getBaseHadithIds() {
        return baseHadithIds;
    }

    public int activeFilterCount() {
        int count = 0;

        for (int id : new int[] {
                collectionId, bookId, chapterId,
                narratorId, topicId, gradeId}) {

            if (id > 0) {
                count++;
            }
        }

        return count;
    }

    public boolean isFiltered() {
        return activeFilterCount() > 0;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }

        if (!(other instanceof HadithFilterCriteria)) {
            return false;
        }

        HadithFilterCriteria that =
                (HadithFilterCriteria) other;

        return collectionId == that.collectionId
                && bookId == that.bookId
                && chapterId == that.chapterId
                && narratorId == that.narratorId
                && topicId == that.topicId
                && gradeId == that.gradeId
                && sortOrder == that.sortOrder
                && Objects.equals(
                        baseHadithIds, that.baseHadithIds);
    }

    @Override
    public int hashCode() {
        return Objects.hash(
                collectionId, bookId, chapterId,
                narratorId, topicId, gradeId,
                sortOrder, baseHadithIds);
    }

    @Override
    public String toString() {
        return "HadithFilterCriteria[collection=" + collectionId
                + ", book=" + bookId
                + ", chapter=" + chapterId
                + ", narrator=" + narratorId
                + ", topic=" + topicId
                + ", grade=" + gradeId
                + ", sort=" + sortOrder
                + ", base=" + (baseHadithIds == null
                        ? "all"
                        : baseHadithIds.size() + " ids") + "]";
    }

    public static final class Builder {

        private int collectionId;
        private int bookId;
        private int chapterId;
        private int narratorId;
        private int topicId;
        private int gradeId;

        private HadithSortOrder sortOrder =
                HadithSortOrder.SOURCE_ORDER;

        private List<Integer> baseHadithIds;

        private Builder() {
        }

        public Builder collection(int id) {
            collectionId = checked(id);
            return this;
        }

        public Builder book(int id) {
            bookId = checked(id);
            return this;
        }

        public Builder chapter(int id) {
            chapterId = checked(id);
            return this;
        }

        public Builder narrator(int id) {
            narratorId = checked(id);
            return this;
        }

        public Builder topic(int id) {
            topicId = checked(id);
            return this;
        }

        public Builder grade(int id) {
            gradeId = checked(id);
            return this;
        }

        public Builder sortOrder(HadithSortOrder order) {
            sortOrder = order == null
                    ? HadithSortOrder.SOURCE_ORDER
                    : order;

            return this;
        }

        /** Null means all Hadith; empty means none.
         * IDs must be positive.
         */
        public Builder baseHadithIds(List<Integer> ids) {

            if (ids == null) {
                baseHadithIds = null;
                return this;
            }

            List<Integer> copy = new ArrayList<>(ids);

            for (Integer id : copy) {
                if (id == null || id <= 0) {
                    throw new IllegalArgumentException(
                            "Base Hadith ids must be positive.");
                }
            }

            baseHadithIds = copy;
            return this;
        }

        public HadithFilterCriteria build() {
            return new HadithFilterCriteria(this);
        }

        private static int checked(int id) {

            if (id < 0) {
                throw new IllegalArgumentException(
                        "A filter id cannot be negative: " + id);
            }

            return id;
        }
    }
}