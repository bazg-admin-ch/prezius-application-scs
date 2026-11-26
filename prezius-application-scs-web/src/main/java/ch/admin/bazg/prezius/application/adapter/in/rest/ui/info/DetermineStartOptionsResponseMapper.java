package ch.admin.bazg.prezius.application.adapter.in.rest.ui.info;

import ch.admin.bazg.prezius.application.api.ui.model.AlreadyRegisteredBlockerDto;
import ch.admin.bazg.prezius.application.api.ui.model.ApplicationStartBlockerDto;
import ch.admin.bazg.prezius.application.api.ui.model.ApplicationStartOptionDto;
import ch.admin.bazg.prezius.application.api.ui.model.ApplicationStartOptionsResponseDto;
import ch.admin.bazg.prezius.application.api.ui.model.ExistingRegistrationDto;
import ch.admin.bazg.prezius.application.api.ui.model.MissingRequiredRegistrationBlockerDto;
import ch.admin.bazg.prezius.application.api.ui.model.UserInputOptionApplicationStartDto;
import ch.admin.bazg.prezius.application.api.ui.model.UserInputOptionDto;
import ch.admin.bazg.prezius.application.api.ui.model.UserInputOptionInfoDto;
import ch.admin.bazg.prezius.application.api.ui.model.UserInputOptionQuestionDto;
import ch.admin.bazg.prezius.application.api.ui.model.UserInputRequiredBlockerDto;
import ch.admin.bazg.prezius.application.domain.domainservice.startoption.RequiresRegistrationRule;
import ch.admin.bazg.prezius.application.domain.domainservice.startoption.RequiresUserInputRule;
import ch.admin.bazg.prezius.application.domain.domainservice.startoption.UniqueRegistrationRule;
import ch.admin.bazg.prezius.application.domain.persisted.RegistrationReference;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStartOption;
import ch.admin.bazg.prezius.application.domain.valueobject.startoption.ApplicationStartBlocker;
import ch.admin.bazg.prezius.application.domain.valueobject.startoption.StartOptionAssessment;
import ch.admin.bazg.prezius.common.domain.register.RegistrationDetailType;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
interface DetermineStartOptionsResponseMapper {

    default ApplicationStartOptionsResponseDto toResponseDto(final List<StartOptionAssessment> startOptionAssessments) {
        return new ApplicationStartOptionsResponseDto(toStartOptionDtoList(startOptionAssessments));
    }

    List<ApplicationStartOptionDto> toStartOptionDtoList(final List<StartOptionAssessment> startOptionAssessments);

    ApplicationStartOptionDto toStartOptionDto(StartOptionAssessment startOptionAssessment);

    @Mapping(target = "id", source = "registrationId")
    @Mapping(target = "type", source = "registrationDetailType.type")
    ExistingRegistrationDto toExistingRegistrationDto(RegistrationReference registrationReference);

    default ApplicationStartOptionDto.StartOptionEnum toStartOptionEnum(final ApplicationStartOption source) {
        return ApplicationStartOptionDto.StartOptionEnum.fromValue(source.name());
    }

    default ch.admin.bazg.prezius.application.api.ui.model.RegistrationDetailType toRegistrationDetailTypeEnum(final RegistrationDetailType detailType) {
        if (detailType == null) return null;
        return ch.admin.bazg.prezius.application.api.ui.model.RegistrationDetailType.fromValue(detailType.getName());
    }

    default ApplicationStartBlockerDto toStartBlockerDto(final ApplicationStartBlocker applicationStartBlocker) {
        if (applicationStartBlocker == null) {
            return null;
        }
        return switch (applicationStartBlocker.getType()) {
            case ALREADY_REGISTERED -> toAlreadyRegisteredBlockerDto((UniqueRegistrationRule.Blocker) applicationStartBlocker);
            case MISSING_REQUIRED_REGISTRATION -> toMissingRequiredRegistrationBlockerDto((RequiresRegistrationRule.Blocker) applicationStartBlocker);
            case USER_INPUT_REQUIRED -> toUserInputRequiredBlockerDto((RequiresUserInputRule.Blocker) applicationStartBlocker);
        };
    }

    @Mapping(target = "type", constant = "ALREADY_REGISTERED")
    AlreadyRegisteredBlockerDto toAlreadyRegisteredBlockerDto(UniqueRegistrationRule.Blocker blocker);

    @Mapping(target = "type", constant = "MISSING_REQUIRED_REGISTRATION")
    @Mapping(target = "missingRegistrationType", source = "missingRegistrationDetailType.type")
    MissingRequiredRegistrationBlockerDto toMissingRequiredRegistrationBlockerDto(RequiresRegistrationRule.Blocker blocker);

    @Mapping(target = "type", constant = "USER_INPUT_REQUIRED")
    @Mapping(target = "questionKey", source = "userQuestion.questionKey")
    @Mapping(target = "yes", source = "userQuestion.yes")
    @Mapping(target = "no", source = "userQuestion.no")
    UserInputRequiredBlockerDto toUserInputRequiredBlockerDto(RequiresUserInputRule.Blocker blocker);

    default UserInputOptionDto toUserInputOptionDto(final RequiresUserInputRule.UserOption userOption) {
        if (userOption == null) {
            return null;
        }
        return switch (userOption) {
            case final RequiresUserInputRule.ApplicationStart applicationStart -> toUserInputOptionApplicationStartDto(applicationStart);
            case final RequiresUserInputRule.Info info -> toUserInputOptionInfoDto(info);
            case final RequiresUserInputRule.Question question -> toUserInputOptionQuestionDto(question);
        };
    }

    UserInputOptionApplicationStartDto toUserInputOptionApplicationStartDto(RequiresUserInputRule.ApplicationStart applicationStart);
    UserInputOptionInfoDto toUserInputOptionInfoDto(RequiresUserInputRule.Info info);
    UserInputOptionQuestionDto toUserInputOptionQuestionDto(RequiresUserInputRule.Question userQuestion);



}
