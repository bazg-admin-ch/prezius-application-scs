package ch.admin.bazg.prezius.application.application.ports.out.persistence;


import ch.admin.bazg.prezius.application.domain.persisted.BusinessPartner;

import java.util.List;

public interface GetAllBusinessPartnersPort {

    List<BusinessPartner> getAll();
}
