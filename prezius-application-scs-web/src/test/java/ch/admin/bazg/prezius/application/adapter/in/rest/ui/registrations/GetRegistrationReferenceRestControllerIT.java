package ch.admin.bazg.prezius.application.adapter.in.rest.ui.registrations;

import ch.admin.bazg.prezius.application.adapter.in.rest.ui.RoleConstants;
import ch.admin.bazg.prezius.application.common.ITBase;
import ch.admin.bazg.prezius.application.domain.persisted.BusinessPartnerGenerator;
import ch.admin.bazg.prezius.application.domain.persisted.RegistrationReference;
import ch.admin.bazg.prezius.common.domain.register.MarkType;
import ch.admin.bit.jeap.security.resource.semanticAuthentication.SemanticApplicationRole;
import ch.admin.bit.jeap.security.resource.token.JeapAuthenticationToken;
import ch.admin.bit.jeap.security.test.resource.JeapAuthenticationTestTokenBuilder;
import ch.admin.bit.jeap.security.test.resource.configuration.JeapOAuth2IntegrationTestResourceConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
@Import({JeapOAuth2IntegrationTestResourceConfiguration.class})
class GetRegistrationReferenceRestControllerIT extends ITBase {

    private static final String BUSINESS_PARTNER_ID = "10000012345";
    private static final String API_URL = "/ui-api/registration-references/";

    @Autowired
    private MockMvc mockMvc;

    @Test
    void whenRegistrationExists_thenReturnRegistrationReference() throws Exception {
        final var businessPartner = BusinessPartnerGenerator.generate();
        businessPartnerRepository.save(businessPartner);
        final var registrationId = UUID.randomUUID();
        final var businessId = "260101-PMAP-00-123456";
        final var registrationReference = RegistrationReference.createNew(
                registrationId, businessId, MarkType.RESPONSIBILITY_MARK,
                LocalDate.of(2025, 1, 1), LocalDate.of(2025, 1, 15),
                LocalDate.of(2035, 1, 15), true,
                businessPartner, null);
        registrationReferenceRepository.save(registrationReference);

        final var token = authenticationWithBpToken(RoleConstants.OPERATION_READ);

        mockMvc.perform(get(API_URL + registrationId).with(authentication(token))
                       .contentType(MediaType.APPLICATION_JSON))
               .andExpect(status().isOk())
               .andExpect(content().json("""
                       {
                         "registrationId": "%s",
                         "businessId": "%s",
                         "registrationDetailType": "RESPONSIBILITY_MARK"
                       }
                       """.formatted(registrationId, businessId), JsonCompareMode.STRICT));
    }

    @Test
    void whenRegistrationDoesNotExist_thenReturn404() throws Exception {
        final var token = authenticationWithBpToken(RoleConstants.OPERATION_READ);
        final var nonExistentId = UUID.randomUUID();

        mockMvc.perform(get(API_URL + nonExistentId).with(authentication(token))
                       .contentType(MediaType.APPLICATION_JSON))
               .andExpect(status().isNotFound());
    }

    @Test
    void whenNotAuthenticated_thenReturn401() throws Exception {
        final var registrationId = UUID.randomUUID();

        mockMvc.perform(get(API_URL + registrationId)
                       .contentType(MediaType.APPLICATION_JSON))
               .andExpect(status().isUnauthorized());
    }

    private JeapAuthenticationToken authenticationWithBpToken(final String operation) {
        final var role = SemanticApplicationRole.builder().system("prezius").resource(RoleConstants.RESOURCE_APPLICATION).operation(operation).build();
        return JeapAuthenticationTestTokenBuilder.create().withBusinessPartnerRoles(BUSINESS_PARTNER_ID, role).build();
    }
}
