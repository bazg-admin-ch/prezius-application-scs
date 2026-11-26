package ch.admin.bazg.prezius.application.adapter.in.rest.ui.markattributes;

import ch.admin.bazg.prezius.application.application.ports.in.query.GetMarkAttributesQuery;
import ch.admin.bazg.prezius.application.common.ITBase;
import ch.admin.bazg.prezius.application.domain.valueobject.TranslatedMarkAttribute;
import ch.admin.bit.jeap.security.resource.semanticAuthentication.SemanticApplicationRole;
import ch.admin.bit.jeap.security.resource.token.JeapAuthenticationToken;
import ch.admin.bit.jeap.security.test.resource.JeapAuthenticationTestTokenBuilder;
import ch.admin.bit.jeap.security.test.resource.configuration.JeapOAuth2IntegrationTestResourceConfiguration;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.client.ResourceAccessException;

import java.util.List;
import java.util.UUID;

import static ch.admin.bazg.prezius.application.adapter.in.rest.ui.RoleConstants.RESOURCE_MARK_LICENCE_APPLICATION;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
@Import(JeapOAuth2IntegrationTestResourceConfiguration.class)
@ExtendWith(OutputCaptureExtension.class)
class MarkAttributesRestControllerIT extends ITBase {

    private static final String EXPECTED_JSON = """
            [
              {"id":"00000000-0000-0000-0000-000000000002","de":"Baum","en":"tree","fr":"arbre","it":"albero"},
              {"id":"00000000-0000-0000-0000-000000000001","de":"rund","en":"round","fr":"rond","it":"rotondo"}
            ]
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GetMarkAttributesQuery query;

    @ParameterizedTest
    @ValueSource(strings = {"mark-frames", "mark-descriptors"})
    void givenUpdateRole_whenGettingAttributes_thenReturnsCompleteList(final String endpoint) throws Exception {
        final var attributes = List.of(
                new TranslatedMarkAttribute(UUID.fromString("00000000-0000-0000-0000-000000000002"), "Baum", "tree", "arbre", "albero"),
                new TranslatedMarkAttribute(UUID.fromString("00000000-0000-0000-0000-000000000001"), "rund", "round", "rond", "rotondo"));
        when(attributesFor(endpoint)).thenReturn(attributes);

        mockMvc.perform(get("/ui-api/" + endpoint).with(authentication(employeeToken("update"))))
               .andExpect(status().isOk())
               .andExpect(content().json(EXPECTED_JSON, JsonCompareMode.STRICT));
    }

    @ParameterizedTest
    @ValueSource(strings = {"mark-frames", "mark-descriptors"})
    void givenEmptyList_whenGettingAttributes_thenReturnsEmptyArray(final String endpoint) throws Exception {
        when(attributesFor(endpoint)).thenReturn(List.of());

        mockMvc.perform(get("/ui-api/" + endpoint).with(authentication(employeeToken("update"))))
               .andExpect(status().isOk())
               .andExpect(content().json("[]", JsonCompareMode.STRICT));
    }

    @ParameterizedTest
    @ValueSource(strings = {"mark-frames", "mark-descriptors"})
    void givenReadRole_whenGettingAttributes_thenReturnsForbidden(final String endpoint) throws Exception {
        mockMvc.perform(get("/ui-api/" + endpoint).with(authentication(employeeToken("read"))))
               .andExpect(status().isForbidden());
        verifyNoInteractions(query);
    }

    @ParameterizedTest
    @ValueSource(strings = {"mark-frames", "mark-descriptors"})
    void givenBusinessPartnerUpdateRole_whenGettingAttributes_thenReturnsForbidden(final String endpoint) throws Exception {
        final var token = JeapAuthenticationTestTokenBuilder.create()
                .withBusinessPartnerRoles("1000131417", role("update")).build();

        mockMvc.perform(get("/ui-api/" + endpoint).with(authentication(token)))
               .andExpect(status().isForbidden());
        verifyNoInteractions(query);
    }

    @ParameterizedTest
    @ValueSource(strings = {"mark-frames", "mark-descriptors"})
    void givenNoToken_whenGettingAttributes_thenReturnsUnauthorized(final String endpoint) throws Exception {
        mockMvc.perform(get("/ui-api/" + endpoint)).andExpect(status().isUnauthorized());
        verifyNoInteractions(query);
    }

    @ParameterizedTest
    @ValueSource(strings = {"mark-frames", "mark-descriptors"})
    void givenRegisterUnavailable_whenGettingAttributes_thenReturnsSanitizedErrorAndLogsFailure(
            final String endpoint, final CapturedOutput output) throws Exception {
        when(attributesFor(endpoint)).thenThrow(new ResourceAccessException("Connection refused: http://internal-register:8690"));

        mockMvc.perform(get("/ui-api/" + endpoint).with(authentication(employeeToken("update"))))
               .andExpect(status().isInternalServerError())
               .andExpect(content().string(""));
        assertThat(output.getAll()).contains("Cannot retrieve mark attributes from register");
    }

    private List<TranslatedMarkAttribute> attributesFor(final String endpoint) {
        return "mark-frames".equals(endpoint) ? query.getMarkFrames() : query.getMarkDescriptors();
    }

    private static JeapAuthenticationToken employeeToken(final String operation) {
        return JeapAuthenticationTestTokenBuilder.create().withUserRoles(role(operation)).build();
    }

    private static SemanticApplicationRole role(final String operation) {
        return SemanticApplicationRole.builder().system("prezius")
                .resource(RESOURCE_MARK_LICENCE_APPLICATION).operation(operation).build();
    }
}
