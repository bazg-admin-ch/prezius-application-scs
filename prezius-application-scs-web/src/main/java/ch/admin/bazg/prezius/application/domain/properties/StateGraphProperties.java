package ch.admin.bazg.prezius.application.domain.properties;

import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationFlowType;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

@Validated
@ConfigurationProperties(prefix = "domain.state-graph")
public record StateGraphProperties(
        @NotNull Map<@NotNull ApplicationFlowType, @Valid @NotNull WorkflowProperties> workflows
) {

    public record WorkflowProperties(
            @NotNull Map<@NotNull ApplicationStatus, @Valid @NotNull Transitions> transitions
    ) {
        public List<ApplicationStatus> getAvailableTargetStatus(final ApplicationStatus fromStatus) {
            return Optional.ofNullable(transitions.get(fromStatus))
                    .map(Transitions::getAllTargetStatus)
                    .orElse(List.of());
        }
    }

    public record Transitions(
            @NotNull ApplicationStatus main,
            List<ApplicationStatus> alternatives
    ) {
        public List<ApplicationStatus> getAllTargetStatus() {
            return Stream.concat(Stream.of(main), Stream.ofNullable(alternatives).flatMap(Collection::stream)).toList();
        }
    }

    public List<ApplicationStatus> getAvailableTargetStatus(final ApplicationFlowType applicationFlowType, final ApplicationStatus fromStatus) {
        return getWorkflowProperties(applicationFlowType).getAvailableTargetStatus(fromStatus);
    }

    public WorkflowProperties getWorkflowProperties(final ApplicationFlowType applicationFlowType) {
        return Optional.ofNullable(workflows.get(applicationFlowType))
                .orElseThrow(() -> new IllegalArgumentException("No workflow configured for application flow type: " + applicationFlowType));
    }
}
