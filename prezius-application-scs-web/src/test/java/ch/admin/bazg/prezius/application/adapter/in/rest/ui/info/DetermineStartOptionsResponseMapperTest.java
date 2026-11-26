package ch.admin.bazg.prezius.application.adapter.in.rest.ui.info;

import ch.admin.bazg.prezius.application.api.ui.model.AlreadyRegisteredBlockerDto;
import ch.admin.bazg.prezius.application.api.ui.model.ApplicationStartBlockerDto;
import ch.admin.bazg.prezius.application.api.ui.model.ApplicationStartOptionDto;
import ch.admin.bazg.prezius.application.api.ui.model.MissingRequiredRegistrationBlockerDto;
import ch.admin.bazg.prezius.application.api.ui.model.UserInputOptionApplicationStartDto;
import ch.admin.bazg.prezius.application.api.ui.model.UserInputOptionInfoDto;
import ch.admin.bazg.prezius.application.api.ui.model.UserInputOptionQuestionDto;
import ch.admin.bazg.prezius.application.api.ui.model.UserInputRequiredBlockerDto;
import ch.admin.bazg.prezius.application.domain.domainservice.startoption.RequiresRegistrationRule;
import ch.admin.bazg.prezius.application.domain.domainservice.startoption.RequiresUserInputRule;
import ch.admin.bazg.prezius.application.domain.domainservice.startoption.UniqueRegistrationRule;
import ch.admin.bazg.prezius.application.domain.persisted.RegistrationReferenceGenerator;
import ch.admin.bazg.prezius.application.domain.valueobject.startoption.StartOptionAssessment;
import ch.admin.bazg.prezius.common.domain.register.LicenceType;
import ch.admin.bazg.prezius.common.domain.register.MarkType;
import ch.admin.bazg.prezius.common.domain.register.RegistrationType;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static ch.admin.bazg.prezius.application.common.mocks.MockProfiles.TEST;
import static ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStartOption.ADDITIONAL_LICENCE_FOR_TRADING_IN_BANKING;
import static ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStartOption.MELTERS_LICENCE_AND_MARK;
import static ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStartOption.RESPONSIBILITY_MARK;
import static org.assertj.core.api.Assertions.assertThat;

@ActiveProfiles(TEST)
@SpringBootTest(classes = {DetermineStartOptionsResponseMapperImpl.class})
@RequiredArgsConstructor(onConstructor_ = @Autowired)
class DetermineStartOptionsResponseMapperTest {

    private final DetermineStartOptionsResponseMapper mapperUnderTest;

    @Test
    void whenAssessmentHasRequiresUserInputBlocker_thenMapCorrectly() {
        final var startOptionAssessment = new StartOptionAssessment(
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
                null);

        final var mappedResult = mapperUnderTest.toResponseDto(List.of(startOptionAssessment));

        assertThat(mappedResult.getStartOptions()).hasSize(1);
        final var firstStartOptionDto = mappedResult.getStartOptions().getFirst();
        assertThat(firstStartOptionDto.getStartOption()).isEqualTo(ApplicationStartOptionDto.StartOptionEnum.ADDITIONAL_LICENCE_FOR_TRADING_IN_BANKING);
        assertThat(firstStartOptionDto.getStartable()).isFalse();
        assertThat(firstStartOptionDto.getUniqueRegistrationDetailType()).isNull();
        assertThat(firstStartOptionDto.getRegistrationType()).isEqualTo(ch.admin.bazg.prezius.application.api.ui.model.RegistrationType.LICENCE);
        assertThat(firstStartOptionDto.getExistingRegistration()).isNull();
        this.assertUserInputRequiredBlocker(firstStartOptionDto.getBlocker());
    }

    private void assertUserInputRequiredBlocker(final ApplicationStartBlockerDto startBlockerDto) {
        assertThat(startBlockerDto)
                .isNotNull()
                .isInstanceOf(UserInputRequiredBlockerDto.class);
        final var inputRequiredBlockerDto = (UserInputRequiredBlockerDto) startBlockerDto;
        assertThat(inputRequiredBlockerDto.getType()).isEqualTo(UserInputRequiredBlockerDto.TypeEnum.USER_INPUT_REQUIRED);
        assertThat(inputRequiredBlockerDto.getQuestionKey()).isEqualTo("question.part_of_gruppengesellschaft");

        this.assertMainYesOption(inputRequiredBlockerDto);
        this.assertMainNoOption(inputRequiredBlockerDto);

    }

    private void assertMainYesOption(final UserInputRequiredBlockerDto inputRequiredBlockerDto) {
        assertThat(inputRequiredBlockerDto.getYes()).isInstanceOf(UserInputOptionApplicationStartDto.class);
        final UserInputOptionApplicationStartDto yesQuestionDto = (UserInputOptionApplicationStartDto) inputRequiredBlockerDto.getYes();

        assertThat(yesQuestionDto.getRegistrationDetailType()).isEqualTo(ch.admin.bazg.prezius.application.api.ui.model.RegistrationDetailType.ADDITIONAL_LICENCE_FOR_TRADING_IN_BANKING);
        assertThat(yesQuestionDto.getType()).isEqualTo("APPLICATION_START");
    }

    private void assertMainNoOption(final UserInputRequiredBlockerDto inputRequiredBlockerDto) {
        assertThat(inputRequiredBlockerDto.getNo()).isInstanceOf(UserInputOptionQuestionDto.class);
        final UserInputOptionQuestionDto noDto = (UserInputOptionQuestionDto) inputRequiredBlockerDto.getNo();

        assertThat(noDto.getType()).isEqualTo("QUESTION");
        assertThat(noDto.getQuestionKey()).isEqualTo("some.should_start_assayer_licence_application");

        assertThat(noDto.getYes())
                .isNotNull()
                .isInstanceOf(UserInputOptionInfoDto.class);
        assertThat(((UserInputOptionInfoDto) noDto.getYes()).getInfoKey()).isEqualTo("some.info");
        assertThat(((UserInputOptionInfoDto) noDto.getYes()).getType()).isEqualTo("INFO");

        assertThat(noDto.getNo()).isNull();
    }

    @Test
    void whenAssessmentHasUniqueRegistrationBlocker_thenMapCorrectly() {
        final var startOptionAssessment = new StartOptionAssessment(
                MELTERS_LICENCE_AND_MARK, LicenceType.MELTERS_LICENCE, RegistrationType.LICENCE,
                false,
                new UniqueRegistrationRule.Blocker(List.of(LicenceType.MELTERS_LICENCE)),
                RegistrationReferenceGenerator.generate(r -> r
                        .registrationId(UUID.fromString("3fa85f64-5717-4562-b3fc-2c963f66afa6"))
                        .registrationDetailType(LicenceType.MELTERS_LICENCE)
                        .expiresOn(LocalDate.of(2024, 4, 16))
                        .registeredOn(LocalDate.of(2025, 9, 12))));

        final var mappedResult = mapperUnderTest.toResponseDto(List.of(startOptionAssessment));

        assertThat(mappedResult.getStartOptions()).hasSize(1);
        final var firstStartOptionDto = mappedResult.getStartOptions().getFirst();
        assertThat(firstStartOptionDto.getStartOption()).isEqualTo(ApplicationStartOptionDto.StartOptionEnum.MELTERS_LICENCE_AND_MARK);
        assertThat(firstStartOptionDto.getStartable()).isFalse();
        assertThat(firstStartOptionDto.getUniqueRegistrationDetailType()).isEqualTo(ch.admin.bazg.prezius.application.api.ui.model.RegistrationDetailType.MELTERS_LICENCE);
        assertThat(firstStartOptionDto.getRegistrationType()).isEqualTo(ch.admin.bazg.prezius.application.api.ui.model.RegistrationType.LICENCE);
        assertThat(firstStartOptionDto.getExistingRegistration())
                .isEqualTo(new ch.admin.bazg.prezius.application.api.ui.model.ExistingRegistrationDto(
                        UUID.fromString("3fa85f64-5717-4562-b3fc-2c963f66afa6"),
                        ch.admin.bazg.prezius.application.api.ui.model.RegistrationType.LICENCE,
                        LocalDate.of(2024, 4, 16),
                        LocalDate.of(2025, 9, 12)
                ))
        ;
        assertThat(firstStartOptionDto.getBlocker())
                .isNotNull()
                .isInstanceOf(AlreadyRegisteredBlockerDto.class);
        assertThat(((AlreadyRegisteredBlockerDto) firstStartOptionDto.getBlocker()).getType()).isEqualTo(AlreadyRegisteredBlockerDto.TypeEnum.ALREADY_REGISTERED);
    }

    @Test
    void whenAssessmentHasRequiresRegistrationBlocker_thenMapCorrectly() {
        final var startOptionAssessment = new StartOptionAssessment(
                MELTERS_LICENCE_AND_MARK, LicenceType.MELTERS_LICENCE, RegistrationType.LICENCE,
                false,
                new RequiresRegistrationRule.Blocker(LicenceType.MELTERS_LICENCE),
                null);

        final var mappedResult = mapperUnderTest.toResponseDto(List.of(startOptionAssessment));

        assertThat(mappedResult.getStartOptions()).hasSize(1);
        final var firstStartOptionDto = mappedResult.getStartOptions().getFirst();
        assertThat(firstStartOptionDto.getStartOption()).isEqualTo(ApplicationStartOptionDto.StartOptionEnum.MELTERS_LICENCE_AND_MARK);
        assertThat(firstStartOptionDto.getStartable()).isFalse();
        assertThat(firstStartOptionDto.getUniqueRegistrationDetailType()).isEqualTo(ch.admin.bazg.prezius.application.api.ui.model.RegistrationDetailType.MELTERS_LICENCE);
        assertThat(firstStartOptionDto.getRegistrationType()).isEqualTo(ch.admin.bazg.prezius.application.api.ui.model.RegistrationType.LICENCE);
        assertThat(firstStartOptionDto.getExistingRegistration()).isNull();
        assertThat(firstStartOptionDto.getBlocker())
                .isNotNull()
                .isInstanceOf(MissingRequiredRegistrationBlockerDto.class);
        assertThat(((MissingRequiredRegistrationBlockerDto) firstStartOptionDto.getBlocker()).getType()).isEqualTo(MissingRequiredRegistrationBlockerDto.TypeEnum.MISSING_REQUIRED_REGISTRATION);
        assertThat(((MissingRequiredRegistrationBlockerDto) firstStartOptionDto.getBlocker()).getMissingRegistrationDetailType()).isEqualTo(ch.admin.bazg.prezius.application.api.ui.model.RegistrationDetailType.MELTERS_LICENCE);
        assertThat(((MissingRequiredRegistrationBlockerDto) firstStartOptionDto.getBlocker()).getMissingRegistrationType()).isEqualTo(ch.admin.bazg.prezius.application.api.ui.model.RegistrationType.LICENCE);
    }

    @Test
    void whenAssessmentHasNoBlocker_thenMapCorrectly() {
        final var startOptionAssessment = new StartOptionAssessment(
                RESPONSIBILITY_MARK, MarkType.RESPONSIBILITY_MARK, RegistrationType.MARK,
                false, null, null);

        final var mappedResult = mapperUnderTest.toResponseDto(List.of(startOptionAssessment));

        assertThat(mappedResult.getStartOptions()).hasSize(1);
        final var firstStartOptionDto = mappedResult.getStartOptions().getFirst();
        assertThat(firstStartOptionDto.getStartOption()).isEqualTo(ApplicationStartOptionDto.StartOptionEnum.RESPONSIBILITY_MARK);
        assertThat(firstStartOptionDto.getStartable()).isFalse();
        assertThat(firstStartOptionDto.getUniqueRegistrationDetailType()).isEqualTo(ch.admin.bazg.prezius.application.api.ui.model.RegistrationDetailType.RESPONSIBILITY_MARK);
        assertThat(firstStartOptionDto.getRegistrationType()).isEqualTo(ch.admin.bazg.prezius.application.api.ui.model.RegistrationType.MARK);
        assertThat(firstStartOptionDto.getExistingRegistration()).isNull();
        assertThat(firstStartOptionDto.getBlocker()).isNull();
    }

}