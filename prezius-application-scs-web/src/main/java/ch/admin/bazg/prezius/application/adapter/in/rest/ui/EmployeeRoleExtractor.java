package ch.admin.bazg.prezius.application.adapter.in.rest.ui;

import ch.admin.bazg.prezius.common.authorization.PreziusAuthorizationService;
import ch.admin.bazg.prezius.common.domain.register.RegistrationType;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
@RequiredArgsConstructor
public class EmployeeRoleExtractor {

    private final PreziusAuthorizationService preziusAuthorizationService;


    @NonNull public List<RegistrationType> getAllowedRegistrationTypesForRead() {
        return getAllowedRegistrationTypes(RoleConstants.OPERATION_READ);
    }

    @NonNull public List<RegistrationType> getAllowedRegistrationTypesForUpdate() {
        return getAllowedRegistrationTypes(RoleConstants.OPERATION_UPDATE);
    }

    @NonNull List<RegistrationType> getAllowedRegistrationTypes(final String operation) {
        final var allowedTypes = new ArrayList<RegistrationType>();
        if (preziusAuthorizationService.generateAuthorizationInfo(RoleConstants.RESOURCE_MARK_LICENCE_APPLICATION, operation).canAccessAll()) {
            allowedTypes.add(RegistrationType.MARK);
            allowedTypes.add(RegistrationType.LICENCE);
        }
        if (preziusAuthorizationService.generateAuthorizationInfo(RoleConstants.RESOURCE_AGREEMENT_APPLICATION, operation).canAccessAll()) {
            allowedTypes.add(RegistrationType.AGREEMENT);
        }
        return allowedTypes;
    }
}
