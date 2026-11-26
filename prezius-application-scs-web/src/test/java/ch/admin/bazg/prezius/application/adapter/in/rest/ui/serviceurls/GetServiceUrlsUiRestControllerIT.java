package ch.admin.bazg.prezius.application.adapter.in.rest.ui.serviceurls;

import ch.admin.bazg.prezius.application.adapter.in.rest.ui.RoleConstants;
import ch.admin.bazg.prezius.application.common.ITBase;
import ch.admin.bit.jeap.security.resource.semanticAuthentication.SemanticApplicationRole;
import ch.admin.bit.jeap.security.resource.token.JeapAuthenticationToken;
import ch.admin.bit.jeap.security.test.resource.JeapAuthenticationTestTokenBuilder;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
class GetServiceUrlsUiRestControllerIT extends ITBase {

    @Autowired
    private MockMvc mockMvc;

    private static final String BASE_URL = "/ui-api/service-urls";

    @Test
    void getServiceUrls_whenRequestReceived_thenReturnExpectedServiceUrls() {
        final var expectedResponseBody = """
                                    {
                "preziusInputServiceBaseUrl": "http://localhost:4205/prezius-input",
                "preziusAnalysisServiceBaseUrl": "http://localhost:4269/prezius-analysis/",
                "preziusBillingServiceBaseUrl": "http://localhost:4203/prezius-billing/",
                "preziusReportingServiceBaseUrl": "http://localhost:4206/prezius-reporting/",
                "preziusMatchmakingServiceBaseUrl": "http://localhost:4221/prezius-matchmaking/",
                "preziusRegisterServiceBaseUrl": "http://localhost:4290/prezius-register/",
                "preziusOrderServiceBaseUrl": "http://localhost:4200/prezius-order/",
                "preziusAuditServiceBaseUrl": "http://localhost:4265/prezius-audit/"
                                    }
                """;

        assertDoesNotThrow(() -> {
            mockMvc.perform(get(BASE_URL))
                   .andExpect(status().isOk())
                   .andExpect(content().json(expectedResponseBody))
                   .andReturn().getResponse();
        });

    }

    @Test
    void getServiceUrls_whenAuthenticatedUserRequests_thenStillAccessible() {
        final var expectedResponseBody = """
        {
                "preziusInputServiceBaseUrl": "http://localhost:4205/prezius-input",
                "preziusAnalysisServiceBaseUrl": "http://localhost:4269/prezius-analysis/",
                "preziusBillingServiceBaseUrl": "http://localhost:4203/prezius-billing/",
                "preziusReportingServiceBaseUrl": "http://localhost:4206/prezius-reporting/",
                "preziusMatchmakingServiceBaseUrl": "http://localhost:4221/prezius-matchmaking/",
                "preziusRegisterServiceBaseUrl": "http://localhost:4290/prezius-register/",
                "preziusOrderServiceBaseUrl": "http://localhost:4200/prezius-order/",
                "preziusAuditServiceBaseUrl": "http://localhost:4265/prezius-audit/"
        }
        """;

        final var token = authenticationWithToken(RoleConstants.OPERATION_READ);

        assertDoesNotThrow(() -> {
            mockMvc.perform(get(BASE_URL).with(authentication(token)))
                   .andExpect(status().isOk())
                   .andExpect(content().json(expectedResponseBody))
                   .andReturn().getResponse();
        });

    }

    @Test
    void getServiceUrls_whenUserWithoutRoleRequests_thenStillAccessible() {
        final var expectedResponseBody = """
        {
                "preziusInputServiceBaseUrl": "http://localhost:4205/prezius-input",
                "preziusAnalysisServiceBaseUrl": "http://localhost:4269/prezius-analysis/",
                "preziusBillingServiceBaseUrl": "http://localhost:4203/prezius-billing/",
                "preziusReportingServiceBaseUrl": "http://localhost:4206/prezius-reporting/",
                "preziusMatchmakingServiceBaseUrl": "http://localhost:4221/prezius-matchmaking/",
                "preziusRegisterServiceBaseUrl": "http://localhost:4290/prezius-register/",
                "preziusOrderServiceBaseUrl": "http://localhost:4200/prezius-order/",
                "preziusAuditServiceBaseUrl": "http://localhost:4265/prezius-audit/"
        }
        """;

        final var token = authenticationWithToken("other");

        assertDoesNotThrow(() -> {
            mockMvc.perform(get(BASE_URL).with(authentication(token)))
                   .andExpect(status().isOk())
                   .andExpect(content().json(expectedResponseBody))
                   .andReturn().getResponse();
        });

    }

    private JeapAuthenticationToken authenticationWithToken(final String operation) {
        final var role = SemanticApplicationRole.builder().system("prezius").resource(RoleConstants.RESOURCE_APPLICATION).operation(operation).build();
        return JeapAuthenticationTestTokenBuilder.create().withUserRoles(role).build();
    }

}