package ch.admin.bazg.prezius.application.domain.valueobject.startoption;

import ch.admin.bazg.prezius.common.domain.register.RegistrationDetailType;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.List;

@RequiredArgsConstructor
@Getter
public abstract class ApplicationStartBlocker {
    
    protected final StartBlockerType type;
    protected final List<RegistrationDetailType> detailTypeFilter; // defines which registrations shall be shown in existingRegistrations

    protected ApplicationStartBlocker(StartBlockerType type) {
        this(type, List.of());
    }
}
