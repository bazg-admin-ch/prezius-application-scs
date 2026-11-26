package ch.admin.bazg.prezius.application.application.ports.in.query;

import ch.admin.bazg.prezius.application.domain.persisted.BusinessPartner;

import java.util.List;

public interface GetAllBusinessPartnersQuery {
    List<BusinessPartner> getAll();
}

