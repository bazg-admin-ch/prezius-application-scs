package ch.admin.bazg.prezius.application.domain.domainservice;

import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationType;
import ch.admin.bazg.prezius.application.domain.valueobject.AuditStatus;
import ch.admin.bazg.prezius.common.domain.register.LicenceType;
import ch.admin.bazg.prezius.common.domain.register.RegistrationDetailType;

import java.util.Set;

public class AuditStatusClassifier {

    private static final Set<RegistrationDetailType> PENDING_AUDIT_NEW_REGISTRATION_TYPES =
            Set.of(LicenceType.MELTERS_LICENCE, LicenceType.ASSAYER_LICENCE);

    private static final Set<RegistrationDetailType> PENDING_AUDIT_RENEWAL_TYPES =
            Set.of(LicenceType.MELTERS_LICENCE);

    public static AuditStatus classify(final ApplicationType applicationType, final RegistrationDetailType registrationDetailType) {
        final boolean pending = switch (applicationType) {
            case NEW_REGISTRATION -> PENDING_AUDIT_NEW_REGISTRATION_TYPES.contains(registrationDetailType);
            case RENEWAL -> PENDING_AUDIT_RENEWAL_TYPES.contains(registrationDetailType);
            case DELETION -> false;
        };
        return pending ? AuditStatus.PENDING : AuditStatus.NOT_NEEDED;
    }
}
