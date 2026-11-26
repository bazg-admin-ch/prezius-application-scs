package ch.admin.bazg.prezius.application.domain.domainservice.markimage;

import ch.admin.bazg.prezius.application.domain.valueobject.MarkImageSourceType;

import java.util.Set;
import java.util.UUID;

public record MarkImagePolicyRule(
        boolean applicable,
        Set<MarkImageSourceType> allowedSourceTypes
) {
    public static MarkImagePolicyRule notApplicable() {
        return new MarkImagePolicyRule(false, Set.of());
    }

    public static MarkImagePolicyRule applicable(final Set<MarkImageSourceType> allowed) {
        return new MarkImagePolicyRule(true, Set.copyOf(allowed));
    }

    /**
     * @param sourceType
     * @param markImageSourceRegistrationId
     * if not applicable, both sourceType and markImageSourceRegistrationId must be null
     * if applicable, sourceType must be in allowedSourceTypes
     * if sourceType is UPLOAD, markImageSourceRegistrationId must be null
     * if sourceType is FROM_EXISTING_REGISTRATION, markImageSourceRegistrationId must not be null
     * @return
     */
    public boolean isValid(final MarkImageSourceType sourceType, final UUID markImageSourceRegistrationId) {
        if (!applicable) {
            return markImageSourceRegistrationId == null && sourceType == null;
        }
        if (sourceType == null || !allowedSourceTypes.contains(sourceType)) {
            return false;
        }

        if (sourceType == MarkImageSourceType.UPLOAD) {
            return markImageSourceRegistrationId == null;
        } else {
            return markImageSourceRegistrationId != null;
        }
    }
}