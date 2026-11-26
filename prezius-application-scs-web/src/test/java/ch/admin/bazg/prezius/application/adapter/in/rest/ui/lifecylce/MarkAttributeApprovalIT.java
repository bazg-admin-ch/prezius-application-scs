package ch.admin.bazg.prezius.application.adapter.in.rest.ui.lifecylce;

import ch.admin.bazg.prezius.application.application.ports.out.message.PublishTransactionalEventsPort;
import ch.admin.bazg.prezius.application.common.ITBase;
import ch.admin.bazg.prezius.application.domain.persisted.Application;
import ch.admin.bazg.prezius.application.domain.persisted.ApplicationGenerator;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStatus;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationType;
import ch.admin.bazg.prezius.application.domain.valueobject.AuditStatus;
import ch.admin.bazg.prezius.common.domain.register.MarkType;
import ch.admin.bit.jeap.security.resource.semanticAuthentication.SemanticApplicationRole;
import ch.admin.bit.jeap.security.resource.token.JeapAuthenticationToken;
import ch.admin.bit.jeap.security.test.resource.JeapAuthenticationTestTokenBuilder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
class MarkAttributeApprovalIT extends ITBase {

    private static final UUID FRAME = UUID.fromString("6f1c2a54-3b7e-4d0a-9c1e-5a8d2b7e4f10");
    private static final UUID DESCRIPTOR = UUID.fromString("1d469f8f-8063-4603-b46d-7a90dc5f673c");
    private static final String ATTRIBUTES = """
            {"charactersCombination":"AB", "numbersCombination":"0012",
             "markFrameIds":["%s"], "markDescriptorIds":["%s"]}
            """.formatted(FRAME, DESCRIPTOR);

    @Autowired private MockMvc mvc;
    @Autowired private JdbcTemplate jdbc;
    @MockitoBean private PublishTransactionalEventsPort events;

    @Test
    void givenAttributes_whenApproving_thenPersistsAndExposesThemThroughPublicApi() throws Exception {
        final var application = application(ApplicationStatus.READY_FOR_APPROVAL);
        approve(application.getId(), ATTRIBUTES, 204);

        assertThat(applicationRepository.findById(application.getId()).orElseThrow().getStatus()).isEqualTo(ApplicationStatus.APPROVED);
        final var columns = jdbc.queryForMap("select characters_combination, numbers_combination, mark_frame_ids, mark_descriptor_ids from application where id = ?", application.getId());
        assertThat(columns).containsEntry("characters_combination", "AB").containsEntry("numbers_combination", "0012")
                .containsEntry("mark_frame_ids", FRAME.toString()).containsEntry("mark_descriptor_ids", DESCRIPTOR.toString());
        mvc.perform(get("/public-api/applications/" + application.getId()).with(authentication(token("application", "read"))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.charactersCombination").value("AB"))
                .andExpect(jsonPath("$.numbersCombination").value("0012"))
                .andExpect(jsonPath("$.markFrameIds[0]").value(FRAME.toString()))
                .andExpect(jsonPath("$.markDescriptorIds[0]").value(DESCRIPTOR.toString()));
        verify(events).publishApplicationApprovedEvent(any(Application.class));
    }

    @Test
    void givenOnlyLetters_whenApproving_thenPersistsPartialAttributes() throws Exception {
        final var application = application(ApplicationStatus.READY_FOR_APPROVAL);
        approve(application.getId(), "{\"charactersCombination\":\"AB\"}", 204);
        mvc.perform(get("/public-api/applications/" + application.getId()).with(authentication(token("application", "read"))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.charactersCombination").value("AB"))
                .andExpect(jsonPath("$.numbersCombination").value(nullValue()))
                .andExpect(jsonPath("$.markFrameIds").isArray()).andExpect(jsonPath("$.markFrameIds").isEmpty())
                .andExpect(jsonPath("$.markDescriptorIds").isArray()).andExpect(jsonPath("$.markDescriptorIds").isEmpty());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"{}", "{\"charactersCombination\":\"  \",\"numbersCombination\":\"\",\"markFrameIds\":[],\"markDescriptorIds\":[]}"})
    void givenNoValues_whenApproving_thenPreservesBodylessApproval(final String body) throws Exception {
        final var application = application(ApplicationStatus.READY_FOR_APPROVAL);
        approve(application.getId(), body, 204);
        assertThat(applicationRepository.findById(application.getId()).orElseThrow().getStatus()).isEqualTo(ApplicationStatus.APPROVED);
        assertNoAttributes(application.getId());
        mvc.perform(get("/public-api/applications/" + application.getId()).with(authentication(token("application", "read"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.charactersCombination").value(nullValue()))
                .andExpect(jsonPath("$.numbersCombination").value(nullValue()))
                .andExpect(jsonPath("$.markFrameIds").isArray()).andExpect(jsonPath("$.markFrameIds").isEmpty())
                .andExpect(jsonPath("$.markDescriptorIds").isArray()).andExpect(jsonPath("$.markDescriptorIds").isEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {"{\"markFrameIds\":[\"not-a-uuid\"]}", "{\"markDescriptorIds\":[\"not-a-uuid\"]}", "{\"markFrameIds\":[null]}", "{\"markDescriptorIds\":[null]}"})
    void givenInvalidIds_whenApproving_thenRejectsWithoutChangingApplication(final String body) throws Exception {
        final var application = application(ApplicationStatus.READY_FOR_APPROVAL);
        approve(application.getId(), body, 400);
        assertThat(applicationRepository.findById(application.getId()).orElseThrow().getStatus()).isEqualTo(ApplicationStatus.READY_FOR_APPROVAL);
        verifyNoInteractions(events);
    }

    @ParameterizedTest
    @EnumSource(value = ApplicationStatus.class, names = {"DRAFT", "SUBMITTED", "APPROVED"})
    void givenInvalidTransition_whenApproving_thenLeavesAttributesAndHistoryUnchanged(final ApplicationStatus initialStatus) throws Exception {
        final var application = application(initialStatus);
        approve(application.getId(), ATTRIBUTES, 409);
        assertThat(applicationRepository.findById(application.getId()).orElseThrow().getStatus()).isEqualTo(initialStatus);
        assertNoAttributes(application.getId());
        assertThat(applicationStatusHistoryJpaRepository.findAll()).isEmpty();
        verifyNoInteractions(events);
    }

    @Test
    void givenPublicationFailure_whenApproving_thenRollsBackAttributesStatusAndHistory() throws Exception {
        final var application = application(ApplicationStatus.READY_FOR_APPROVAL);
        doThrow(new IllegalStateException("outbox unavailable")).when(events).publishApplicationApprovedEvent(any());
        approve(application.getId(), ATTRIBUTES, 500);
        assertThat(applicationRepository.findById(application.getId()).orElseThrow().getStatus()).isEqualTo(ApplicationStatus.READY_FOR_APPROVAL);
        assertNoAttributes(application.getId());
        assertThat(applicationStatusHistoryJpaRepository.findAll()).isEmpty();
    }

    private Application application(final ApplicationStatus status) {
        return storageHelper.store(ApplicationGenerator.generate(builder -> builder.status(status)
                .applicationType(ApplicationType.NEW_REGISTRATION).registrationDetailType(MarkType.RESPONSIBILITY_MARK).auditStatus(AuditStatus.NOT_NEEDED)));
    }

    private void approve(final UUID id, final String body, final int expectedStatus) throws Exception {
        final var request = post("/ui-api/applications/" + id + "/transitions/approve")
                .with(authentication(token("marklicence-application", "update")));
        if (body != null && !body.isEmpty()) {
            request.contentType(MediaType.APPLICATION_JSON).content(body);
        }
        mvc.perform(request).andExpect(status().is(expectedStatus));
    }

    private void assertNoAttributes(final UUID id) {
        assertThat(jdbc.queryForMap("select characters_combination, numbers_combination, mark_frame_ids, mark_descriptor_ids from application where id = ?", id)
                .values()).containsOnlyNulls();
    }

    private static JeapAuthenticationToken token(final String resource, final String operation) {
        return JeapAuthenticationTestTokenBuilder.create().withUserRoles(SemanticApplicationRole.builder()
                .system("prezius").resource(resource).operation(operation).build()).build();
    }
}
