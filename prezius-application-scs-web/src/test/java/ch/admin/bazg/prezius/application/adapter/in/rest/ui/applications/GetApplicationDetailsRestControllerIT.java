package ch.admin.bazg.prezius.application.adapter.in.rest.ui.applications;

import ch.admin.bazg.prezius.application.adapter.in.rest.ui.RoleConstants;
import ch.admin.bazg.prezius.application.application.ports.common.ApplicationAuthorizationServiceInput;
import ch.admin.bazg.prezius.application.application.ports.in.query.GetApplicationForUserQuery;
import ch.admin.bazg.prezius.application.application.ports.in.usecase.DetermineAvailableActionsUseCase;
import ch.admin.bazg.prezius.application.application.ports.in.usecase.DetermineProgressUseCase;
import ch.admin.bazg.prezius.application.common.ITBase;
import ch.admin.bazg.prezius.application.domain.domainservice.transition.TransitionGuard;
import ch.admin.bazg.prezius.application.domain.exception.ApplicationNotFoundException;
import ch.admin.bazg.prezius.application.domain.persisted.Application;
import ch.admin.bazg.prezius.application.domain.persisted.ApplicationGenerator;
import ch.admin.bazg.prezius.application.domain.persisted.ApplicationStatusHistoryGenerator;
import ch.admin.bazg.prezius.application.domain.persisted.BusinessPartner;
import ch.admin.bazg.prezius.application.domain.persisted.BusinessPartnerGenerator;
import ch.admin.bazg.prezius.application.domain.persisted.DocumentStatusTracker;
import ch.admin.bazg.prezius.application.domain.persisted.RegistrationReference;
import ch.admin.bazg.prezius.application.domain.valueobject.ActorType;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStatus;
import ch.admin.bazg.prezius.application.domain.valueobject.MarkImageSourceType;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationType;
import ch.admin.bazg.prezius.application.domain.valueobject.OtherAction;
import ch.admin.bazg.prezius.application.domain.valueobject.StatusChangeAction;
import ch.admin.bazg.prezius.common.domain.documents.DocumentType;
import ch.admin.bazg.prezius.common.domain.register.AgreementType;
import ch.admin.bazg.prezius.common.domain.register.LicenceType;
import ch.admin.bazg.prezius.common.domain.register.MarkType;
import ch.admin.bazg.prezius.common.domain.register.RegistrationType;
import ch.admin.bit.jeap.security.resource.semanticAuthentication.SemanticApplicationRole;
import ch.admin.bit.jeap.security.resource.token.JeapAuthenticationToken;
import ch.admin.bit.jeap.security.test.resource.JeapAuthenticationTestTokenBuilder;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.Month;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.argThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
class GetApplicationDetailsRestControllerIT extends ITBase {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GetApplicationForUserQuery getApplicationForUserQuery;
    @MockitoBean
    private DetermineAvailableActionsUseCase determineAvailableActionsUseCase;
    @MockitoBean
    private DetermineProgressUseCase determineProgressUseCase;

    private static final String APPLICATION_API_URL = "/ui-api/applications/{applicationId}";
    private static final String ACTION_API_URL = APPLICATION_API_URL + "/actions";

    // Helper to mock ApplicationForUserQuery and return Application and DocumentStatusTracker
    private void mockApplicationForUserQuery(final Application application, final List<DocumentStatusTracker> documentStatusTracker) {
        when(getApplicationForUserQuery.get(argThat(argument -> argument.applicationId().equals(application.getId())))).thenReturn(
                new GetApplicationForUserQuery.Output(application, documentStatusTracker));
    }

    // Helper to verify query call
    private void verifyGetApplicationForUserQueryCalledWith(final UUID appId, final ActorType actorType, final String bpId, final List<RegistrationType> allowedTypes) {
        final var expectedInput = new ApplicationAuthorizationServiceInput(appId, actorType, bpId, allowedTypes);
        final var inputCaptor = ArgumentCaptor.forClass(ApplicationAuthorizationServiceInput.class);
        verify(getApplicationForUserQuery).get(inputCaptor.capture());
        final var capturedInput = inputCaptor.getValue();

        assertThat(capturedInput.applicationId()).isEqualTo(expectedInput.applicationId());
        assertThat(capturedInput.authenticatedActorType()).isEqualTo(expectedInput.authenticatedActorType());
        assertThat(capturedInput.allowedBusinessPartnerId()).isEqualTo(expectedInput.allowedBusinessPartnerId());
        assertThat(capturedInput.allowedTypes()).containsExactlyInAnyOrderElementsOf(expectedInput.allowedTypes());
    }

    // Helper to mock DetermineAvailableActionsUseCase
    private void mockDetermineAvailableActionsUseCase(final UUID applicationId) {
        when(determineAvailableActionsUseCase.process(argThat(argument -> argument.applicationId().equals(applicationId)))).thenReturn(
                new DetermineAvailableActionsUseCase.Output(
                        List.of(
                                new DetermineAvailableActionsUseCase.StatusChangeActionItem(
                                        StatusChangeAction.ACCEPT,
                                        ApplicationStatus.SUBMITTED,
                                        Boolean.TRUE,
                                        null),
                                new DetermineAvailableActionsUseCase.StatusChangeActionItem(
                                        StatusChangeAction.REQUEST_REVISION,
                                        ApplicationStatus.AWAITING_CUSTOMER_ACTION,
                                        Boolean.FALSE,
                                        TransitionGuard.ViolatedReasonType.INVOICE_NOT_PAID)),
                        List.of(
                                new DetermineAvailableActionsUseCase.OtherActionItem(
                                        OtherAction.EDIT_DOCUMENTS),
                                new DetermineAvailableActionsUseCase.OtherActionItem(
                                        OtherAction.DELETE_APPLICATION))));
    }

    // Helper to verify query call
    private void verifyDetermineAvailableActionsUseCaseCalledWith(final UUID appId, final ActorType actorType, final String bpId, final List<RegistrationType> allowedTypes) {
        final var expectedInput = new ApplicationAuthorizationServiceInput(appId, actorType, bpId, allowedTypes);
        final var inputCaptor = ArgumentCaptor.forClass(ApplicationAuthorizationServiceInput.class);
        verify(determineAvailableActionsUseCase).process(inputCaptor.capture());
        final var capturedInput = inputCaptor.getValue();

        assertThat(capturedInput.applicationId()).isEqualTo(expectedInput.applicationId());
        assertThat(capturedInput.authenticatedActorType()).isEqualTo(expectedInput.authenticatedActorType());
        assertThat(capturedInput.allowedBusinessPartnerId()).isEqualTo(expectedInput.allowedBusinessPartnerId());
        assertThat(capturedInput.allowedTypes()).containsExactlyInAnyOrderElementsOf(expectedInput.allowedTypes());
    }

    // Helper to create an employee authentication token with given operation and resource(s)
    private static JeapAuthenticationToken authenticationWithEmployeeToken(final String operation, final String... resources) {
        final var roles = Arrays.stream(resources).map(resource -> SemanticApplicationRole.builder()
                                                                                          .system("prezius")
                                                                                          .resource(resource)
                                                                                          .operation(operation)
                                                                                          .build())
                                .toList();
        return JeapAuthenticationTestTokenBuilder.create().withUserRoles(roles).build();
    }

    // Helper to create a business partner authentication token with given operation and business partner id
    private static JeapAuthenticationToken authenticationWithBpToken(final String operation, final String businessPartnerId) {
        final SemanticApplicationRole role = SemanticApplicationRole.builder()
                                                                    .system("prezius")
                                                                    .resource(RoleConstants.RESOURCE_APPLICATION)
                                                                    .operation(operation)
                                                                    .build();
        return JeapAuthenticationTestTokenBuilder.create()
                                                 .withBusinessPartnerRoles(businessPartnerId, role)
                                                 .build();
    }

    @Test
    void getApplication_whenEmployeeWithMarkLicenceRole_thenApplicationReturned() throws Exception {
        final Application application = ApplicationGenerator.generate(b -> b.status(ApplicationStatus.SUBMITTED));
        mockApplicationForUserQuery(application, Collections.emptyList());
        final var token = authenticationWithEmployeeToken(RoleConstants.OPERATION_READ, RoleConstants.RESOURCE_MARK_LICENCE_APPLICATION);
        mockMvc.perform(get(APPLICATION_API_URL, application.getId()).with(authentication(token)))
               .andExpect(status().isOk());
        verifyGetApplicationForUserQueryCalledWith(application.getId(), ActorType.EMPLOYEE_EMK, null, List.of(RegistrationType.MARK, RegistrationType.LICENCE));
    }

    @Test
    void getApplication_whenEmployeeWithAgreementRole_thenApplicationReturned() throws Exception {
        final Application application = ApplicationGenerator.generate(b -> b.status(ApplicationStatus.SUBMITTED).registrationDetailType(AgreementType.AGREEMENT_TYPE_ONE));
        mockApplicationForUserQuery(application, Collections.emptyList());
        final var token = authenticationWithEmployeeToken(RoleConstants.OPERATION_READ, "agreement-application");
        mockMvc.perform(get(APPLICATION_API_URL, application.getId()).with(authentication(token)))
               .andExpect(status().isOk());
        verifyGetApplicationForUserQueryCalledWith(application.getId(), ActorType.EMPLOYEE_EMK, null, List.of(RegistrationType.AGREEMENT));
    }

    @Test
    void getApplication_whenEmployeeWithAgreementAndMarkLicenceRole_thenApplicationReturned() throws Exception {
        final Application application = ApplicationGenerator.generate(b -> b.status(ApplicationStatus.SUBMITTED).registrationDetailType(AgreementType.AGREEMENT_TYPE_ONE));
        mockApplicationForUserQuery(application, Collections.emptyList());
        final var token = authenticationWithEmployeeToken(RoleConstants.OPERATION_READ, RoleConstants.RESOURCE_AGREEMENT_APPLICATION,
                                                          RoleConstants.RESOURCE_MARK_LICENCE_APPLICATION);
        mockMvc.perform(get(APPLICATION_API_URL, application.getId()).with(authentication(token)))
               .andExpect(status().isOk());
        verifyGetApplicationForUserQueryCalledWith(application.getId(), ActorType.EMPLOYEE_EMK, null,
                                                   List.of(RegistrationType.AGREEMENT, RegistrationType.MARK, RegistrationType.LICENCE));
    }

    @Test
    void getApplication_whenBpWithCorrectRole_thenApplicationReturned() throws Exception {
        final Application application = ApplicationGenerator.generate(b -> b.status(ApplicationStatus.SUBMITTED));
        mockApplicationForUserQuery(application, Collections.emptyList());
        final var token = authenticationWithBpToken(RoleConstants.OPERATION_READ, application.getBusinessPartner().getId());
        mockMvc.perform(get(APPLICATION_API_URL, application.getId()).with(authentication(token)))
               .andExpect(status().isOk());
        verifyGetApplicationForUserQueryCalledWith(application.getId(), ActorType.BUSINESS_PARTNER, application.getBusinessPartner().getId(), Collections.emptyList());
    }

    @Test
    void getApplication_whenUserBpRoleWrongOperation_then403() throws Exception {
        final Application application = ApplicationGenerator.generate(b -> b.status(ApplicationStatus.SUBMITTED));
        final var token = authenticationWithBpToken("notread", application.getBusinessPartner().getId());
        mockMvc.perform(get(APPLICATION_API_URL, application.getId()).with(authentication(token)))
               .andExpect(status().isForbidden());
        verify(getApplicationForUserQuery, never()).get(any());
    }

    @Test
    void getApplication_whenUserEmployeeRoleWrongResource_then403() throws Exception {
        final Application application = ApplicationGenerator.generate(b -> b.status(ApplicationStatus.SUBMITTED));
        final var token = authenticationWithEmployeeToken(RoleConstants.OPERATION_READ, "some-other-resource");
        mockMvc.perform(get(APPLICATION_API_URL, application.getId()).with(authentication(token)))
               .andExpect(status().isForbidden());
        verify(getApplicationForUserQuery, never()).get(any());
    }

    @Test
    void getApplication_whenUserEmployeeRoleWrongOperation_then403() throws Exception {
        final Application application = ApplicationGenerator.generate(b -> b.status(ApplicationStatus.SUBMITTED));
        final var token = authenticationWithEmployeeToken("some-made-up-operation", RoleConstants.RESOURCE_MARK_LICENCE_APPLICATION);
        mockMvc.perform(get(APPLICATION_API_URL, application.getId()).with(authentication(token)))
               .andExpect(status().isForbidden());
        verify(getApplicationForUserQuery, never()).get(any());
    }

    @Test
    void getApplication_whenUserWithMultipleBpRoles_then403() throws Exception {
        final Application application = ApplicationGenerator.generate(b -> b.status(ApplicationStatus.SUBMITTED));
        final var role = SemanticApplicationRole.builder().system("prezius").resource(RoleConstants.RESOURCE_APPLICATION).operation(RoleConstants.OPERATION_READ).build();
        final var token = JeapAuthenticationTestTokenBuilder.create().withBusinessPartnerRoles("bp1", role).withBusinessPartnerRoles("bp2", role).build();
        mockMvc.perform(get(APPLICATION_API_URL, application.getId()).with(authentication(token)))
               .andExpect(status().isForbidden());
        verify(getApplicationForUserQuery, never()).get(any());
    }

    @Test
    void getApplication_whenQueryThrowsApplicationNotFound_thenReturn404() throws Exception {
        final Application application = ApplicationGenerator.generate(b -> b.status(ApplicationStatus.SUBMITTED));
        final var token = authenticationWithEmployeeToken(RoleConstants.OPERATION_READ, RoleConstants.RESOURCE_MARK_LICENCE_APPLICATION);
        when(getApplicationForUserQuery.get(any())).thenThrow(ApplicationNotFoundException.class);
        mockMvc.perform(get(APPLICATION_API_URL, application.getId()).with(authentication(token)))
               .andExpect(status().isNotFound());
        verify(getApplicationForUserQuery).get(any());
    }

    @Test
    void getApplication_whenApplicationExists_thenResponseIsCorrect() throws Exception {
        final var applicationId = UUID.fromString("11111111-1111-1111-1111-111111111111");
        final var businessPartner = BusinessPartner.builder()
                                                   .id("BP-123456")
                                                   .name("Test Business Partner")
                                                   .addressStreet("Test Street")
                                                   .addressNumber("1A")
                                                   .addressZipCode("9999")
                                                   .addressCity("Test City")
                                                   .addressCountry("CH")
                                                   .phoneNumber("+41 44 123 45 67")
                                                   .email("bp@example.com")
                                                   .correspondenceLanguage("de")
                                                   .build();
        final var application = Application.builder()
                                           .status(ApplicationStatus.SUBMITTED)
                                           .applicationType(ApplicationType.NEW_REGISTRATION)
                                           .subjectRegistrationId(UUID.fromString("44444444-4444-4444-4444-444444444444"))
                                           .registrationDetailType(MarkType.RESPONSIBILITY_MARK)
                                           .createdAt(Instant.parse("2025-10-31T10:00:00Z"))
                                           .modifiedAt(Instant.parse("2025-10-31T12:00:00Z"))
                                           .businessPartner(businessPartner)
                                           .businessId("251031-PMAP-00-000123")
                                           .invoiceDocumentLink("my-link")
                                           .businessActivity("Grosshandel")
                                           .markImageSourceType(MarkImageSourceType.UPLOAD)
                                           .markImageSourceRegistration(RegistrationReference.builder().build())
                                           .applicationStatusHistory(List.of(ApplicationStatusHistoryGenerator.generate(
                        a -> a.changedAt(LocalDateTime.of(2025, Month.OCTOBER, 31, 0, 0, 0).atZone(ZoneId.of("Europe/Zurich")).toInstant()),
                        ApplicationStatus.SUBMITTED))).build();
        ReflectionTestUtils.setField(application, "id", applicationId);
        final var documentStatusTracker = DocumentStatusTracker.builder()
                                                               .id(UUID.fromString("22222222-2222-2222-2222-222222222222"))
                                                               .application(application)
                                                               .documentType(DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER)
                                                               .requiredVersion(2)
                                                               .uploadedVersion(2)
                                                               .lastUploadedAt(Instant.parse("2025-10-31T11:00:00Z"))
                                                               .lastUploadedFileId(UUID.fromString("33333333-3333-3333-3333-333333333333"))
                                                               .build();
        final List<DocumentStatusTracker> documentStatusTrackers = List.of(documentStatusTracker);
        mockApplicationForUserQuery(application, documentStatusTrackers);
        final var token = authenticationWithBpToken(RoleConstants.OPERATION_READ, application.getBusinessPartner().getId());
        mockMvc.perform(get(APPLICATION_API_URL, application.getId()).with(authentication(token)))
               .andExpect(status().isOk())
               .andExpect(content().contentType(MediaType.APPLICATION_JSON))
               .andExpect(content().json("""
                                                 {
                                                   "applicationType": "NEW_REGISTRATION",
                                                   "subjectRegistrationId": "44444444-4444-4444-4444-444444444444",
                                                   "status": "SUBMITTED",
                                                   "submittedAt": "2025-10-31",
                                                   "registrationDetailType": "RESPONSIBILITY_MARK",
                                                   "requiredDocuments": [
                                                     {
                                                       "id": "22222222-2222-2222-2222-222222222222",
                                                       "documentType": "EXTRACT_OF_COMMERCIAL_REGISTER",
                                                       "fulfilled": true,
                                                       "fileNames": []
                                                     }
                                                   ],
                                                   "businessPartner": {
                                                     "id": "BP-123456",
                                                     "name": "Test Business Partner",
                                                     "addressStreet": "Test Street",
                                                     "zipCode": "9999",
                                                     "city": "Test City",
                                                     "phoneNumber": "+41 44 123 45 67",
                                                     "email": "bp@example.com",
                                                      "addressCountry":"CH"
                                                    },
                                                    "businessId": "251031-PMAP-00-000123",
                                                    "invoiceDocumentLink": "my-link",
                                                    "businessActivity": "Grosshandel",
                                                    "businessActivityTypes": [],
                                                    "markImageSource": "UPLOAD",
                                                    "auditStatus": "NOT_NEEDED",
                                                    "markImageSourceRegistrationId": null
                                                 }
                                                 """, JsonCompareMode.STRICT));
        verifyGetApplicationForUserQueryCalledWith(application.getId(), ActorType.BUSINESS_PARTNER, application.getBusinessPartner().getId(), Collections.emptyList());
    }

    @Test
    void getApplication_whenPurchaseLicenceApplicationWithApplicationFormDocuments_thenResponseIsCorrect() throws Exception {
        final var applicationId = UUID.fromString("11111111-1111-1111-1111-111111111112");
        final var businessPartner = BusinessPartner.builder()
                                                   .id("BP-123456")
                                                   .name("Test Business Partner")
                                                   .addressStreet("Test Street")
                                                   .addressNumber("1A")
                                                   .addressZipCode("9999")
                                                   .addressCity("Test City")
                                                   .addressCountry("CH")
                                                   .phoneNumber("+41 44 123 45 67")
                                                   .email("bp@example.com")
                                                   .correspondenceLanguage("de")
                                                   .build();
        final var application = Application.builder()
                                           .status(ApplicationStatus.SUBMITTED)
                                           .applicationType(ApplicationType.NEW_REGISTRATION)
                                           .subjectRegistrationId(UUID.fromString("44444444-4444-4444-4444-444444444445"))
                                           .registrationDetailType(LicenceType.PURCHASE_LICENCE)
                                           .createdAt(Instant.parse("2025-10-31T10:00:00Z"))
                                           .modifiedAt(Instant.parse("2025-10-31T12:00:00Z"))
                                           .businessPartner(businessPartner)
                                           .businessId("251031-PMAP-00-000124")
                                           .invoiceDocumentLink("my-link")
                                           .businessActivity("Grosshandel")
                                           .markImageSourceType(MarkImageSourceType.UPLOAD)
                                           .markImageSourceRegistration(RegistrationReference.builder().build())
                                           .build();
        ReflectionTestUtils.setField(application, "id", applicationId);
        final var applicationFormTracker = DocumentStatusTracker.builder()
                                                                 .id(UUID.fromString("22222222-2222-2222-2222-222222222223"))
                                                                 .application(application)
                                                                 .documentType(DocumentType.APPLICATION_FORM)
                                                                 .requiredVersion(1)
                                                                 .uploadedVersion(1)
                                                                 .lastUploadedAt(Instant.parse("2025-10-31T11:00:00Z"))
                                                                 .lastUploadedFileId(UUID.fromString("33333333-3333-3333-3333-333333333334"))
                                                                 .build();
        final var proofsApplicationFormTracker = DocumentStatusTracker.builder()
                                                                       .id(UUID.fromString("22222222-2222-2222-2222-222222222224"))
                                                                       .application(application)
                                                                       .documentType(DocumentType.PROOFS_APPLICATION_FORM)
                                                                       .requiredVersion(1)
                                                                       .uploadedVersion(0)
                                                                       .build();
        final List<DocumentStatusTracker> documentStatusTrackers = List.of(applicationFormTracker, proofsApplicationFormTracker);
        mockApplicationForUserQuery(application, documentStatusTrackers);
        final var token = authenticationWithBpToken(RoleConstants.OPERATION_READ, application.getBusinessPartner().getId());
        mockMvc.perform(get(APPLICATION_API_URL, application.getId()).with(authentication(token)))
               .andExpect(status().isOk())
               .andExpect(content().contentType(MediaType.APPLICATION_JSON))
               .andExpect(content().json("""
                                                 {
                                                   "registrationDetailType": "PURCHASE_LICENCE",
                                                   "requiredDocuments": [
                                                     {
                                                       "id": "22222222-2222-2222-2222-222222222223",
                                                       "documentType": "APPLICATION_FORM",
                                                       "fulfilled": true
                                                     },
                                                     {
                                                       "id": "22222222-2222-2222-2222-222222222224",
                                                       "documentType": "PROOFS_APPLICATION_FORM",
                                                       "fulfilled": false
                                                     }
                                                   ]
                                                 }
                                                 """, JsonCompareMode.LENIENT));
        verifyGetApplicationForUserQueryCalledWith(application.getId(), ActorType.BUSINESS_PARTNER, application.getBusinessPartner().getId(), Collections.emptyList());
    }

    @Test
    void getApplication_givenBpRoleWithWrongResource_whenRequestingApplication_then403() throws Exception {
        final Application application = ApplicationGenerator.generate(b -> b.status(ApplicationStatus.SUBMITTED));
        final SemanticApplicationRole wrongResourceRole = SemanticApplicationRole.builder()
                                                                                 .system("prezius")
                                                                                 .resource("not-application")
                                                                                 .operation("read")
                                                                                 .build();
        final var token = JeapAuthenticationTestTokenBuilder.create()
                                                            .withBusinessPartnerRoles(application.getBusinessPartner().getId(), wrongResourceRole)
                                                            .build();
        mockMvc.perform(get(APPLICATION_API_URL, application.getId()).with(authentication(token)))
               .andExpect(status().isForbidden());
        verify(getApplicationForUserQuery, never()).get(any());
    }

    // Tests for getApplicationProgress

    private static final String PROGRESS_API_URL = "/ui-api/applications/{applicationId}/progress";

    private void mockDetermineProgress(final UUID applicationId, final DetermineProgressUseCase.Output output) {
        when(determineProgressUseCase.determineProgress(argThat(argument -> argument.applicationId().equals(applicationId)))).thenReturn(output);
    }

    private void verifyDetermineProgressCalledWith(final UUID appId, final ActorType actorType, final String bpId, final List<RegistrationType> allowedTypes) {
        final var expectedInput = new ApplicationAuthorizationServiceInput(appId, actorType, bpId, allowedTypes);
        final var inputCaptor = ArgumentCaptor.forClass(ApplicationAuthorizationServiceInput.class);
        verify(determineProgressUseCase).determineProgress(inputCaptor.capture());
        final var capturedInput = inputCaptor.getValue();

        assertThat(capturedInput.applicationId()).isEqualTo(expectedInput.applicationId());
        assertThat(capturedInput.authenticatedActorType()).isEqualTo(expectedInput.authenticatedActorType());
        assertThat(capturedInput.allowedBusinessPartnerId()).isEqualTo(expectedInput.allowedBusinessPartnerId());
        assertThat(capturedInput.allowedTypes()).containsExactlyInAnyOrderElementsOf(expectedInput.allowedTypes());
    }

    @Test
    void whenEmployeeWithMarkLicenceRole_thenProgressReturned() throws Exception {
        final UUID applicationId = UUID.randomUUID();
        final var token = authenticationWithEmployeeToken(RoleConstants.OPERATION_READ, RoleConstants.RESOURCE_MARK_LICENCE_APPLICATION);
        mockMvc.perform(get(PROGRESS_API_URL, applicationId).with(authentication(token)))
               .andExpect(status().isOk());
        verifyDetermineProgressCalledWith(applicationId, ActorType.EMPLOYEE_EMK, null, List.of(RegistrationType.MARK, RegistrationType.LICENCE));
    }

    @Test
    void whenEmployeeWithAgreementRole_thenProgressReturned() throws Exception {
        final UUID applicationId = UUID.randomUUID();
        final var token = authenticationWithEmployeeToken(RoleConstants.OPERATION_READ, "agreement-application");
        mockMvc.perform(get(PROGRESS_API_URL, applicationId).with(authentication(token)))
               .andExpect(status().isOk());
        verifyDetermineProgressCalledWith(applicationId, ActorType.EMPLOYEE_EMK, null, List.of(RegistrationType.AGREEMENT));
    }

    @Test
    void whenBpWithCorrectRole_thenProgressReturned() throws Exception {
        final UUID applicationId = UUID.randomUUID();
        final String businessPartnerId = "BP-123456";
        final var token = authenticationWithBpToken(RoleConstants.OPERATION_READ, businessPartnerId);
        mockMvc.perform(get(PROGRESS_API_URL, applicationId).with(authentication(token)))
               .andExpect(status().isOk());
        verifyDetermineProgressCalledWith(applicationId, ActorType.BUSINESS_PARTNER, businessPartnerId, Collections.emptyList());
    }

    @Test
    void whenUserBpRoleWrongOperation_then403ForProgress() throws Exception {
        final UUID applicationId = UUID.randomUUID();
        final var token = authenticationWithBpToken("notread", "BP-123456");
        mockMvc.perform(get(PROGRESS_API_URL, applicationId).with(authentication(token)))
               .andExpect(status().isForbidden());
        verify(determineProgressUseCase, never()).determineProgress(any());
    }

    @Test
    void whenUserEmployeeRoleWrongResource_then403ForProgress() throws Exception {
        final UUID applicationId = UUID.randomUUID();
        final var token = authenticationWithEmployeeToken(RoleConstants.OPERATION_READ, "some-other-resource");
        mockMvc.perform(get(PROGRESS_API_URL, applicationId).with(authentication(token)))
               .andExpect(status().isForbidden());
        verify(determineProgressUseCase, never()).determineProgress(any());
    }

    @Test
    void whenUserWithMultipleBpRoles_then403ForProgress() throws Exception {
        final UUID applicationId = UUID.randomUUID();
        final var role = SemanticApplicationRole.builder().system("prezius").resource(RoleConstants.RESOURCE_APPLICATION).operation(RoleConstants.OPERATION_READ).build();
        final var token = JeapAuthenticationTestTokenBuilder.create().withBusinessPartnerRoles("bp1", role).withBusinessPartnerRoles("bp2", role).build();
        mockMvc.perform(get(PROGRESS_API_URL, applicationId).with(authentication(token)))
               .andExpect(status().isForbidden());
        verify(determineProgressUseCase, never()).determineProgress(any());
    }

    @Test
    void whenProgressExists_thenFullJsonResponseIsCorrect() throws Exception {
        final UUID applicationId = UUID.fromString("44444444-4444-4444-4444-444444444444");
        final var banner = DetermineProgressUseCase.BannerOutput.builder()
                                                                .applicationStatus(ApplicationStatus.CUSTOMER_REVIEW_REQUESTED)
                                                                .bannerState(DetermineProgressUseCase.BannerState.REQUIREMENTS_NOT_MET)
                                                                .comment("Please upload the extract of commercial register")
                                                                .requirementsNotMetReason(TransitionGuard.ViolatedReasonType.MISSING_DOCUMENTS)
                                                                .missingDocuments(List.of(DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER, DocumentType.PHYSICAL_MARK_IMAGE))
                                                                .build();

        final var step1 = DetermineProgressUseCase.StepOutput.builder()
                                                             .stepState(DetermineProgressUseCase.StepState.COMPLETED)
                                                             .labelKey("step.submitted")
                                                             .changedAt(LocalDateTime.of(2025, 11, 1, 10, 0, 0))
                                                             .build();

        final var step2 = DetermineProgressUseCase.StepOutput.builder()
                                                             .stepState(DetermineProgressUseCase.StepState.ACTIVE)
                                                             .labelKey("step.inReview")
                                                             .changedAt(LocalDateTime.of(2025, 11, 15, 14, 30, 0))
                                                             .build();

        final var step3 = DetermineProgressUseCase.StepOutput.builder()
                                                             .stepState(DetermineProgressUseCase.StepState.UPCOMING)
                                                             .labelKey("step.decision")
                                                             .changedAt(LocalDateTime.of(2025, 11, 20, 9, 15, 0))
                                                             .build();

        final var output = DetermineProgressUseCase.Output.builder()
                                                          .banner(banner)
                                                          .steps(List.of(step1, step2, step3))
                                                          .applicationType(ApplicationType.NEW_REGISTRATION)
                                                          .build();

        mockDetermineProgress(applicationId, output);
        final var token = authenticationWithEmployeeToken(RoleConstants.OPERATION_READ, RoleConstants.RESOURCE_MARK_LICENCE_APPLICATION);
        mockMvc.perform(get(PROGRESS_API_URL, applicationId).with(authentication(token)))
               .andExpect(status().isOk())
               .andExpect(content().contentType(MediaType.APPLICATION_JSON))
               .andExpect(content().json("""
                                                 {
                                                   "banner": {
                                                     "applicationStatus": "CUSTOMER_REVIEW_REQUESTED",
                                                     "state": "PRECONDITIONS_NOT_MET",
                                                     "comment": "Please upload the extract of commercial register",
                                                     "requirementsNotMetReason": "DOCUMENTS_REQUIRED",
                                                     "missingDocuments": [
                                                       "EXTRACT_OF_COMMERCIAL_REGISTER",
                                                       "PHYSICAL_MARK_IMAGE"
                                                     ],
                                                     "expiresOn": null
                                                   },
                                                   "steps": [
                                                     {
                                                       "labelKey": "step.submitted",
                                                       "stepState": "completed",
                                                       "changedAt": "2025-11-01T10:00:00"
                                                     },
                                                     {
                                                       "labelKey": "step.inReview",
                                                       "stepState": "active",
                                                       "changedAt": "2025-11-15T14:30:00"
                                                     },
                                                     {
                                                       "labelKey": "step.decision",
                                                       "stepState": "upcoming",
                                                       "changedAt": "2025-11-20T09:15:00"
                                                     }
                                                   ],
                                                   "applicationType": "NEW_REGISTRATION"
                                                 }
                                                 """, JsonCompareMode.STRICT));
        verifyDetermineProgressCalledWith(applicationId, ActorType.EMPLOYEE_EMK, null, List.of(RegistrationType.MARK, RegistrationType.LICENCE));
    }

    @Test
    void getApplicationActions_whenEmployeeWithMarkLicenceRole_thenActionsReturned() throws Exception {
        final UUID applicationId = UUID.randomUUID();
        mockDetermineAvailableActionsUseCase(applicationId);
        final var token = authenticationWithEmployeeToken(RoleConstants.OPERATION_READ, RoleConstants.RESOURCE_MARK_LICENCE_APPLICATION);
        mockMvc.perform(get(ACTION_API_URL, applicationId).with(authentication(token)))
               .andExpect(status().isOk());
        verifyDetermineAvailableActionsUseCaseCalledWith(applicationId, ActorType.EMPLOYEE_EMK, null, List.of(RegistrationType.MARK, RegistrationType.LICENCE));
    }

    @Test
    void getApplicationActions_whenEmployeeWithAgreementRole_thenActionsReturned() throws Exception {
        final UUID applicationId = UUID.randomUUID();
        mockDetermineAvailableActionsUseCase(applicationId);
        final var token = authenticationWithEmployeeToken(RoleConstants.OPERATION_READ, "agreement-application");
        mockMvc.perform(get(ACTION_API_URL, applicationId).with(authentication(token)))
               .andExpect(status().isOk());
        verifyDetermineAvailableActionsUseCaseCalledWith(applicationId, ActorType.EMPLOYEE_EMK, null, List.of(RegistrationType.AGREEMENT));
    }

    @Test
    void getApplicationActions_whenEmployeeWithAgreementAndMarkLicenceRole_thenActionsReturned() throws Exception {
        final UUID applicationId = UUID.randomUUID();
        mockDetermineAvailableActionsUseCase(applicationId);
        final var token = authenticationWithEmployeeToken(RoleConstants.OPERATION_READ, RoleConstants.RESOURCE_AGREEMENT_APPLICATION,
                                                          RoleConstants.RESOURCE_MARK_LICENCE_APPLICATION);
        mockMvc.perform(get(ACTION_API_URL, applicationId).with(authentication(token)))
               .andExpect(status().isOk());
        verifyDetermineAvailableActionsUseCaseCalledWith(applicationId, ActorType.EMPLOYEE_EMK, null,
                                                         List.of(RegistrationType.AGREEMENT, RegistrationType.MARK, RegistrationType.LICENCE));
    }

    @Test
    void getApplicationActions_whenBpWithCorrectRole_thenActionsReturned() throws Exception {
        final UUID applicationId = UUID.randomUUID();
        mockDetermineAvailableActionsUseCase(applicationId);
        final var businessPartner = BusinessPartnerGenerator.generate();
        final var token = authenticationWithBpToken(RoleConstants.OPERATION_READ, businessPartner.getId());
        mockMvc.perform(get(ACTION_API_URL, applicationId).with(authentication(token)))
               .andExpect(status().isOk());
        verifyDetermineAvailableActionsUseCaseCalledWith(applicationId, ActorType.BUSINESS_PARTNER, businessPartner.getId(), Collections.emptyList());
    }

    @Test
    void getApplicationActions_givenBpRoleWithWrongResource_then403() throws Exception {
        final UUID applicationId = UUID.randomUUID();
        mockDetermineAvailableActionsUseCase(applicationId);
        final var businessPartner = BusinessPartnerGenerator.generate();
        final SemanticApplicationRole wrongResourceRole = SemanticApplicationRole.builder()
                                                                                 .system("prezius")
                                                                                 .resource("not-application")
                                                                                 .operation("read")
                                                                                 .build();
        final var token = JeapAuthenticationTestTokenBuilder.create()
                                                            .withBusinessPartnerRoles(businessPartner.getId(), wrongResourceRole)
                                                            .build();
        mockMvc.perform(get(ACTION_API_URL, applicationId).with(authentication(token)))
               .andExpect(status().isForbidden());
        verify(determineAvailableActionsUseCase, never()).process(any());
    }

    @Test
    void getApplicationActions_whenUserBpRoleWrongOperation_then403() throws Exception {
        final UUID applicationId = UUID.randomUUID();
        mockDetermineAvailableActionsUseCase(applicationId);
        final var businessPartner = BusinessPartnerGenerator.generate();
        final var token = authenticationWithBpToken("notread", businessPartner.getId());
        mockMvc.perform(get(ACTION_API_URL, applicationId).with(authentication(token)))
               .andExpect(status().isForbidden());
        verify(determineAvailableActionsUseCase, never()).process(any());
    }

    @Test
    void getApplicationActions_whenUserEmployeeRoleWrongResource_then403() throws Exception {
        final UUID applicationId = UUID.randomUUID();
        mockDetermineAvailableActionsUseCase(applicationId);
        final var token = authenticationWithEmployeeToken(RoleConstants.OPERATION_READ, "some-other-resource");
        mockMvc.perform(get(ACTION_API_URL, applicationId).with(authentication(token)))
               .andExpect(status().isForbidden());
        verify(determineAvailableActionsUseCase, never()).process(any());
    }

    @Test
    void getApplicationActions_whenUserEmployeeRoleWrongOperation_then403() throws Exception {
        final UUID applicationId = UUID.randomUUID();
        mockDetermineAvailableActionsUseCase(applicationId);
        final var token = authenticationWithEmployeeToken("some-made-up-operation", RoleConstants.RESOURCE_MARK_LICENCE_APPLICATION);
        mockMvc.perform(get(ACTION_API_URL, applicationId).with(authentication(token)))
               .andExpect(status().isForbidden());
        verify(determineAvailableActionsUseCase, never()).process(any());
    }

    @Test
    void getApplicationActions_whenUserWithMultipleBpRoles_then403() throws Exception {
        final UUID applicationId = UUID.randomUUID();
        mockDetermineAvailableActionsUseCase(applicationId);
        final var role = SemanticApplicationRole.builder().system("prezius").resource(RoleConstants.RESOURCE_APPLICATION).operation(RoleConstants.OPERATION_READ).build();
        final var token = JeapAuthenticationTestTokenBuilder.create().withBusinessPartnerRoles("bp1", role).withBusinessPartnerRoles("bp2", role).build();
        mockMvc.perform(get(ACTION_API_URL, applicationId).with(authentication(token)))
               .andExpect(status().isForbidden());
        verify(determineAvailableActionsUseCase, never()).process(any());
    }

    @Test
    void getApplicationActions_whenQueryThrowsApplicationNotFound_thenReturn404() throws Exception {
        final UUID applicationId = UUID.randomUUID();
        final var token = authenticationWithEmployeeToken(RoleConstants.OPERATION_READ, RoleConstants.RESOURCE_MARK_LICENCE_APPLICATION);
        when(determineAvailableActionsUseCase.process(any())).thenThrow(ApplicationNotFoundException.class);
        mockMvc.perform(get(ACTION_API_URL, applicationId).with(authentication(token)))
               .andExpect(status().isNotFound());
        verify(determineAvailableActionsUseCase).process(any());
    }
}
