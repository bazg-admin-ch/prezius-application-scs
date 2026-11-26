package ch.admin.bazg.prezius.application.adapter.in.rest.ui.applications;

import ch.admin.bazg.prezius.application.api.ui.model.OtherActionItemDto;
import ch.admin.bazg.prezius.application.api.ui.model.StatusChangeActionItemDto;
import ch.admin.bazg.prezius.application.api.ui.model.ViolatedReasonType;
import ch.admin.bazg.prezius.application.application.ports.in.usecase.DetermineAvailableActionsUseCase;
import ch.admin.bazg.prezius.application.domain.domainservice.transition.TransitionGuard;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStatus;
import ch.admin.bazg.prezius.application.domain.valueobject.OtherAction;
import ch.admin.bazg.prezius.application.domain.valueobject.StatusChangeAction;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static ch.admin.bazg.prezius.application.common.mocks.MockProfiles.TEST;
import static org.assertj.core.api.Assertions.assertThat;

@ActiveProfiles(TEST)
@SpringBootTest(classes = {
        GetActionListResponseMapperImpl.class
})
@RequiredArgsConstructor(onConstructor_ = @Autowired)
class GetActionListResponseMapperTest {

    @Autowired
    private GetActionListResponseMapper mapper;

    @Test
    void mapsAllFieldsCorrectly() {
        var output = new DetermineAvailableActionsUseCase.Output(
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
                        TransitionGuard.ViolatedReasonType.WRONG_ACTOR_TYPE)),
            List.of(
                new DetermineAvailableActionsUseCase.OtherActionItem(
                        OtherAction.EDIT_DOCUMENTS),
                new DetermineAvailableActionsUseCase.OtherActionItem(
                        OtherAction.DELETE_APPLICATION)));

        final var dto = mapper.toDto(output);

        // Assert
        assertThat(dto.getStatusChangeActions()).hasSize(2);
        assertThat(dto.getStatusChangeActions()).containsExactlyInAnyOrder(
                new StatusChangeActionItemDto(
                        StatusChangeActionItemDto.KeyEnum.ACCEPT,
                        ch.admin.bazg.prezius.application.api.ui.model.ApplicationStatus.SUBMITTED,
                        Boolean.TRUE),
                new StatusChangeActionItemDto(
                        StatusChangeActionItemDto.KeyEnum.REQUEST_REVISION,
                        ch.admin.bazg.prezius.application.api.ui.model.ApplicationStatus.AWAITING_CUSTOMER_ACTION,
                        Boolean.FALSE)
                        .disabledReasonKey(ViolatedReasonType.WRONG_ACTOR_TYPE));
        assertThat(dto.getOtherActions()).hasSize(2);
        assertThat(dto.getOtherActions()).containsExactlyInAnyOrder(
                new OtherActionItemDto(OtherActionItemDto.KeyEnum.EDIT_DOCUMENTS),
                new OtherActionItemDto(OtherActionItemDto.KeyEnum.DELETE_APPLICATION));
    }
}
