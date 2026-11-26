package ch.admin.bazg.prezius.application.adapter.in.rest.ui.businesspartners;

import ch.admin.bazg.prezius.application.adapter.in.rest.ui.BusinessPartnerMapper;
import ch.admin.bazg.prezius.application.adapter.in.rest.ui.EmployeeRoleExtractor;
import ch.admin.bazg.prezius.application.api.ui.api.GetBusinessPartnersApi;
import ch.admin.bazg.prezius.application.api.ui.model.BusinessPartnerDto;
import ch.admin.bazg.prezius.application.application.ports.in.query.GetAllBusinessPartnersQuery;
import ch.admin.bazg.prezius.application.domain.persisted.BusinessPartner;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
class GetAllBusinessPartnersRestController implements GetBusinessPartnersApi {

    private final EmployeeRoleExtractor employeeRoleExtractor;
    private final GetAllBusinessPartnersQuery getAllBusinessPartnersQuery;
    private final BusinessPartnerMapper responseMapper;

    public ResponseEntity<List<BusinessPartnerDto>> getAllBusinessPartners() {
        final var allowedRegistrationTypes = employeeRoleExtractor.getAllowedRegistrationTypesForRead();
        if (allowedRegistrationTypes.isEmpty()) {
            throw new AccessDeniedException("Authenticated user has no permission to read application details");
        }
        final List<BusinessPartner> businessPartners = getAllBusinessPartnersQuery.getAll();
        return ResponseEntity.ok(responseMapper.toDtoList(businessPartners));
    }
}
