package ch.admin.bazg.prezius.application.adapter.in.rest.ui.applications;

import ch.admin.bazg.prezius.application.adapter.in.rest.ui.RoleConstants;
import ch.admin.bazg.prezius.application.application.ports.out.external.GetMarkImagePort;
import ch.admin.bazg.prezius.application.common.ITBase;
import ch.admin.bazg.prezius.application.domain.exception.MarkImageNotFoundException;
import ch.admin.bazg.prezius.application.domain.valueobject.MarkImage;
import ch.admin.bit.jeap.security.resource.semanticAuthentication.SemanticApplicationRole;
import ch.admin.bit.jeap.security.resource.token.JeapAuthenticationToken;
import ch.admin.bit.jeap.security.test.resource.JeapAuthenticationTestTokenBuilder;
import ch.admin.bit.jeap.security.test.resource.configuration.JeapOAuth2IntegrationTestResourceConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
@Import({JeapOAuth2IntegrationTestResourceConfiguration.class})
class GetMarkImageRestControllerIT extends ITBase {

    private static final String API_URL = "/ui-api/applications/%s/mark-image";
    private static final byte[] MARK_IMAGE_BYTES = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47};

    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private GetMarkImagePort getMarkImagePort;

    @Test
    void whenMarkImageExists_thenReturnImageWithItsContentType() throws Exception {
        final var applicationId = UUID.randomUUID();
        when(getMarkImagePort.getMarkImage(applicationId)).thenReturn(new MarkImage(MARK_IMAGE_BYTES, "image/png"));

        mockMvc.perform(get(API_URL.formatted(applicationId))
                       .with(authentication(employeeToken(RoleConstants.OPERATION_UPDATE))))
               .andExpect(status().isOk())
               .andExpect(header().string(HttpHeaders.CONTENT_TYPE, "image/png"))
               .andExpect(content().bytes(MARK_IMAGE_BYTES));
    }

    @Test
    void whenApplicationHasNoMarkImage_thenReturn404() throws Exception {
        final var applicationId = UUID.randomUUID();
        when(getMarkImagePort.getMarkImage(applicationId)).thenThrow(new MarkImageNotFoundException(applicationId));

        mockMvc.perform(get(API_URL.formatted(applicationId))
                       .with(authentication(employeeToken(RoleConstants.OPERATION_UPDATE))))
               .andExpect(status().isNotFound());
    }

    @Test
    void whenUserLacksMarkLicenceUpdateRole_thenReturn403() throws Exception {
        mockMvc.perform(get(API_URL.formatted(UUID.randomUUID()))
                       .with(authentication(employeeToken(RoleConstants.OPERATION_READ))))
               .andExpect(status().isForbidden());
    }

    @Test
    void whenNotAuthenticated_thenReturn401() throws Exception {
        mockMvc.perform(get(API_URL.formatted(UUID.randomUUID())))
               .andExpect(status().isUnauthorized());
    }

    private static JeapAuthenticationToken employeeToken(final String operation) {
        final var role = SemanticApplicationRole.builder()
                                                .system("prezius")
                                                .resource(RoleConstants.RESOURCE_MARK_LICENCE_APPLICATION)
                                                .operation(operation)
                                                .build();
        return JeapAuthenticationTestTokenBuilder.create().withUserRoles(role).build();
    }
}
