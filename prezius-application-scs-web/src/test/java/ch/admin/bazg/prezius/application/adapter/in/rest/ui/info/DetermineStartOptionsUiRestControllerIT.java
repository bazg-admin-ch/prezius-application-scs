package ch.admin.bazg.prezius.application.adapter.in.rest.ui.info;

import ch.admin.bazg.prezius.application.application.ports.in.usecase.DetermineStartOptionsUseCase;
import ch.admin.bazg.prezius.application.common.ITBase;
import ch.admin.bazg.prezius.application.domain.domainservice.startoption.RequiresUserInputRule;
import ch.admin.bazg.prezius.application.domain.domainservice.startoption.UniqueRegistrationRule;
import ch.admin.bazg.prezius.application.domain.persisted.RegistrationReferenceGenerator;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStartOption;
import ch.admin.bazg.prezius.application.domain.valueobject.startoption.StartOptionAssessment;
import ch.admin.bazg.prezius.common.domain.register.LicenceType;
import ch.admin.bazg.prezius.common.domain.register.RegistrationType;
import ch.admin.bit.jeap.security.resource.semanticAuthentication.SemanticApplicationRole;
import ch.admin.bit.jeap.security.resource.token.JeapAuthenticationToken;
import ch.admin.bit.jeap.security.test.resource.JeapAuthenticationTestTokenBuilder;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStartOption.ADDITIONAL_LICENCE_FOR_TRADING_IN_BANKING;
import static ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStartOption.ADDITIONAL_MELTERS_MARK;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
class DetermineStartOptionsUiRestControllerIT extends ITBase {

    private static final String BUSINESS_PARTNER_ID = "10000012345";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DetermineStartOptionsUseCase determineStartOptionsUseCase;

    private static final String API_URL = "/ui-api/application-start-options";

    @Test
    void whenReturnsTwoStartOptionAssessments_thenCallUseCaseAndReturnCorrectResponse() {
        final String expectedResponseBody = """
                {
                  "startOptions": [
                    {
                      "startOption": "ADDITIONAL_MELTERS_MARK",
                      "uniqueRegistrationDetailType": "MELTERS_LICENCE",
                      "registrationType": "LICENCE",
                      "startable": true,
                      "blocker": null,
                      "existingRegistration":
                        {
                          "id": "3fa85f64-5717-4562-b3fc-2c963f66afa6",
                          "type": "LICENCE",
                          "expiresOn": "2025-09-16",
                          "registeredOn": "2025-09-17"
                        }
                    },
                    {
                      "startOption": "ADDITIONAL_LICENCE_FOR_TRADING_IN_BANKING",
                      "uniqueRegistrationDetailType": null,
                      "registrationType": "LICENCE",
                      "startable": false,
                      "blocker": {
                        "type": "USER_INPUT_REQUIRED",
                        "questionKey": "question.part_of_gruppengesellschaft",
                        "yes": {
                          "type": "APPLICATION_START",
                          "registrationDetailType": "ADDITIONAL_LICENCE_FOR_TRADING_IN_BANKING"
                        },
                        "no": {
                          "type": "QUESTION",
                          "questionKey": "some.should_start_assayer_licence_application",
                          "yes": {
                            "type": "INFO",
                            "infoKey": "some.info"
                          },
                          "no": null
                        }
                      },
                      "existingRegistration": null
                    }
                  ]
                }
                """;
        when(determineStartOptionsUseCase.process(any())).thenReturn(List.of(
                new StartOptionAssessment(
                        ADDITIONAL_MELTERS_MARK, LicenceType.MELTERS_LICENCE, RegistrationType.LICENCE,
                        true, null,
                        RegistrationReferenceGenerator.generate(r -> r
                                        .registrationId(UUID.fromString("3fa85f64-5717-4562-b3fc-2c963f66afa6"))
                                        .registrationDetailType(LicenceType.PURCHASE_REGISTRATION)
                                        .expiresOn(LocalDate.of(2025, 9, 16))
                                        .registeredOn(LocalDate.of(2025, 9, 17)))
                ),
                new StartOptionAssessment(
                        ADDITIONAL_LICENCE_FOR_TRADING_IN_BANKING, null, RegistrationType.LICENCE,
                        false,
                        new RequiresUserInputRule.Blocker(new RequiresUserInputRule.Question(
                                "question.part_of_gruppengesellschaft",
                                new RequiresUserInputRule.ApplicationStart(LicenceType.ADDITIONAL_LICENCE_FOR_TRADING_IN_BANKING),
                                new RequiresUserInputRule.Question(
                                        "some.should_start_assayer_licence_application",
                                        new RequiresUserInputRule.Info("some.info"),
                                        null
                                )
                        )),
                        null)));

        assertDoesNotThrow(() -> {
            mockMvc.perform(get(API_URL).with(authentication(authenticationWithBpToken("read"))))
                   .andExpect(status().isOk())
                   .andExpect(content().json(expectedResponseBody));
        });

        verify(determineStartOptionsUseCase).process(BUSINESS_PARTNER_ID);
    }

    @Test
    void whenReturnsAllStartOptionAssessments_thenReturnOk() {
        final List<StartOptionAssessment> assessments = Stream.of(ApplicationStartOption.values())
                                                              .map(this::createStartOptionAssessment)
                                                              .toList();
        when(determineStartOptionsUseCase.process(any())).thenReturn(assessments);

        assertDoesNotThrow(() -> {
            mockMvc.perform(get(API_URL).with(authentication(authenticationWithBpToken("read"))))
                   .andExpect(status().isOk());
        });

        verify(determineStartOptionsUseCase).process(BUSINESS_PARTNER_ID);
    }

    @Test
    void whenCalledWithWrongBpRole_thenReturn403() {
        assertDoesNotThrow(() -> {
            mockMvc.perform(get(API_URL).with(authentication(authenticationWithBpToken("test"))))
                   .andExpect(status().isForbidden());
        });
    }

    @Test
    void whenCalledWithUserRoleToken_thenReturn403() {
        final var role = SemanticApplicationRole.builder().system("prezius").resource("application").operation("read").build();
        final var userToken = JeapAuthenticationTestTokenBuilder.create().withUserRoles(role).build();
        assertDoesNotThrow(() -> {
            mockMvc.perform(get(API_URL).with(authentication(userToken)))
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
            mockMvc.perform(get(API_URL).with(authentication(invalidBpToken)))
                   .andExpect(status().isForbidden());
        });
    }

    private JeapAuthenticationToken authenticationWithBpToken(final String operation) {
        final var role = SemanticApplicationRole.builder().system("prezius").resource("application").operation(operation).build();
        return JeapAuthenticationTestTokenBuilder.create().withBusinessPartnerRoles(BUSINESS_PARTNER_ID, role).build();
    }

    private StartOptionAssessment createStartOptionAssessment(final ApplicationStartOption startOption) {
        return startOption.getUniqueRegistrationDetailType().isPresent()
                ? StartOptionAssessment.ok(startOption)
                : StartOptionAssessment.blocked(startOption, RegistrationType.LICENCE, new UniqueRegistrationRule.Blocker(List.of(LicenceType.MELTERS_LICENCE)), List.of());
    }

}

