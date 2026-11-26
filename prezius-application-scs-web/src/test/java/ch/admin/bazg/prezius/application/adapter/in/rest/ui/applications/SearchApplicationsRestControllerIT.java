package ch.admin.bazg.prezius.application.adapter.in.rest.ui.applications;

import ch.admin.bazg.prezius.application.adapter.in.rest.ui.RoleConstants;
import ch.admin.bazg.prezius.application.application.ports.in.usecase.SearchApplicationsUseCase;
import ch.admin.bazg.prezius.application.common.ITBase;
import ch.admin.bazg.prezius.application.domain.persisted.Application;
import ch.admin.bazg.prezius.application.domain.persisted.BusinessPartner;
import ch.admin.bazg.prezius.application.domain.valueobject.ActorType;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStatus;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationType;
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
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.result.MockMvcResultMatchers;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
class SearchApplicationsRestControllerIT extends ITBase {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SearchApplicationsUseCase searchApplicationsUseCase;

    private static final String API_URL = "/ui-api/applications";

    // Helper to create employee authentication token
    private static JeapAuthenticationToken authenticationWithEmployeeToken(final String operation, final String... resources) {
        final List<SemanticApplicationRole> roles = Arrays.stream(resources)
                                                          .map(resource -> SemanticApplicationRole.builder()
                                                                                                  .system("prezius")
                                                                                                  .resource(resource)
                                                                                                  .operation(operation)
                                                                                                  .build())
                                                          .toList();
        return JeapAuthenticationTestTokenBuilder.create().withUserRoles(roles).build();
    }

    // Helper to create BP authentication token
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
    void whenBpWithCorrectRole_thenUseCaseCalled() throws Exception {
        final String bpId = "bp-123";
        final var token = authenticationWithBpToken(RoleConstants.OPERATION_READ, bpId);

        mockMvc.perform(get(API_URL).with(authentication(token)))
               .andExpect(status().isOk());

        final ArgumentCaptor<SearchApplicationsUseCase.Input> captor = ArgumentCaptor.forClass(SearchApplicationsUseCase.Input.class);
        verify(searchApplicationsUseCase).search(captor.capture());
        final SearchApplicationsUseCase.Input input = captor.getValue();
        assertThat(input.authenticatedActorType()).isEqualTo(ActorType.BUSINESS_PARTNER);
        assertThat(input.allowedBusinessPartnerId()).isEqualTo(bpId);
        assertThat(input.pageIndex()).isZero();
        assertThat(input.pageSize()).isEqualTo(10);
    }


    @Test
    void whenEmployeeWithMarkLicenceRole_thenUseCaseCalled() throws Exception {
        final var token = authenticationWithEmployeeToken(RoleConstants.OPERATION_READ, RoleConstants.RESOURCE_MARK_LICENCE_APPLICATION);

        mockMvc.perform(get(API_URL).with(authentication(token)))
               .andExpect(status().isOk());

        final ArgumentCaptor<SearchApplicationsUseCase.Input> captor = ArgumentCaptor.forClass(SearchApplicationsUseCase.Input.class);
        verify(searchApplicationsUseCase).search(captor.capture());
        final SearchApplicationsUseCase.Input input = captor.getValue();
        assertThat(input.authenticatedActorType()).isEqualTo(ActorType.EMPLOYEE_EMK);
        assertThat(input.allowedTypes()).containsExactlyInAnyOrder(RegistrationType.LICENCE, RegistrationType.MARK);
    }

    @Test
    void whenNoBpOrEmployeeRoles_then403() throws Exception {
        final var token = JeapAuthenticationTestTokenBuilder.create().build();
        mockMvc.perform(get(API_URL).with(authentication(token)))
               .andExpect(status().isForbidden());
        verify(searchApplicationsUseCase, never()).search(any());
    }

    @Test
    void whenAllFiltersPassed_thenUseCaseReceivesCorrectFilters() throws Exception {
        final var token = authenticationWithEmployeeToken(RoleConstants.OPERATION_READ, RoleConstants.RESOURCE_MARK_LICENCE_APPLICATION);
        final String filterJson = """
                {
                    "categories": [
                      {"category":"registrationDetailType","items":["MELTERS_MARK"]},
                      {"category":"businessPartnerId","items":["bp-xyz"]},
                      {"category":"createdAt","items":["2025-01-01T00:00:00Z","2025-12-31T23:59:59Z"]},
                      {"category":"businessId","items":["260123-PMAP-00-123456"]},
                      {"category":"status","items":["SUBMITTED"]}
                    ]
                }
                """;
        final String sort = "sort=businessPartner.name,desc";
        final int pageIndex = 2;
        final int pageSize = 5;

        mockMvc.perform(get(API_URL)
                                .param("filter", filterJson)
                                .param("sort", sort)
                                .param("pageIndex", String.valueOf(pageIndex))
                                .param("pageSize", String.valueOf(pageSize))
                                .with(authentication(token)))
               .andExpect(status().isOk());

        final ArgumentCaptor<SearchApplicationsUseCase.Input> captor = ArgumentCaptor.forClass(SearchApplicationsUseCase.Input.class);
        verify(searchApplicationsUseCase).search(captor.capture());
        final SearchApplicationsUseCase.Input input = captor.getValue();
        final var parsed = input.filter();
        assertThat(parsed.registrationDetailType()).isEqualTo(MarkType.MELTERS_MARK);
        assertThat(parsed.businessPartnerId()).isEqualTo("bp-xyz");
        assertThat(parsed.submittedAfter()).hasToString("2025-01-01T00:00:00Z");
        assertThat(parsed.submittedBefore()).hasToString("2025-12-31T23:59:59Z");
        assertThat(parsed.businessId()).isEqualTo("260123-PMAP-00-123456");
        assertThat(parsed.applicationStatuses()).containsExactly(ApplicationStatus.SUBMITTED);
        assertThat(parsed.sortColumn()).isEqualTo("businessPartner.name");
        assertThat(parsed.sortAsc()).isFalse();
        assertThat(input.pageIndex()).isEqualTo(pageIndex);
        assertThat(input.pageSize()).isEqualTo(pageSize);
    }

    @Test
    void whenEmployeeWithWrongResource_then403() throws Exception {
        final var token = authenticationWithEmployeeToken(RoleConstants.OPERATION_READ, "wrong-resource");
        mockMvc.perform(get(API_URL).with(authentication(token)))
               .andExpect(status().isForbidden());
        verify(searchApplicationsUseCase, never()).search(any());
    }

    @Test
    void whenEmployeeWithWrongOperation_then403() throws Exception {
        final var token = authenticationWithEmployeeToken("notread", RoleConstants.RESOURCE_MARK_LICENCE_APPLICATION);
        mockMvc.perform(get(API_URL).with(authentication(token)))
               .andExpect(status().isForbidden());
        verify(searchApplicationsUseCase, never()).search(any());
    }

    @Test
    void whenBpWithMultipleBpRoles_thenNoBpAccess() throws Exception {
        final String bpId1 = "bp-1";
        final String bpId2 = "bp-2";
        final SemanticApplicationRole role1 = SemanticApplicationRole.builder()
                                                                     .system("prezius")
                                                                     .resource(RoleConstants.RESOURCE_APPLICATION)
                                                                     .operation(RoleConstants.OPERATION_READ)
                                                                     .build();
        final SemanticApplicationRole role2 = SemanticApplicationRole.builder()
                                                                     .system("prezius")
                                                                     .resource(RoleConstants.RESOURCE_APPLICATION)
                                                                     .operation(RoleConstants.OPERATION_READ)
                                                                     .build();
        final var token = JeapAuthenticationTestTokenBuilder.create()
                                                            .withBusinessPartnerRoles(bpId1, role1)
                                                            .withBusinessPartnerRoles(bpId2, role2)
                                                            .build();
        mockMvc.perform(get(API_URL).with(authentication(token)))
               .andExpect(status().isForbidden());
        verify(searchApplicationsUseCase, never()).search(any());
    }

    @Test
    void whenFullResponse_thenJsonIsCorrect() throws Exception {
        final var token = authenticationWithEmployeeToken(RoleConstants.OPERATION_READ, RoleConstants.RESOURCE_MARK_LICENCE_APPLICATION);
        // Prepare two Application domain objects
        final var bp1 = BusinessPartner.builder()
                                       .id("bp-foo")
                                       .name("BP Foo")
                                       .build();
        final var bp2 = BusinessPartner.builder()
                                       .id("bp-bar")
                                       .name("BP Bar")
                                       .build();
        final var app1 = Application.builder()
                                    .createdAt(Instant.parse("2025-11-01T10:00:00Z"))
                                    .status(ApplicationStatus.SUBMITTED)
                                    .applicationType(ApplicationType.NEW_REGISTRATION)
                                    .businessPartner(bp1)
                                    .registrationDetailType(MarkType.RESPONSIBILITY_MARK)
                                    .businessId("251101-PMAP-00-000001")
                                    .build();
        final var app2 = Application.builder()
                                    .createdAt(Instant.parse("2025-11-02T11:00:00Z"))
                                    .status(ApplicationStatus.APPROVED)
                                    .applicationType(ApplicationType.RENEWAL)
                                    .subjectRegistrationId(UUID.fromString("aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee"))
                                    .registrationDetailType(LicenceType.ASSAYER_LICENCE)
                                    .businessPartner(bp2)
                                    .businessId("251102-PMAP-00-000002")
                                    .build();
        final var page = new PageImpl<>(
                List.of(app1, app2),
                PageRequest.of(1, 2),
                5
        );
        when(searchApplicationsUseCase.search(any())).thenReturn(page);

        final String expectedJson = """
                {
                  "content": [
                    {
                      "id": "%s",
                      "applicationType": "NEW_REGISTRATION",
                      "registrationDetailType": "RESPONSIBILITY_MARK",
                      "businessId": "251101-PMAP-00-000001",
                      "submittedAt": "2025-11-01",
                      "status": "SUBMITTED",
                      "businessPartnerId": "bp-foo",
                      "businessPartnerName": "BP Foo",
                      "subjectRegistrationId": null
                    },
                    {
                      "id": "%s",
                      "applicationType": "RENEWAL",
                      "registrationDetailType": "ASSAYER_LICENCE",
                      "businessId": "251102-PMAP-00-000002",
                      "submittedAt": "2025-11-02",
                      "status": "APPROVED",
                      "businessPartnerId": "bp-bar",
                      "businessPartnerName": "BP Bar",
                      "subjectRegistrationId": "aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee"
                    }
                  ],
                  "pageNumber": 1,
                  "pageSize": 2,
                  "totalElements": 5,
                  "totalPages": 3
                }
                """.formatted(app1.getId(), app2.getId());
        mockMvc.perform(get(API_URL).with(authentication(token)))
               .andExpect(status().isOk())
               .andExpect(MockMvcResultMatchers.content().json(expectedJson, JsonCompareMode.STRICT));
    }

    @Test
    void whenBpRoleWithWrongResource_then403() throws Exception {
        // BP role with wrong resource
        final String bpId = "bp-123";
        final var role = SemanticApplicationRole.builder()
                                                .system("prezius")
                                                .resource("wrong-resource")
                                                .operation(RoleConstants.OPERATION_READ)
                                                .build();
        final var token = JeapAuthenticationTestTokenBuilder.create()
                                                            .withBusinessPartnerRoles(bpId, role)
                                                            .build();
        mockMvc.perform(get(API_URL).with(authentication(token)))
               .andExpect(status().isForbidden());
        verify(searchApplicationsUseCase, never()).search(any());
    }

    @Test
    void whenBpRoleWithWrongOperation_then403() throws Exception {
        // BP role with wrong operation
        final String bpId = "bp-123";
        final var token = authenticationWithBpToken("notread", bpId);
        mockMvc.perform(get(API_URL).with(authentication(token)))
               .andExpect(status().isForbidden());
        verify(searchApplicationsUseCase, never()).search(any());
    }

    @Test
    void whenMultipleStatusesInFilter_thenUseCaseReceivesAllStatuses() throws Exception {
        final var token = authenticationWithEmployeeToken(RoleConstants.OPERATION_READ, RoleConstants.RESOURCE_MARK_LICENCE_APPLICATION);
        final String filterJson = """
                {
                    "categories": [
                      {"category":"status","items":["CUSTOMER_REVIEW_REQUESTED","AWAITING_CUSTOMER_ACTION","FINAL_REWORK_REQUESTED","AWAITING_PAYMENT"]}
                    ]
                }
                """;

        mockMvc.perform(get(API_URL)
                                .param("filter", filterJson)
                                .with(authentication(token)))
               .andExpect(status().isOk());

        final ArgumentCaptor<SearchApplicationsUseCase.Input> captor = ArgumentCaptor.forClass(SearchApplicationsUseCase.Input.class);
        verify(searchApplicationsUseCase).search(captor.capture());
        final SearchApplicationsUseCase.Input input = captor.getValue();
        final var parsed = input.filter();
        assertThat(parsed.applicationStatuses()).containsExactlyInAnyOrder(
                ApplicationStatus.CUSTOMER_REVIEW_REQUESTED,
                ApplicationStatus.AWAITING_CUSTOMER_ACTION,
                ApplicationStatus.FINAL_REWORK_REQUESTED,
                ApplicationStatus.AWAITING_PAYMENT
        );
    }

    @Test
    void whenApplicationTypeFilterPassed_thenUseCaseReceivesApplicationTypes() throws Exception {
        final var token = authenticationWithEmployeeToken(RoleConstants.OPERATION_READ, RoleConstants.RESOURCE_MARK_LICENCE_APPLICATION);
        final String filterJson = """
                {
                    "categories": [
                      {"category":"applicationType","items":["RENEWAL","DELETION"]}
                    ]
                }
                """;

        mockMvc.perform(get(API_URL)
                                .param("filter", filterJson)
                                .with(authentication(token)))
               .andExpect(status().isOk());

        final ArgumentCaptor<SearchApplicationsUseCase.Input> captor = ArgumentCaptor.forClass(SearchApplicationsUseCase.Input.class);
        verify(searchApplicationsUseCase).search(captor.capture());
        final SearchApplicationsUseCase.Input input = captor.getValue();
        final var parsed = input.filter();
        assertThat(parsed.applicationTypes()).containsExactlyInAnyOrder(
                ApplicationType.RENEWAL,
                ApplicationType.DELETION
        );
    }
}
