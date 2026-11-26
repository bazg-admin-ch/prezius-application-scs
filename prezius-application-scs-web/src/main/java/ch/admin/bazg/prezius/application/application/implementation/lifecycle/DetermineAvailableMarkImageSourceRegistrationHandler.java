package ch.admin.bazg.prezius.application.application.implementation.lifecycle;

import ch.admin.bazg.prezius.application.application.ports.in.usecase.DetermineAvailableMarkImageSourceRegistrationUseCase;
import ch.admin.bazg.prezius.application.application.ports.out.persistence.GetRegistrationReferencePort;
import ch.admin.bazg.prezius.application.domain.domainservice.AvailableMarkImageSourceRegistrationChecker;
import ch.admin.bazg.prezius.common.domain.register.MarkType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
class DetermineAvailableMarkImageSourceRegistrationHandler implements DetermineAvailableMarkImageSourceRegistrationUseCase {

    private final GetRegistrationReferencePort getRegistrationReferencePort;

    @Override
    public Output determine(final Input input) {
        if(AvailableMarkImageSourceRegistrationChecker.isTypeNotAvailable(input.registrationDetailType())) {
            return new Output(List.of());
        }

        final var allRegistrations = getRegistrationReferencePort
                .getAllByBusinessPartnerId(input.businessPartnerId());
        
        final var usedMarkImageSourceIds = AvailableMarkImageSourceRegistrationChecker
                .getUsedMarkImageSourceRegistrationIds(allRegistrations);

        final var responsibilityMarkRegistrations = getRegistrationReferencePort
                .getAllActiveByBusinessPartnerIdAndRegistrationDetailTypes(input.businessPartnerId(), MarkType.RESPONSIBILITY_MARK);

        return new Output(responsibilityMarkRegistrations.stream()
                .filter(reference -> !usedMarkImageSourceIds.contains(reference.getRegistrationId()))
                .toList());
    }
}
