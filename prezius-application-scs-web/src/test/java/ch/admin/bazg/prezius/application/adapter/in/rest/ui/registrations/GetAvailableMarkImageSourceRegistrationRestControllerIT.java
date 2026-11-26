package ch.admin.bazg.prezius.application.adapter.in.rest.ui.registrations;

import ch.admin.bazg.prezius.application.adapter.in.rest.ui.RoleConstants;
import ch.admin.bazg.prezius.application.application.ports.in.usecase.DetermineAvailableMarkImageSourceRegistrationUseCase;
import ch.admin.bazg.prezius.application.common.ITBase;
import ch.admin.bazg.prezius.application.domain.persisted.RegistrationReferenceGenerator;
import ch.admin.bazg.prezius.common.domain.register.MarkType;
import ch.admin.bit.jeap.security.resource.semanticAuthentication.SemanticApplicationRole;
import ch.admin.bit.jeap.security.resource.token.JeapAuthenticationToken;
import ch.admin.bit.jeap.security.test.resource.JeapAuthenticationTestTokenBuilder;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
class GetAvailableMarkImageSourceRegistrationRestControllerIT extends ITBase {

    private static final String BUSINESS_PARTNER_ID = "10000012345";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DetermineAvailableMarkImageSourceRegistrationUseCase determineAvailableMarkImageSourceRegistrationUseCase;

    private static final String API_URL = "/ui-api/available-mark-image-source-registrations";

    @Test
    void whenCorrectRequest_thenReturnCreatedAndPassesMappedInputToUseCase() {
        final var registrationDetailType = MarkType.INDIVIDUAL_MELTERS_MARK;
        final var businessId = "123456789";
        final var registrationReference = RegistrationReferenceGenerator.generate(ref -> ref
                .registrationDetailType(registrationDetailType)
                .businessId(businessId));
        DetermineAvailableMarkImageSourceRegistrationUseCase.Output output = new DetermineAvailableMarkImageSourceRegistrationUseCase.Output(
                List.of(registrationReference));
        when(determineAvailableMarkImageSourceRegistrationUseCase.determine(any())).thenReturn(output);
        final var token = authenticationWithBpToken(RoleConstants.OPERATION_CREATE);

        assertDoesNotThrow(() -> {
            mockMvc.perform(get(API_URL).with(authentication(token))
                                         .contentType(MediaType.APPLICATION_JSON)
                                         .param("applicationRegistrationDetailType", registrationDetailType.name()))
                   .andExpect(status().isOk())
                   .andExpect(content().json("""
                        {
                          "registrations":
                            [
                              {
                                "id": "%s",
                                "businessId": "%s",
                                "registrationDetailType": "INDIVIDUAL_MELTERS_MARK"
                              }
                            ]
                        }
                        """.formatted(registrationReference.getRegistrationId(), businessId), JsonCompareMode.STRICT));
        });

        verify(determineAvailableMarkImageSourceRegistrationUseCase).determine(
                new DetermineAvailableMarkImageSourceRegistrationUseCase.Input(registrationDetailType, BUSINESS_PARTNER_ID)
        );
    }

    @Test
    void whenCalledWithWrongBpRole_thenReturn403() {
        assertDoesNotThrow(() -> {
            mockMvc.perform(get(API_URL).with(authentication(authenticationWithBpToken("test")))
                                         .contentType(MediaType.APPLICATION_JSON)
                                         .param("applicationRegistrationDetailType", "INDIVIDUAL_MELTERS_MARK"))
                   .andExpect(status().isForbidden());
        });
    }

    @Test
    void whenCalledWithUserRoleToken_thenReturn403() {
        final var role = SemanticApplicationRole.builder().system("prezius").resource("application").operation("read").build();
        final var userToken = JeapAuthenticationTestTokenBuilder.create().withUserRoles(role).build();
        assertDoesNotThrow(() -> {
            mockMvc.perform(get(API_URL).with(authentication(userToken))
                                         .contentType(MediaType.APPLICATION_JSON)
                                         .param("applicationRegistrationDetailType", "INDIVIDUAL_MELTERS_MARK"))
                   .andExpect(status().isForbidden());
        });
    }

    private JeapAuthenticationToken authenticationWithBpToken(final String operation) {
        final var role = SemanticApplicationRole.builder().system("prezius").resource(RoleConstants.RESOURCE_APPLICATION).operation(operation).build();
        return JeapAuthenticationTestTokenBuilder.create().withBusinessPartnerRoles(BUSINESS_PARTNER_ID, role).build();
    }
}
