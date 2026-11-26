package ch.admin.bazg.prezius.application.adapter.in.rest.ui.lifecylce;

import ch.admin.bazg.prezius.application.adapter.in.rest.ui.RoleConstants;
import ch.admin.bazg.prezius.application.application.ports.in.usecase.CreateApplicationUseCase;
import ch.admin.bazg.prezius.application.common.ITBase;
import ch.admin.bazg.prezius.application.domain.valueobject.MarkImageSourceType;
import ch.admin.bazg.prezius.common.domain.register.MarkType;
import ch.admin.bazg.prezius.common.domain.register.RegistrationDetailType;
import ch.admin.bit.jeap.security.resource.semanticAuthentication.SemanticApplicationRole;
import ch.admin.bit.jeap.security.resource.token.JeapAuthenticationToken;
import ch.admin.bit.jeap.security.test.resource.JeapAuthenticationTestTokenBuilder;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
class CreateApplicationUiRestControllerIT extends ITBase {

    private static final String BUSINESS_PARTNER_ID = "10000012345";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CreateApplicationUseCase createApplicationUseCase;

    private static final String API_URL = "/ui-api/applications";

    @Test
    void whenCorrectRenewalRequest_thenReturnCreatedAndPassesMappedInputToUseCase() {
        final var subjectRegistrationId = UUID.randomUUID();
        final var expectedApplicationId = UUID.randomUUID();
        final String expectedResponseBody = """
                {
                  "id": "%s"
                }
                """.formatted(expectedApplicationId);
        final String validRenewalRequestBody = """
                {
                  "applicationType": "RENEWAL",
                  "businessActivity": "Some activity",
                  "subjectRegistrationId": "%s"
                }
                """.formatted(subjectRegistrationId);
        when(createApplicationUseCase.processRenewal(any(), any(), any(), any())).thenReturn(expectedApplicationId);

        assertDoesNotThrow(() -> {
            mockMvc.perform(post(API_URL).with(authentication(authenticationWithBpToken(RoleConstants.OPERATION_CREATE)))
                                         .contentType(MediaType.APPLICATION_JSON)
                                         .content(validRenewalRequestBody)
                           )
                   .andExpect(status().isCreated())
                   .andExpect(content().json(expectedResponseBody));
        });

        verify(createApplicationUseCase).processRenewal(BUSINESS_PARTNER_ID, "Some activity", null, subjectRegistrationId);
    }

    @Test
    void whenCorrectDeletionRequest_thenReturnCreatedAndPassesMappedInputToUseCase() {
        final var subjectRegistrationId = UUID.randomUUID();
        final var expectedApplicationId = UUID.randomUUID();
        final String expectedResponseBody = """
                {
                  "id": "%s"
                }
                """.formatted(expectedApplicationId);
        final String validDeletionRequestBody = """
                {
                  "applicationType": "DELETION",
                  "subjectRegistrationId": "%s"
                }
                """.formatted(subjectRegistrationId);
        when(createApplicationUseCase.processDeletion(any(), any())).thenReturn(expectedApplicationId);

        assertDoesNotThrow(() -> {
            mockMvc.perform(post(API_URL).with(authentication(authenticationWithBpToken(RoleConstants.OPERATION_CREATE)))
                                         .contentType(MediaType.APPLICATION_JSON)
                                         .content(validDeletionRequestBody)
                           )
                   .andExpect(status().isCreated())
                   .andExpect(content().json(expectedResponseBody));
        });

        verify(createApplicationUseCase).processDeletion(BUSINESS_PARTNER_ID, subjectRegistrationId);
    }

    @Test
    void whenCorrectRequest_thenReturnCreatedAndPassesMappedInputToUseCase() {
        final var registrationDetailType = MarkType.RESPONSIBILITY_MARK;
        final var markImageSourceRegistrationId = UUID.randomUUID();
        final var expectedApplicationId = UUID.randomUUID();
        final String expectedResponseBody = """
                {
                  "id": "%s"
                }
                """.formatted(expectedApplicationId);
        when(createApplicationUseCase.processNewRegistration(any(), any(), any(), any(), any(), any())).thenReturn(expectedApplicationId);

        assertDoesNotThrow(() -> {
            mockMvc.perform(post(API_URL).with(authentication(authenticationWithBpToken(RoleConstants.OPERATION_CREATE)))
                                         .contentType(MediaType.APPLICATION_JSON)
                                         .content(createValidRequestBodyForNewRegistration(registrationDetailType, markImageSourceRegistrationId))
                           )
                   .andExpect(status().isCreated())
                   .andExpect(content().json(expectedResponseBody));
        });

        verify(createApplicationUseCase).processNewRegistration(
                BUSINESS_PARTNER_ID,
                registrationDetailType,
                "Some activity",
                null,
                markImageSourceRegistrationId,
                MarkImageSourceType.FROM_EXISTING_REGISTRATION
        );
    }

    @Test
    void whenCalledWithWrongBpRole_thenReturn403() {
        assertDoesNotThrow(() -> {
            mockMvc.perform(post(API_URL).with(authentication(authenticationWithBpToken("test")))
                                         .contentType(MediaType.APPLICATION_JSON)
                                         .content(createValidRequestBodyForNewRegistration(MarkType.RESPONSIBILITY_MARK, UUID.randomUUID()))
                           )
                   .andExpect(status().isForbidden());
        });
    }

    @Test
    void whenCalledWithUserRoleToken_thenReturn403() {
        final var role = SemanticApplicationRole.builder().system("prezius").resource("application").operation("read").build();
        final var userToken = JeapAuthenticationTestTokenBuilder.create().withUserRoles(role).build();
        assertDoesNotThrow(() -> {
            mockMvc.perform(post(API_URL).with(authentication(userToken))
                                         .contentType(MediaType.APPLICATION_JSON)
                                         .content(createValidRequestBodyForNewRegistration(MarkType.RESPONSIBILITY_MARK, UUID.randomUUID()))
                           )
                   .andExpect(status().isForbidden());
        });
    }

    @Test
    void whenCalledWithBpTokenOfTwoDifferentBps_thenReturn403() {
        final var role = SemanticApplicationRole.builder().system("prezius").resource("application").operation("read").build();
        final var invalidBpToken = JeapAuthenticationTestTokenBuilder
                .create()
                .withBusinessPartnerRoles("bp1", role)
                .withBusinessPartnerRoles("bp2", role)
                .build();
        assertDoesNotThrow(() -> {
            mockMvc.perform(post(API_URL).with(authentication(invalidBpToken))
                                         .contentType(MediaType.APPLICATION_JSON)
                                         .content(createValidRequestBodyForNewRegistration(MarkType.RESPONSIBILITY_MARK, UUID.randomUUID())))
                   .andExpect(status().isForbidden());
        });
    }

    private JeapAuthenticationToken authenticationWithBpToken(final String operation) {
        final var role = SemanticApplicationRole.builder().system("prezius").resource(RoleConstants.RESOURCE_APPLICATION).operation(operation).build();
        return JeapAuthenticationTestTokenBuilder.create().withBusinessPartnerRoles(BUSINESS_PARTNER_ID, role).build();
    }

    private String createValidRequestBodyForNewRegistration(final RegistrationDetailType registrationDetailType, final UUID markImageSourceRegistrationId) {
        return """
                {
                  "applicationType": "NEW_REGISTRATION",
                  "registrationDetailType": "%s",
                  "businessActivity": "Some activity",
                  "markImageSourceRegistrationId": "%s",
                  "markImageSourceType": "FROM_EXISTING_REGISTRATION"
                }
                """.formatted(registrationDetailType.getName(), markImageSourceRegistrationId);
    }
}
