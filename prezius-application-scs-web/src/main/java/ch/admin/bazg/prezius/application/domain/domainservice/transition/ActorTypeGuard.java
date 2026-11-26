package ch.admin.bazg.prezius.application.domain.domainservice.transition;

import ch.admin.bazg.prezius.application.domain.persisted.Application;
import ch.admin.bazg.prezius.application.domain.valueobject.ActorType;
import lombok.RequiredArgsConstructor;

import java.util.List;

@RequiredArgsConstructor
class ActorTypeGuard implements TransitionGuard {

    private final List<ActorType> requiredActorTypes;

    public ActorTypeGuard(final ActorType... actorType){
        this(List.of(actorType));
    }

    @Override
    public Decision determineDecision(final Application application, final ActorType givenActorType) {
        if (requiredActorTypes.contains(givenActorType)) {
            return Decision.allowed();
        }
        return Decision.denied(ViolatedReasonType.WRONG_ACTOR_TYPE, List.of());
    }
}