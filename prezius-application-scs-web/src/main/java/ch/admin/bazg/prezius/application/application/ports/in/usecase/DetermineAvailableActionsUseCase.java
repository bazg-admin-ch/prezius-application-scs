package ch.admin.bazg.prezius.application.application.ports.in.usecase;

import ch.admin.bazg.prezius.application.application.ports.common.ApplicationAuthorizationServiceInput;
import ch.admin.bazg.prezius.application.domain.domainservice.transition.TransitionGuard;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStatus;
import ch.admin.bazg.prezius.application.domain.valueobject.OtherAction;
import ch.admin.bazg.prezius.application.domain.valueobject.StatusChangeAction;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.validation.annotation.Validated;

import java.util.List;

@Validated
public interface DetermineAvailableActionsUseCase {

    Output process(@NotNull @Valid ApplicationAuthorizationServiceInput input);

    record Output(
            List<StatusChangeActionItem> statusChangeActionItems,
            List<OtherActionItem> otherActionItems
    ) {
    }

    record StatusChangeActionItem(
            StatusChangeAction key,
            ApplicationStatus targetStatus,
            boolean enabled,
            TransitionGuard.ViolatedReasonType disabledReasonKey
    ) {
    }

    record OtherActionItem(
            OtherAction key
    ) {
    }
}
