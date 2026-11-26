import { patchState, signalStore, withMethods, withState } from '@ngrx/signals';
import { inject } from '@angular/core';
import { rxMethod } from '@ngrx/signals/rxjs-interop';
import { pipe } from 'rxjs';
import { switchMap } from 'rxjs/operators';
import { tapResponse } from '@ngrx/operators';
import {
  ApproveApplicationRequestDto,
  ApplicationDetailsDto,
  ApplicationStatus,
  ApplicationStatusTransitionService,
  ApplicationType,
  CancelApplicationRequest,
  DeleteDraftApplicationService,
  GetActionListResponseDto,
  GetApplicationDetailsService,
  GetApplicationProgressDto,
  GetRegistrationReferenceService,
  GetServiceUrls200Response,
  OtherActionItemDto,
  ProgressBannerDto,
  ProgressStepDto,
  RegistrationDetailType,
  RegistrationReferenceDto,
  RejectedDocumentDto,
  RequestRevisionRequest,
  ServiceURLsService,
  StatusChangeActionItemDto,
} from '../../modules/openapi';

interface DetailState {
  loadedApplicationDetails: boolean;
  loadedApplicationProgress: boolean;
  applicationDetails: ApplicationDetailsDto;
  progressBanner: ProgressBannerDto | null;
  progressSteps: ProgressStepDto[];
  statusChangeActions: StatusChangeActionItemDto[];
  otherActions: OtherActionItemDto[];
  deleted: boolean;
  applicationId: string;
  preziusInputServiceBaseUrl: string;
  preziusRegisterServiceBaseUrl: string;
  registrationBusinessId: string;
}

const initialState: DetailState = {
  applicationDetails: {
    applicationType: ApplicationType.NewRegistration,
    status: ApplicationStatus.Draft,
    submittedAt: '',
    registrationDetailType: RegistrationDetailType.AssayersMark,
    requiredDocuments: [],
    businessPartner: {
      id: '',
      name: '',
      email: '',
      phoneNumber: '',
      addressStreet: '',
      zipCode: '',
      city: '',
    },
    businessId: '',
  },
  loadedApplicationDetails: false,
  loadedApplicationProgress: false,
  progressBanner: null,
  progressSteps: [],
  statusChangeActions: [],
  otherActions: [],
  deleted: false,
  applicationId: '',
  preziusInputServiceBaseUrl: '',
  preziusRegisterServiceBaseUrl: '',
  registrationBusinessId: '',
};

export const DetailStore = signalStore(
  { providedIn: 'root' },
  withState(initialState),
  withMethods((store) => {
    const getApplicationDetailsService: GetApplicationDetailsService = inject(GetApplicationDetailsService);
    const applicationStatusTransitionService: ApplicationStatusTransitionService = inject(ApplicationStatusTransitionService);
    const deleteDraftApplicationService: DeleteDraftApplicationService = inject(DeleteDraftApplicationService);
    const serviceUrlsService: ServiceURLsService = inject(ServiceURLsService);
    const getRegistrationReferenceService: GetRegistrationReferenceService = inject(GetRegistrationReferenceService);

    const loadApplicationDetails = rxMethod<void>(
      pipe(
        switchMap(() => {
          return getApplicationDetailsService.getApplication(store.applicationId()).pipe(
            tapResponse({
              next: (res: ApplicationDetailsDto) => {
                patchState(store, { applicationDetails: res, loadedApplicationDetails: true });
                if (res.subjectRegistrationId) {
                  loadRegistrationReference(res.subjectRegistrationId);
                }
              },
              error: (err) => {
                console.error(err);
              },
            }),
          );
        }),
      ),
    );

    const loadApplicationProgress = rxMethod<void>(
      pipe(
        switchMap(() => {
          return getApplicationDetailsService.getApplicationProgress(store.applicationId()).pipe(
            tapResponse({
              next: (res: GetApplicationProgressDto) => {
                patchState(store, {
                  progressBanner: res.banner ?? null,
                  progressSteps: res.steps ?? [],
                  loadedApplicationProgress: true,
                });
              },
              error: (err) => {
                console.error(err);
              },
            }),
          );
        }),
      ),
    );

    const loadApplicationActions = rxMethod<void>(
      pipe(
        switchMap(() => {
          return getApplicationDetailsService.getApplicationActions(store.applicationId()).pipe(
            tapResponse({
              next: (res: GetActionListResponseDto) => {
                patchState(store, {
                  statusChangeActions: res.statusChangeActions,
                  otherActions: res.otherActions,
                });
              },
              error: (err) => {
                console.error(err);
              },
            }),
          );
        }),
      ),
    );

    const loadServiceEndpoints = rxMethod<void>(
      pipe(
        switchMap(() => {
          return serviceUrlsService.getServiceUrls().pipe(
            tapResponse({
              next: (res: GetServiceUrls200Response) => {
                patchState(store, {
                  preziusInputServiceBaseUrl: res.preziusInputServiceBaseUrl,
                  preziusRegisterServiceBaseUrl: res.preziusRegisterServiceBaseUrl,
                });
              },
              error: (err) => {
                console.error(err);
              },
            }),
          );
        }),
      ),
    );

    const submit = rxMethod<void>(
      pipe(
        switchMap(() => {
          return applicationStatusTransitionService.submitApplication(store.applicationId()).pipe(
            tapResponse({
              next: () => {
                loadApplicationDetails();
                loadApplicationProgress();
                loadApplicationActions();
              },
              error: (err) => {
                console.error(err);
              },
            }),
          );
        }),
      ),
    );

    const requestRevision = rxMethod<RequestRevisionRequest>(
      pipe(
        switchMap((request: RequestRevisionRequest) => {
          return applicationStatusTransitionService.requestRevision(store.applicationId(), request).pipe(
            tapResponse({
              next: () => {
                loadApplicationDetails();
                loadApplicationProgress();
                loadApplicationActions();
              },
              error: (err) => {
                console.error(err);
              },
            }),
          );
        }),
      ),
    );

    const acceptApplication = rxMethod<void>(
      pipe(
        switchMap(() => {
          return applicationStatusTransitionService.acceptApplication(store.applicationId()).pipe(
            tapResponse({
              next: () => {
                loadApplicationDetails();
                loadApplicationProgress();
                loadApplicationActions();
              },
              error: (err) => {
                console.error(err);
              },
            }),
          );
        }),
      ),
    );

    const completeCustomerActions = rxMethod<void>(
      pipe(
        switchMap(() => {
          return applicationStatusTransitionService.completeCustomerActions(store.applicationId()).pipe(
            tapResponse({
              next: () => {
                loadApplicationDetails();
                loadApplicationProgress();
                loadApplicationActions();
              },
              error: (err) => {
                console.error(err);
              },
            }),
          );
        }),
      ),
    );

    const submitForApproval = rxMethod<void>(
      pipe(
        switchMap(() => {
          return applicationStatusTransitionService.submitForApproval(store.applicationId()).pipe(
            tapResponse({
              next: () => {
                loadApplicationDetails();
                loadApplicationProgress();
                loadApplicationActions();
              },
              error: (err) => {
                console.error(err);
              },
            }),
          );
        }),
      ),
    );

    const approveApplication = rxMethod<ApproveApplicationRequestDto | void>(
      pipe(
        switchMap((attributes) => {
          return applicationStatusTransitionService.approveApplication(store.applicationId(), attributes || undefined).pipe(
            tapResponse({
              next: () => {
                loadApplicationDetails();
                loadApplicationProgress();
                loadApplicationActions();
              },
              error: (err) => {
                console.error(err);
              },
            }),
          );
        }),
      ),
    );

    const cancelApplication = rxMethod<CancelApplicationRequest>(
      pipe(
        switchMap((input: CancelApplicationRequest) => {
          return applicationStatusTransitionService.cancelApplication(store.applicationId(), input).pipe(
            tapResponse({
              next: () => {
                loadApplicationDetails();
                loadApplicationProgress();
                loadApplicationActions();
              },
              error: (err) => {
                console.error(err);
              },
            }),
          );
        }),
      ),
    );

    const deleteDraftApplication = rxMethod<void>(
      pipe(
        switchMap(() => {
          return deleteDraftApplicationService.deleteDraftApplication(store.applicationId()).pipe(
            tapResponse({
              next: () => {
                patchState(store, { deleted: true });
              },
              error: (err) => {
                console.error(err);
              },
            }),
          );
        }),
      ),
    );

    const loadRegistrationReference = rxMethod<string>(
      pipe(
        switchMap((registrationId: string) => {
          return getRegistrationReferenceService.getRegistrationReference(registrationId).pipe(
            tapResponse({
              next: (res: RegistrationReferenceDto) => {
                patchState(store, { registrationBusinessId: res.businessId });
              },
              error: (err) => {
                console.error(err);
              },
            }),
          );
        }),
      ),
    );

    const updateApplicationId = (applicationId: string) => patchState(store, { applicationId });

    const executeAction = (
      selectedDecision: StatusChangeActionItemDto.KeyEnum,
      documentsToReupload?: RejectedDocumentDto[],
      reason?: string,
      canceledReason?: string,
      attributes?: ApproveApplicationRequestDto,
    ) => {
      switch (selectedDecision) {
        case StatusChangeActionItemDto.KeyEnum.Submit:
          submit();
          break;
        case StatusChangeActionItemDto.KeyEnum.RequestRevision:
          requestRevision({ documentsToReupload: documentsToReupload || [], reason: reason || '' });
          break;
        case StatusChangeActionItemDto.KeyEnum.Accept:
          acceptApplication();
          break;
        case StatusChangeActionItemDto.KeyEnum.SubmitForApproval:
          submitForApproval();
          break;
        case StatusChangeActionItemDto.KeyEnum.CompleteCustomerActions:
          completeCustomerActions();
          break;
        case StatusChangeActionItemDto.KeyEnum.Approve:
          approveApplication(attributes);
          break;
        case StatusChangeActionItemDto.KeyEnum.Cancel:
          cancelApplication({ canceledReason: canceledReason || '' });
          break;
        default:
          break;
      }
    };

    return {
      loadApplicationDetails,
      loadApplicationProgress,
      loadApplicationActions,
      loadRegistrationReference,
      deleteDraftApplication,
      cancelApplication,
      approveApplication,
      acceptApplication,
      completeCustomerActions,
      submitForApproval,
      requestRevision,
      submit,
      updateApplicationId,
      executeAction,
      loadServiceEndpoints,
    };
  }),
);
