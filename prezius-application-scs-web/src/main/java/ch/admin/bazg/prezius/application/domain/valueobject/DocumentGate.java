package ch.admin.bazg.prezius.application.domain.valueobject;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
@Getter
public enum DocumentGate {
    SUBMISSION(1),
    APPROVAL(2);

    private final int order;
}
