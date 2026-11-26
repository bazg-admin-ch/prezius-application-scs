package ch.admin.bazg.prezius.application.domain.properties;

import ch.admin.bazg.prezius.application.domain.valueobject.ActorType;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStatus;
import ch.admin.bazg.prezius.application.domain.valueobject.OtherAction;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;
import java.util.Map;

@ConfigurationProperties(prefix = "domain.ui-actions")
public record UiActionProperties(
        Map<ActorType, Map<ApplicationStatus, List<OtherAction>>> otherActions
) {}
