package ch.admin.bazg.prezius.application.application.implementation.uiinfo;

import ch.admin.bazg.prezius.application.application.ports.in.usecase.DetermineStartOptionsUseCase;
import ch.admin.bazg.prezius.application.application.ports.out.persistence.GetBusinessPartnerPort;
import ch.admin.bazg.prezius.application.application.ports.out.persistence.GetRegistrationReferencePort;
import ch.admin.bazg.prezius.application.domain.domainservice.startoption.StartOptionRuleEngine;
import ch.admin.bazg.prezius.application.domain.persisted.RegistrationReference;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStartOption;
import ch.admin.bazg.prezius.application.domain.valueobject.startoption.StartOptionAssessment;
import ch.admin.bit.jeap.db.tx.TransactionalReadReplica;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Stream;

@RequiredArgsConstructor
@TransactionalReadReplica
@Component
class DetermineStartOptionsHandler implements DetermineStartOptionsUseCase {

    private final GetBusinessPartnerPort getBusinessPartnerPort;
    private final GetRegistrationReferencePort getRegistrationReferencePort;

    @Override
    public List<StartOptionAssessment> process(final String businessPartnerId) {
        final List<RegistrationReference> activeRegistrationsOfBusinessPartner = getRegistrationReferencePort.getAllActiveByBusinessPartnerId(businessPartnerId);

        return Stream.of(ApplicationStartOption.values())
                     .map(option -> StartOptionRuleEngine.assess(option, activeRegistrationsOfBusinessPartner))
                     .toList();
    }
}
