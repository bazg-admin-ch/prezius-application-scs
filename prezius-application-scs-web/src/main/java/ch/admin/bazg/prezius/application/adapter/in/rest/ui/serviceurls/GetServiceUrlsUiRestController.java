package ch.admin.bazg.prezius.application.adapter.in.rest.ui.serviceurls;

import ch.admin.bazg.prezius.application.api.ui.api.ServiceUrlsApi;
import ch.admin.bazg.prezius.application.api.ui.model.GetServiceUrls200Response;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
class GetServiceUrlsUiRestController implements ServiceUrlsApi {

    private final PreziusServicesUrlProperties preziusServicesUrlProperties;

    @Override
    public ResponseEntity<GetServiceUrls200Response> getServiceUrls() {
        final var response = GetServiceUrls200Response.builder()
                .preziusInputServiceBaseUrl(preziusServicesUrlProperties.inputServiceRootUrl().toString())
                .preziusRegisterServiceBaseUrl(preziusServicesUrlProperties.registerServiceRootUrl().toString())
                .preziusMatchmakingServiceBaseUrl(preziusServicesUrlProperties.matchmakingServiceRootUrl().toString())
                .preziusBillingServiceBaseUrl(preziusServicesUrlProperties.billingServiceRootUrl().toString())
                .preziusReportingServiceBaseUrl(preziusServicesUrlProperties.reportingServiceRootUrl().toString())
                .preziusOrderServiceBaseUrl(preziusServicesUrlProperties.orderServiceRootUrl().toString())
                .preziusAnalysisServiceBaseUrl(preziusServicesUrlProperties.analysisServiceRootUrl().toString())
                .preziusAuditServiceBaseUrl(preziusServicesUrlProperties.auditServiceRootUrl().toString())
                .build();
        return ResponseEntity.ok(response);
    }
}
