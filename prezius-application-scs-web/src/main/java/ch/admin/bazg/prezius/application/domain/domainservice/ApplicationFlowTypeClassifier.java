package ch.admin.bazg.prezius.application.domain.domainservice;

import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationFlowType;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationType;
import ch.admin.bazg.prezius.common.domain.register.RegistrationDetailType;

import java.util.Set;

import static ch.admin.bazg.prezius.application.domain.valueobject.ApplicationFlowType.DELETION;
import static ch.admin.bazg.prezius.application.domain.valueobject.ApplicationFlowType.FULL;
import static ch.admin.bazg.prezius.application.domain.valueobject.ApplicationFlowType.SHORT;
import static ch.admin.bazg.prezius.common.domain.register.LicenceType.ADDITIONAL_LICENCE_FOR_TRADING_IN_BANKING;
import static ch.admin.bazg.prezius.common.domain.register.LicenceType.PURCHASE_LICENCE;
import static ch.admin.bazg.prezius.common.domain.register.LicenceType.PURCHASE_REGISTRATION;

public class ApplicationFlowTypeClassifier {

    private static final Set<RegistrationDetailType> SHORT_FLOW_NEW_REGISTRATION_TYPES =
            Set.of(PURCHASE_REGISTRATION, PURCHASE_LICENCE, ADDITIONAL_LICENCE_FOR_TRADING_IN_BANKING);

    public static ApplicationFlowType classify(final ApplicationType applicationType, final RegistrationDetailType registrationDetailType) {
        return switch (applicationType) {
            case DELETION -> DELETION;
            case RENEWAL -> SHORT;
            case NEW_REGISTRATION -> SHORT_FLOW_NEW_REGISTRATION_TYPES.contains(registrationDetailType) ? SHORT : FULL;
        };
    }
}
