package ch.admin.bazg.prezius.application.domain.valueobject;

public record StatusTransition(
        ApplicationStatus from,
        ApplicationStatus to,
        StatusChangeAction action
) {
}
