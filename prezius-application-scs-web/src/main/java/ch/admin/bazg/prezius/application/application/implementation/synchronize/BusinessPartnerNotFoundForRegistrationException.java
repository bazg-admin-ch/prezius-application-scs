package ch.admin.bazg.prezius.application.application.implementation.synchronize;

import ch.admin.bazg.prezius.common.exceptions.PreziusNotFoundException;

import java.util.UUID;

class BusinessPartnerNotFoundForRegistrationException extends PreziusNotFoundException {

    private static final String MESSAGE = "BusinessPartner with id %s not found for registrationReference %s";

    public BusinessPartnerNotFoundForRegistrationException(final String businessPartnerId, final UUID registrationId) {
        super(MESSAGE.formatted(businessPartnerId, registrationId.toString()));
    }
}