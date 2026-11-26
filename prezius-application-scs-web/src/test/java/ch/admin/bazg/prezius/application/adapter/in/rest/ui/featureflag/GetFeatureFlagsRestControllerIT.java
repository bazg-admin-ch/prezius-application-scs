package ch.admin.bazg.prezius.application.adapter.in.rest.ui.featureflag;

import ch.admin.bazg.prezius.application.common.ITBase;
import ch.admin.bit.jeap.security.test.resource.JeapAuthenticationTestTokenBuilder;
import ch.admin.bit.jeap.security.test.resource.configuration.JeapOAuth2IntegrationTestResourceConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
@Import({JeapOAuth2IntegrationTestResourceConfiguration.class})
class GetFeatureFlagsRestControllerIT extends ITBase {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void get_whenAuthenticated_thenReturnStatusOK() {
        final String url = "/ui-api/features";

        final var authentication = JeapAuthenticationTestTokenBuilder.create().build();

        assertDoesNotThrow(() -> {
            this.mockMvc.perform(get(url).with(authentication(authentication)))
                        .andExpect(status().isOk())
                        .andReturn().getResponse();
        });
    }

    @Test
    void get_whenNotAuthenticated_thenReturnStatus401() {
        final String url = "/ui-api/features";

        assertDoesNotThrow(() -> {
            this.mockMvc.perform(get(url))
                        .andExpect(status().isUnauthorized())
                        .andReturn().getResponse();
        });
    }

}
