package hadithdb.dto;

import java.io.Serializable;
import java.util.Objects;

/**
 * Server-generated deletion preview and confirmation token.
 */
public final class DeletionPreviewDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private final DeletionTarget target;
    private final int recordId;
    private final DeletionImpactDTO impact;
    private final String confirmationToken;

    public DeletionPreviewDTO(
            DeletionTarget target,
            int recordId,
            DeletionImpactDTO impact,
            String confirmationToken) {

        this.target = Objects.requireNonNull(
                target, "Deletion target is required.");

        if (recordId <= 0) {
            throw new IllegalArgumentException(
                    "Record ID must be positive.");
        }

        if (confirmationToken == null
                || confirmationToken.isBlank()) {

            throw new IllegalArgumentException(
                    "Confirmation token is required.");
        }

        this.recordId = recordId;

        this.impact = copyImpact(
                Objects.requireNonNull(
                        impact, "Deletion impact is required."));

        this.confirmationToken = confirmationToken;
    }

    public DeletionTarget getTarget() {
        return target;
    }

    public int getRecordId() {
        return recordId;
    }

    public DeletionImpactDTO getImpact() {
        return copyImpact(impact);
    }

    public String getConfirmationToken() {
        return confirmationToken;
    }

    private static DeletionImpactDTO copyImpact(
            DeletionImpactDTO source) {

        DeletionImpactDTO copy = new DeletionImpactDTO(
                source.getBooks(),
                source.getChapters(),
                source.getGlossaryEntries(),
                source.getHadith(),
                source.getTranslations()
        );

        copy.setHadithAssociations(
                source.getHadithAssociations());

        return copy;
    }
}