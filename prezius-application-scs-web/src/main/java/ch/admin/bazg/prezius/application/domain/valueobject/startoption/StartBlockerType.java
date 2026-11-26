package ch.admin.bazg.prezius.application.domain.valueobject.startoption;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
@Getter
public enum StartBlockerType {

    MISSING_REQUIRED_REGISTRATION(false),
    ALREADY_REGISTERED(false),
    USER_INPUT_REQUIRED(true);

    // if true it will only be used by UI to show, but it will not block when the user tries to create an application
    private final boolean onlyForUiDisplay;
}
