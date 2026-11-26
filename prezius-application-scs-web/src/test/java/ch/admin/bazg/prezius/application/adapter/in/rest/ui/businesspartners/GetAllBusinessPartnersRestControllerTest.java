package ch.admin.bazg.prezius.application.adapter.in.rest.ui.businesspartners;

import ch.admin.bazg.prezius.application.adapter.in.rest.ui.RoleConstants;
import ch.admin.bazg.prezius.application.application.ports.in.query.GetAllBusinessPartnersQuery;
import ch.admin.bazg.prezius.application.common.ITBase;
import ch.admin.bazg.prezius.application.domain.persisted.BusinessPartner;
import ch.admin.bit.jeap.security.resource.semanticAuthentication.SemanticApplicationRole;
import ch.admin.bit.jeap.security.resource.token.JeapAuthenticationToken;
import ch.admin.bit.jeap.security.test.resource.JeapAuthenticationTestTokenBuilder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Arrays;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
class GetAllBusinessPartnersRestControllerTest extends ITBase {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GetAllBusinessPartnersQuery getAllBusinessPartnersQuery;

    @ParameterizedTest
    @ValueSource(strings = {RoleConstants.RESOURCE_MARK_LICENCE_APPLICATION, RoleConstants.RESOURCE_AGREEMENT_APPLICATION})
    void getAllBusinessPartners_whenAllowedUser_thenReturnsListOfDtos(final String resource) throws Exception {
        final var token = authenticationWithEmployeeToken(RoleConstants.OPERATION_READ, resource);
        final BusinessPartner bp = BusinessPartner.createNew(
                "id1", "Name1", "Street1", "1A", "12345", "City1", "Country1", "0123456789", "email1@example.com", "de"
                                                      );
        final List<BusinessPartner> entities = List.of(bp);
        when(getAllBusinessPartnersQuery.getAll()).thenReturn(entities);

        mockMvc.perform(get("/ui-api/businesspartners")
                                .with(authentication(token))
                                .accept(MediaType.APPLICATION_JSON))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$[0].id").value(bp.getId()))
               .andExpect(jsonPath("$[0].name").value(bp.getName()))
               .andExpect(jsonPath("$[0].addressStreet").value(bp.getAddressStreet()))
               .andExpect(jsonPath("$[0].zipCode").value(bp.getAddressZipCode()))
               .andExpect(jsonPath("$[0].city").value(bp.getAddressCity()))
               .andExpect(jsonPath("$[0].phoneNumber").value(bp.getPhoneNumber()))
               .andExpect(jsonPath("$[0].email").value(bp.getEmail()));
    }

    @Test
    void getAllBusinessPartners_whenApplicationResourceNotAllowed_thenReturn403() throws Exception {
        final var token = authenticationWithEmployeeToken(RoleConstants.OPERATION_READ, RoleConstants.RESOURCE_APPLICATION);

        mockMvc.perform(get("/ui-api/businesspartners")
                                .with(authentication(token))
                                .accept(MediaType.APPLICATION_JSON))
               .andExpect(status().isForbidden());
    }

    @Test
    void getAllBusinessPartners_whenResourceNotAllowed_thenReturn403() throws Exception {
        final var token = authenticationWithEmployeeToken(RoleConstants.OPERATION_READ, "unknown-resource");

        mockMvc.perform(get("/ui-api/businesspartners")
                                .with(authentication(token))
                                .accept(MediaType.APPLICATION_JSON))
               .andExpect(status().isForbidden());
    }

    @Test
    void getAllBusinessPartners_whenOperationNotAllowed_thenReturn403() throws Exception {
        final var token = authenticationWithEmployeeToken(RoleConstants.OPERATION_DELETE, RoleConstants.RESOURCE_MARK_LICENCE_APPLICATION);

        mockMvc.perform(get("/ui-api/businesspartners")
                                .with(authentication(token))
                                .accept(MediaType.APPLICATION_JSON))
               .andExpect(status().isForbidden());
    }

    private static JeapAuthenticationToken authenticationWithEmployeeToken(final String operation, final String... resources) {
        final var roles = Arrays.stream(resources).map(resource -> SemanticApplicationRole.builder()
                                                                                          .system("prezius")
                                                                                          .resource(resource)
                                                                                          .operation(operation)
                                                                                          .build())
                                .toList();
        return JeapAuthenticationTestTokenBuilder.create().withUserRoles(roles).build();
    }
}

