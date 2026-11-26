package ch.admin.bazg.prezius.application.domain.domainservice.startoption;

import ch.admin.bazg.prezius.application.domain.persisted.RegistrationReference;
import ch.admin.bazg.prezius.application.domain.valueobject.startoption.ApplicationStartBlocker;

import java.util.List;
import java.util.Optional;

interface ApplicationStartOptionRule {

    Optional<ApplicationStartBlocker> check(List<RegistrationReference> businessPartnerRegistrations);
}