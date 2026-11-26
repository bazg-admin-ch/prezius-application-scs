package ch.admin.bazg.prezius.application.domain.domainservice.transition;

import ch.admin.bazg.prezius.application.domain.valueobject.ActorType;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationFlowType;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStatus;
import ch.admin.bazg.prezius.application.domain.valueobject.StatusChangeAction;
import ch.admin.bazg.prezius.application.domain.valueobject.StatusTransition;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class TransitionGuardRegistry {

    private static final Map<ApplicationFlowType, Map<StatusTransition, List<TransitionGuard>>> guardsByApplicationFlowType = initializeGuards();

    public static List<TransitionGuard> getGuardsFor(final ApplicationFlowType applicationFlowType, final ApplicationStatus from, final ApplicationStatus to) {
        return findTransitionByFromAndToStatus(applicationFlowType, from, to)
                .map(transition -> guardsByApplicationFlowType.getOrDefault(applicationFlowType, Map.of()).getOrDefault(transition, List.of()))
                .orElse(List.of());
    }

    public static Optional<StatusTransition> findTransitionByFromAndToStatus(final ApplicationFlowType applicationFlowType, final ApplicationStatus from, final ApplicationStatus to) {
        return guardsByApplicationFlowType.getOrDefault(applicationFlowType, Map.of()).keySet().stream()
                .filter(transition -> transition.from().equals(from) && transition.to().equals(to))
                .findFirst();
    }

    private static Map<ApplicationFlowType, Map<StatusTransition, List<TransitionGuard>>> initializeGuards() {
        final var guardsMap = new EnumMap<ApplicationFlowType, Map<StatusTransition, List<TransitionGuard>>>(ApplicationFlowType.class);
        guardsMap.put(ApplicationFlowType.FULL, initializeFullFlowGuards());
        guardsMap.put(ApplicationFlowType.SHORT, initializeShortFlowGuards());
        guardsMap.put(ApplicationFlowType.DELETION, initializeDeletionGuards());
        return Collections.unmodifiableMap(guardsMap);
    }

    private static Map<StatusTransition, List<TransitionGuard>> initializeFullFlowGuards() {
        final var guardsMap = new HashMap<StatusTransition, List<TransitionGuard>>();

        guardsMap.put(new StatusTransition(ApplicationStatus.DRAFT, ApplicationStatus.SUBMITTED, StatusChangeAction.SUBMIT),
                      List.of(new ActorTypeGuard(ActorType.BUSINESS_PARTNER), new DocumentsUploadedGuard()));
        guardsMap.put(new StatusTransition(ApplicationStatus.CUSTOMER_REVIEW_REQUESTED, ApplicationStatus.SUBMITTED, StatusChangeAction.SUBMIT),
                      List.of(new ActorTypeGuard(ActorType.BUSINESS_PARTNER), new DocumentsUploadedGuard()));

        guardsMap.put(new StatusTransition(ApplicationStatus.SUBMITTED, ApplicationStatus.CUSTOMER_REVIEW_REQUESTED, StatusChangeAction.REQUEST_REVISION),
                      List.of(new ActorTypeGuard(ActorType.EMPLOYEE_EMK)));

        guardsMap.put(new StatusTransition(ApplicationStatus.SUBMITTED, ApplicationStatus.AWAITING_CUSTOMER_ACTION, StatusChangeAction.ACCEPT),
                      List.of(new ActorTypeGuard(ActorType.EMPLOYEE_EMK)));

        guardsMap.put(new StatusTransition(ApplicationStatus.AWAITING_CUSTOMER_ACTION, ApplicationStatus.AWAITING_PAYMENT, StatusChangeAction.COMPLETE_CUSTOMER_ACTIONS),
                      List.of(new ActorTypeGuard(ActorType.BUSINESS_PARTNER), new DocumentsUploadedGuard()));

        guardsMap.put(new StatusTransition(ApplicationStatus.AWAITING_PAYMENT, ApplicationStatus.READY_FOR_APPROVAL, StatusChangeAction.COMPLETE_CUSTOMER_ACTIONS),
                      List.of(new ActorTypeGuard(ActorType.SYSTEM, ActorType.BUSINESS_PARTNER), new InvoicePaidGuard()));

        guardsMap.put(new StatusTransition(ApplicationStatus.FINAL_REWORK_REQUESTED, ApplicationStatus.READY_FOR_APPROVAL, StatusChangeAction.SUBMIT_FOR_APPROVAL),
                      List.of(new ActorTypeGuard(ActorType.BUSINESS_PARTNER), new DocumentsUploadedGuard()));

        guardsMap.put(new StatusTransition(ApplicationStatus.READY_FOR_APPROVAL, ApplicationStatus.FINAL_REWORK_REQUESTED, StatusChangeAction.REQUEST_REVISION),
                      List.of(new ActorTypeGuard(ActorType.EMPLOYEE_EMK)));

        guardsMap.put(new StatusTransition(ApplicationStatus.READY_FOR_APPROVAL, ApplicationStatus.APPROVED, StatusChangeAction.APPROVE),
                      List.of(new ActorTypeGuard(ActorType.EMPLOYEE_EMK), new AuditStatusNotPendingGuard()));

        guardsMap.put(new StatusTransition(ApplicationStatus.AWAITING_CUSTOMER_ACTION, ApplicationStatus.CANCELLED, StatusChangeAction.CANCEL),
                      List.of(new ActorTypeGuard(ActorType.SYSTEM), new InvoiceNotPaidGuard()));

        guardsMap.put(new StatusTransition(ApplicationStatus.AWAITING_PAYMENT, ApplicationStatus.CANCELLED, StatusChangeAction.CANCEL),
                      List.of(new ActorTypeGuard(ActorType.SYSTEM), new InvoiceNotPaidGuard()));

        guardsMap.put(new StatusTransition(ApplicationStatus.SUBMITTED, ApplicationStatus.CANCELLED, StatusChangeAction.CANCEL),
                      List.of(new ActorTypeGuard(ActorType.EMPLOYEE_EMK, ActorType.SYSTEM)));

        guardsMap.put(new StatusTransition(ApplicationStatus.READY_FOR_APPROVAL, ApplicationStatus.CANCELLED, StatusChangeAction.CANCEL),
                      List.of(new ActorTypeGuard(ActorType.EMPLOYEE_EMK, ActorType.SYSTEM)));

        guardsMap.put(new StatusTransition(ApplicationStatus.FINAL_REWORK_REQUESTED, ApplicationStatus.CANCELLED, StatusChangeAction.CANCEL),
                      List.of(new ActorTypeGuard(ActorType.SYSTEM)));

        return Collections.unmodifiableMap(guardsMap);
    }

    private static Map<StatusTransition, List<TransitionGuard>> initializeShortFlowGuards() {
        final var guardsMap = new HashMap<StatusTransition, List<TransitionGuard>>();

        guardsMap.put(new StatusTransition(ApplicationStatus.DRAFT, ApplicationStatus.SUBMITTED, StatusChangeAction.SUBMIT),
                      List.of(new ActorTypeGuard(ActorType.BUSINESS_PARTNER), new DocumentsUploadedGuard()));
        guardsMap.put(new StatusTransition(ApplicationStatus.CUSTOMER_REVIEW_REQUESTED, ApplicationStatus.SUBMITTED, StatusChangeAction.SUBMIT),
                      List.of(new ActorTypeGuard(ActorType.BUSINESS_PARTNER), new DocumentsUploadedGuard()));

        guardsMap.put(new StatusTransition(ApplicationStatus.SUBMITTED, ApplicationStatus.CUSTOMER_REVIEW_REQUESTED, StatusChangeAction.REQUEST_REVISION),
                      List.of(new ActorTypeGuard(ActorType.EMPLOYEE_EMK)));

        guardsMap.put(new StatusTransition(ApplicationStatus.SUBMITTED, ApplicationStatus.AWAITING_PAYMENT, StatusChangeAction.ACCEPT),
                      List.of(new ActorTypeGuard(ActorType.EMPLOYEE_EMK)));

        guardsMap.put(new StatusTransition(ApplicationStatus.SUBMITTED, ApplicationStatus.CANCELLED, StatusChangeAction.CANCEL),
                      List.of(new ActorTypeGuard(ActorType.EMPLOYEE_EMK, ActorType.SYSTEM)));

        guardsMap.put(new StatusTransition(ApplicationStatus.AWAITING_PAYMENT, ApplicationStatus.APPROVED, StatusChangeAction.APPROVE),
                      List.of(new ActorTypeGuard(ActorType.SYSTEM), new InvoicePaidGuard(), new AuditStatusNotPendingGuard()));

        guardsMap.put(new StatusTransition(ApplicationStatus.AWAITING_PAYMENT, ApplicationStatus.CANCELLED, StatusChangeAction.CANCEL),
                      List.of(new ActorTypeGuard(ActorType.SYSTEM), new InvoiceNotPaidGuard()));

        return Collections.unmodifiableMap(guardsMap);
    }

    private static Map<StatusTransition, List<TransitionGuard>> initializeDeletionGuards() {
        final var guardsMap = new HashMap<StatusTransition, List<TransitionGuard>>();

        guardsMap.put(new StatusTransition(ApplicationStatus.DRAFT, ApplicationStatus.READY_FOR_APPROVAL, StatusChangeAction.SUBMIT_FOR_APPROVAL),
                      List.of(new ActorTypeGuard(ActorType.BUSINESS_PARTNER)));

        guardsMap.put(new StatusTransition(ApplicationStatus.READY_FOR_APPROVAL, ApplicationStatus.APPROVED, StatusChangeAction.APPROVE),
                      List.of(new ActorTypeGuard(ActorType.EMPLOYEE_EMK), new AuditStatusNotPendingGuard()));

        guardsMap.put(new StatusTransition(ApplicationStatus.READY_FOR_APPROVAL, ApplicationStatus.CANCELLED, StatusChangeAction.CANCEL),
                      List.of(new ActorTypeGuard(ActorType.EMPLOYEE_EMK)));

        return Collections.unmodifiableMap(guardsMap);
    }

}
