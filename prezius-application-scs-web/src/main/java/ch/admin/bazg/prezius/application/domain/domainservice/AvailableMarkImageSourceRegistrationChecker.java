package ch.admin.bazg.prezius.application.domain.domainservice;

import ch.admin.bazg.prezius.application.domain.persisted.RegistrationReference;
import ch.admin.bazg.prezius.common.domain.register.LicenceType;
import ch.admin.bazg.prezius.common.domain.register.MarkType;
import ch.admin.bazg.prezius.common.domain.register.RegistrationDetailType;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.UUID;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class AvailableMarkImageSourceRegistrationChecker {

    private static final List<RegistrationDetailType> TYPES_SUPPORTING_MARK_IMAGE_SOURCE = List.of(
            MarkType.INDIVIDUAL_MELTERS_MARK,
            LicenceType.INDIVIDUAL_MELTERS_LICENCE
    );

    public static boolean isTypeNotAvailable(final RegistrationDetailType registrationDetailType) {
        return !TYPES_SUPPORTING_MARK_IMAGE_SOURCE.contains(registrationDetailType);
    }

    public static boolean isValidMarkImageSourceForType(final RegistrationDetailType sourceRegistrationType, 
                                                        final RegistrationDetailType applicationRegistrationType) {
        if (isTypeNotAvailable(applicationRegistrationType)) {
            return false;
        }
        return sourceRegistrationType == MarkType.RESPONSIBILITY_MARK;
    }

    public static List<UUID> getUsedMarkImageSourceRegistrationIds(final List<RegistrationReference> registrations) {
        return registrations.stream()
                .filter(reg -> reg.getMarkImageSourceRegistration() != null)
                .map(reg -> reg.getMarkImageSourceRegistration().getRegistrationId())
                .toList();
    }

    public static boolean isRegistrationAvailableAsMarkImageSource(final RegistrationReference candidate,
                                                                   final List<UUID> usedMarkImageSourceIds,
                                                                   final String businessPartnerId,
                                                                   final RegistrationDetailType registrationDetailType) {
        return businessPartnerId.equals(candidate.getBusinessPartner().getId())
                && candidate.isActive()
                && isValidMarkImageSourceForType(candidate.getRegistrationDetailType(), registrationDetailType)
                && !usedMarkImageSourceIds.contains(candidate.getRegistrationId());
    }
}
