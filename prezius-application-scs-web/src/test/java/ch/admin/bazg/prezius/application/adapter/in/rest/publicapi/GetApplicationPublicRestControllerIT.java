package ch.admin.bazg.prezius.application.adapter.in.rest.publicapi;

import ch.admin.bazg.prezius.application.application.ports.in.query.GetApplicationForPublicQuery;
import ch.admin.bazg.prezius.application.common.ITBase;
import ch.admin.bazg.prezius.application.domain.exception.ApplicationNotFoundException;
import ch.admin.bazg.prezius.application.domain.persisted.Application;
import ch.admin.bazg.prezius.application.domain.persisted.ApplicationGenerator;
import ch.admin.bazg.prezius.application.domain.persisted.BusinessPartner;
import ch.admin.bazg.prezius.application.domain.persisted.RegistrationReference;
import ch.admin.bazg.prezius.application.domain.persisted.RegistrationReferenceGenerator;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStatus;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationType;
import ch.admin.bazg.prezius.application.domain.valueobject.AuditStatus;
import ch.admin.bazg.prezius.common.domain.register.LicenceType;
import ch.admin.bit.jeap.security.resource.semanticAuthentication.SemanticApplicationRole;
import ch.admin.bit.jeap.security.resource.token.JeapAuthenticationToken;
import ch.admin.bit.jeap.security.test.resource.JeapAuthenticationTestTokenBuilder;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
class GetApplicationPublicRestControllerIT extends ITBase {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GetApplicationForPublicQuery getApplicationForPublicQuery;

    private static final String APPLICATION_API_URL = "/public-api/applications/{applicationId}";

    private static JeapAuthenticationToken authenticationWithGlobalRole(final String resource, final String operation) {
        final SemanticApplicationRole role = SemanticApplicationRole.builder()
                                                                    .system("prezius")
                                                                    .resource(resource)
                                                                    .operation(operation)
                                                                    .build();
        return JeapAuthenticationTestTokenBuilder.create()
                                                 .withUserRoles(role)
                                                 .build();
    }

    @Test
    void getApplication_whenGlobalRolePresent_thenApplicationReturned() throws Exception {
        final var applicationId = UUID.randomUUID();
        final var application = ApplicationGenerator.generate(a -> a.status(ApplicationStatus.SUBMITTED));
        ReflectionTestUtils.setField(application, "id", applicationId);
        when(getApplicationForPublicQuery.getApplication(applicationId))
                .thenReturn(new GetApplicationForPublicQuery.Output(application, null));

        final var token = authenticationWithGlobalRole("application", "read");

        mockMvc.perform(get(APPLICATION_API_URL, applicationId).with(authentication(token)))
               .andExpect(status().isOk());

        verify(getApplicationForPublicQuery).getApplication(applicationId);
    }

    @Test
    void getApplication_whenWrongResourceName_then403() throws Exception {
        final var applicationId = UUID.randomUUID();
        final var token = authenticationWithGlobalRole("wrong-resource", "read");

        mockMvc.perform(get(APPLICATION_API_URL, applicationId).with(authentication(token)))
               .andExpect(status().isForbidden());

        verify(getApplicationForPublicQuery, never()).getApplication(any());
    }

    @Test
    void getApplication_whenWrongOperationName_then403() throws Exception {
        final var applicationId = UUID.randomUUID();
        final var token = authenticationWithGlobalRole("application", "write");

        mockMvc.perform(get(APPLICATION_API_URL, applicationId).with(authentication(token)))
               .andExpect(status().isForbidden());

        verify(getApplicationForPublicQuery, never()).getApplication(any());
    }

    @Test
    void getApplication_whenRolePresentOnlyForBusinessPartner_then403() throws Exception {
        final var applicationId = UUID.randomUUID();
        final SemanticApplicationRole role = SemanticApplicationRole.builder()
                                                                    .system("prezius")
                                                                    .resource("application")
                                                                    .operation("read")
                                                                    .build();
        final var token = JeapAuthenticationTestTokenBuilder.create()
                                                            .withBusinessPartnerRoles("BP-123456", role)
                                                            .build();

        mockMvc.perform(get(APPLICATION_API_URL, applicationId).with(authentication(token)))
               .andExpect(status().isForbidden());

        verify(getApplicationForPublicQuery, never()).getApplication(any());
    }

    @Test
    void getApplication_whenRolePresentOnlyForTenant_then403() throws Exception {
        final var applicationId = UUID.randomUUID();
        final SemanticApplicationRole role = SemanticApplicationRole.builder()
                                                                    .system("prezius")
                                                                    .resource("application")
                                                                    .operation("read")
                                                                    .tenant("whatever")
                                                                    .build();

        final var token = JeapAuthenticationTestTokenBuilder.create()
                                                            .withUserRoles(role)
                                                            .build();

        mockMvc.perform(get(APPLICATION_API_URL, applicationId).with(authentication(token)))
               .andExpect(status().isForbidden());

        verify(getApplicationForPublicQuery, never()).getApplication(any());
    }

    @Test
    void getApplication_whenApplicationNotFound_then404() throws Exception {
        final var applicationId = UUID.randomUUID();
        when(getApplicationForPublicQuery.getApplication(applicationId)).thenThrow(new ApplicationNotFoundException(applicationId));

        final var token = authenticationWithGlobalRole("application", "read");

        mockMvc.perform(get(APPLICATION_API_URL, applicationId).with(authentication(token)))
               .andExpect(status().isNotFound());

        verify(getApplicationForPublicQuery).getApplication(applicationId);
    }

    @Test
    void getApplication_whenNoAuthToken_thenClientError() throws Exception {
        final var applicationId = UUID.randomUUID();

        mockMvc.perform(get(APPLICATION_API_URL, applicationId))
               .andExpect(status().is4xxClientError());

        verify(getApplicationForPublicQuery, never()).getApplication(any());
    }

    @Test
    void getApplication_happyPath_verifyJsonResponse() throws Exception {
        final var applicationId = UUID.fromString("11111111-1111-1111-1111-111111111111");
        final var markImageSourceRegistrationId = UUID.fromString("00000000-0000-0000-0000-000000000001");
        final var subjectRegistrationId = UUID.fromString("00000000-0000-0000-0000-000000000003");
        final var requiredRegistrationId = UUID.fromString("00000000-0000-0000-0000-000000000002");
        final RegistrationReference registrationReference = RegistrationReferenceGenerator.generate(r -> r.registrationId(markImageSourceRegistrationId));
        final var businessPartner = BusinessPartner.builder()
                                                   .id("BP-123456")
                                                   .name("Test Business Partner")
                                                   .build();
        final var createdAt = Instant.parse("2025-11-15T10:30:00Z");
        final var application = Application.builder()
                                           .status(ApplicationStatus.SUBMITTED)
                                           .registrationDetailType(LicenceType.ASSAYER_LICENCE)
                                           .createdAt(createdAt)
                                           .businessPartner(businessPartner)
                                           .businessId("251115-PMAP-00-000001")
                                           .markImageSourceRegistration(registrationReference)
                                           .subjectRegistrationId(subjectRegistrationId)
                                           .requiredRegistrationId(requiredRegistrationId)
                                           .applicationType(ApplicationType.NEW_REGISTRATION)
                                           .auditStatus(AuditStatus.PENDING)
                                           .build();
        ReflectionTestUtils.setField(application, "id", applicationId);

        final var subjectRegistrationExpiresOn = LocalDate.of(2030, 9, 2);
        when(getApplicationForPublicQuery.getApplication(applicationId))
                .thenReturn(new GetApplicationForPublicQuery.Output(application, subjectRegistrationExpiresOn));

        final var token = authenticationWithGlobalRole("application", "read");

        mockMvc.perform(get(APPLICATION_API_URL, applicationId).with(authentication(token)))
               .andExpect(status().isOk())
               .andExpect(content().contentType(MediaType.APPLICATION_JSON))
               .andExpect(content().json("""
                                                 {
                                                   "charactersCombination": null,
                                                   "numbersCombination": null,
                                                   "markFrameIds": [],
                                                   "markDescriptorIds": [],
                                                   "businessPartnerId": "BP-123456",
                                                   "registrationDetailType": "ASSAYER_LICENCE",
                                                   "status": "SUBMITTED",
                                                   "submittedAt": "2025-11-15",
                                                   "markImageSourceRegistrationId":"00000000-0000-0000-0000-000000000001",
                                                   "subjectRegistrationId": "00000000-0000-0000-0000-000000000003",
                                                   "requiredRegistrationId": "00000000-0000-0000-0000-000000000002",
                                                   "applicationType": "NEW_REGISTRATION",
                                                   "auditPending": true,
                                                   "businessId": "251115-PMAP-00-000001",
                                                   "subjectRegistrationExpiresOn": "2030-09-02"
                                                 }
                                                 """, JsonCompareMode.STRICT));

        verify(getApplicationForPublicQuery).getApplication(applicationId);
    }
}
