package ch.admin.bazg.prezius.application.adapter.in.rest.ui;

import ch.admin.bazg.prezius.common.authorization.AuthorizationInfo;
import ch.admin.bazg.prezius.common.authorization.PreziusAuthorizationService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class BusinessPartnerIdExtractor {

    private final PreziusAuthorizationService preziusAuthorizationService;

    /*
    Extracts businessPartnerId from token only if there is exactly one businessPartnerId.
    If there are zero or more than one businessPartnerIds, an exception is thrown.
     */
    public String extractSingleBusinessPartnerIdOrThrow(final String resource, final String operation) {
        final String bpId = extractSingleBusinessPartnerIdOrNull(resource, operation);
        if (bpId == null) {
            throw new AccessDeniedException("Authenticated user has no unique business partner id");
        }
        return bpId;
    }


    public String extractSingleBusinessPartnerIdOrNull(final String resource, final String operation) {
        final AuthorizationInfo authorizationInfo = preziusAuthorizationService.generateAuthorizationInfo(resource, operation);
        if (authorizationInfo.allowedBusinessPartners() == null || authorizationInfo.allowedBusinessPartners().size() != 1) {
            return null;
        }
        return authorizationInfo.allowedBusinessPartners().getFirst();
    }
}
