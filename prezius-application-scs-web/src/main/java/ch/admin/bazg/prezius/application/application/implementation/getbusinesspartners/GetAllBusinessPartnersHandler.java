package ch.admin.bazg.prezius.application.application.implementation.getbusinesspartners;

import ch.admin.bazg.prezius.application.application.ports.in.query.GetAllBusinessPartnersQuery;
import ch.admin.bazg.prezius.application.application.ports.out.persistence.GetAllBusinessPartnersPort;
import ch.admin.bazg.prezius.application.domain.persisted.BusinessPartner;
import ch.admin.bit.jeap.db.tx.TransactionalReadReplica;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
class GetAllBusinessPartnersHandler implements GetAllBusinessPartnersQuery {

    private final GetAllBusinessPartnersPort getAllBusinessPartnersPort;

    @Override
    @TransactionalReadReplica
    public List<BusinessPartner> getAll() {
        return getAllBusinessPartnersPort.getAll();
    }
}
