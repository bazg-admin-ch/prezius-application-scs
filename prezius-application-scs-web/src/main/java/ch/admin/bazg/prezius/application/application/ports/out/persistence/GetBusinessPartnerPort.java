package ch.admin.bazg.prezius.application.application.ports.out.persistence;


import ch.admin.bazg.prezius.application.domain.persisted.BusinessPartner;

import java.util.Optional;

public interface GetBusinessPartnerPort {

    Optional<BusinessPartner> getById(String id);
}
