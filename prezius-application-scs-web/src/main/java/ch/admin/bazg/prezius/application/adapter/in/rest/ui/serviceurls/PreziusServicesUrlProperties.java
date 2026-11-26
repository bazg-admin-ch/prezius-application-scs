package ch.admin.bazg.prezius.application.adapter.in.rest.ui.serviceurls;

import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.net.URI;

@ConfigurationProperties(prefix = "prezius-urls")
@Validated
record PreziusServicesUrlProperties(
        @NotNull URI inputServiceRootUrl,
        @NotNull URI registerServiceRootUrl,
        @NotNull URI matchmakingServiceRootUrl,
        @NotNull URI billingServiceRootUrl,
        @NotNull URI reportingServiceRootUrl,
        @NotNull URI orderServiceRootUrl,
        @NotNull URI analysisServiceRootUrl,
        @NotNull URI auditServiceRootUrl
) {
}
