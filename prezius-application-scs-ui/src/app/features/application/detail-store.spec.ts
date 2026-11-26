import { TestBed } from '@angular/core/testing';
import { DetailStore } from './detail-store';
import {
  ApplicationDetailsDto,
  ApplicationStatus,
  ApplicationType,
  CancelApplicationRequest,
  GetActionListResponseDto,
  GetApplicationDetailsService,
  GetApplicationProgressDto,
  GetRegistrationReferenceService,
  OtherActionItemDto,
  ProgressBannerDto,
  ProgressStepDto,
  RegistrationDetailType,
  RequestRevisionRequest,
  StatusChangeActionItemDto,
} from '../../modules/openapi';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideMockStore } from '@ngrx/store/testing';

describe('DetailStore', () => {
  let store: InstanceType<typeof DetailStore>;
  let httpMock: HttpTestingController;

  const applicationDetails: ApplicationDetailsDto = {
    applicationType: ApplicationType.NewRegistration,
    status: ApplicationStatus.Draft,
    submittedAt: '2025-11-27',
    registrationDetailType: RegistrationDetailType.AssayersMark,
    requiredDocuments: [],
    businessPartner: {
      id: '123',
      name: 'fritz',
      email: 'fritz@mail.ch',
      phoneNumber: '123456789',
      addressStreet: '12',
      addressCountry: 'CH',
      zipCode: '3000',
      city: 'Bern',
    },
    businessId: '251127-PMAP-00-123456',
  };

  const applicationProgress: GetApplicationProgressDto = {
    applicationType: ApplicationType.NewRegistration,
    banner: {
      applicationStatus: ApplicationStatus.Draft,
      state: ProgressBannerDto.StateEnum.ReadyForUserAction,
      comment: 'some comment',
    },
    steps: [
      {
        labelKey: 'step.1',
        stepState: ProgressStepDto.StepStateEnum.Completed,
        changedAt: '2025-11-27T10:00:00Z',
      },
      {
        labelKey: 'step.2',
        stepState: ProgressStepDto.StepStateEnum.Active,
        changedAt: '2025-11-27T12:00:00Z',
      },
    ],
  };

  const applicationActions: GetActionListResponseDto = {
    statusChangeActions: [
      {
        key: StatusChangeActionItemDto.KeyEnum.Submit,
        targetStatus: ApplicationStatus.Submitted,
        enabled: true,
      },
      {
        key: StatusChangeActionItemDto.KeyEnum.Cancel,
        targetStatus: ApplicationStatus.Cancelled,
        enabled: true,
      },
    ],
    otherActions: [
      {
        key: OtherActionItemDto.KeyEnum.EditDocuments,
      },
    ],
  };

  const initialState = {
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
  };

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [],
      providers: [GetApplicationDetailsService, GetRegistrationReferenceService, provideHttpClient(), provideMockStore({}), provideHttpClientTesting()],
    });

    store = TestBed.inject(DetailStore);
    httpMock = TestBed.inject(HttpTestingController);
  });

  it('should be created with initial state', () => {
    expect(store.loadedApplicationDetails()).toBe(false);
    expect(store.loadedApplicationProgress()).toBe(false);

    const initialDetails = store.applicationDetails();
    expect(initialDetails.status).toBe(ApplicationStatus.Draft);
    expect(initialDetails.submittedAt).toBe('');
    expect(initialDetails.registrationDetailType).toBe(RegistrationDetailType.AssayersMark);
    expect(initialDetails.requiredDocuments).toEqual([]);
    expect(initialDetails.businessPartner).toEqual({
      id: '',
      name: '',
      email: '',
      phoneNumber: '',
      addressStreet: '',
      zipCode: '',
      city: '',
    });
    expect(initialDetails.businessId).toBe('');
    expect(store.progressBanner()).toBeNull();
    expect(store.progressSteps()).toEqual([]);
    expect(store.statusChangeActions()).toEqual([]);
    expect(store.otherActions()).toEqual([]);
    expect(store.deleted()).toBe(false);
    expect(store.applicationId()).toBe('');
  });

  it('should call (GET) endpoint and update state when loadApplicationProgress is called', () => {
    store.updateApplicationId('4312');
    store.loadApplicationProgress();

    const req = httpMock.match('http://localhost:8097/prezius-application/ui-api/applications/4312/progress');
    expect(req.length).toBe(1);

    req[0].flush(applicationProgress);

    expect(store.progressBanner()).toEqual(applicationProgress.banner);
    expect(store.progressSteps()).toEqual(applicationProgress.steps);
    expect(store.loadedApplicationProgress()).toBeTruthy();
  });

  it('should not change progress state when loadApplicationProgress service errors', () => {
    store.updateApplicationId('4312');
    store.loadApplicationProgress();

    const req = httpMock.match('http://localhost:8097/prezius-application/ui-api/applications/4312/progress');
    expect(req.length).toBe(1);

    req[0].flush('error', { status: 500, statusText: 'Server Error' });

    expect(store.progressBanner()).toBeNull();
    expect(store.progressSteps()).toEqual([]);
    expect(store.loadedApplicationProgress()).toBeFalsy();
  });

  it('should call (GET) endpoint and update state when loadServiceEndpoints is called', () => {
    store.loadServiceEndpoints();

    const inputServiceUrl = 'http://localhost:8097/prezius-input';
    const registerServiceUrl = 'http://localhost:4201/prezius-register';

    const req = httpMock.match('http://localhost:8097/prezius-application/ui-api/service-urls');
    expect(req.length).toBe(1);

    req[0].flush({
      preziusInputServiceBaseUrl: inputServiceUrl,
      preziusRegisterServiceBaseUrl: registerServiceUrl,
    });

    expect(store.preziusInputServiceBaseUrl()).toEqual(inputServiceUrl);
    expect(store.preziusRegisterServiceBaseUrl()).toEqual(registerServiceUrl);
    expect(store.loadServiceEndpoints()).toBeTruthy();
  });

  it('should call (GET) endpoint and update state when loadApplicationDetails is called', () => {
    store.updateApplicationId('4312');
    store.loadApplicationDetails();

    const req = httpMock.match('http://localhost:8097/prezius-application/ui-api/applications/4312');
    expect(req.length).toBe(1);

    req[0].flush(applicationDetails);

    expect(store.applicationDetails()).toEqual(applicationDetails);
    expect(store.loadedApplicationDetails()).toBeTruthy();
  });

  it('should not change applicationDetails state when loadApplicationDetails service errors', () => {
    store.updateApplicationId('4312');
    store.loadApplicationDetails();

    const req = httpMock.match('http://localhost:8097/prezius-application/ui-api/applications/4312');
    expect(req.length).toBe(1);

    req[0].flush('error', { status: 500, statusText: 'Server Error' });

    expect(store.applicationDetails()).toEqual(initialState.applicationDetails);
    expect(store.loadedApplicationDetails()).toBeFalsy();
  });

  it('should call (GET) endpoint and update state when loadApplicationActions is called', () => {
    store.updateApplicationId('4312');
    store.loadApplicationActions();

    const req = httpMock.match('http://localhost:8097/prezius-application/ui-api/applications/4312/actions');
    expect(req.length).toBe(1);

    req[0].flush(applicationActions);

    expect(store.statusChangeActions()).toEqual(applicationActions.statusChangeActions);
    expect(store.otherActions()).toEqual(applicationActions.otherActions);
  });

  it('should not change actions state when loadApplicationActions service errors', () => {
    store.updateApplicationId('4312');
    store.loadApplicationActions();

    const req = httpMock.match('http://localhost:8097/prezius-application/ui-api/applications/4312/actions');
    expect(req.length).toBe(1);

    req[0].flush('error', { status: 500, statusText: 'Server Error' });

    expect(store.statusChangeActions()).toEqual([]);
    expect(store.otherActions()).toEqual([]);
  });

  it('should call (PUT) submit endpoint and reload application data when submit is called', () => {
    store.updateApplicationId('4312');
    store.submit();

    const submitReq = httpMock.match('http://localhost:8097/prezius-application/ui-api/applications/4312/status/submitted');
    expect(submitReq.length).toBe(1);
    expect(submitReq[0].request.method).toBe('PUT');

    submitReq[0].flush({});

    const detailsReq = httpMock.match('http://localhost:8097/prezius-application/ui-api/applications/4312');
    expect(detailsReq.length).toBe(1);
    detailsReq[0].flush(applicationDetails);

    const progressReq = httpMock.match('http://localhost:8097/prezius-application/ui-api/applications/4312/progress');
    expect(progressReq.length).toBe(1);
    progressReq[0].flush(applicationProgress);

    const actionsReq = httpMock.match('http://localhost:8097/prezius-application/ui-api/applications/4312/actions');
    expect(actionsReq.length).toBe(1);
    actionsReq[0].flush(applicationActions);
  });

  it('should call (POST) requestRevision endpoint and reload application data when requestRevision is called', () => {
    const requestRevisionPayload: RequestRevisionRequest = {
      reason: 'Documents need to be updated',
      documentsToReupload: [
        { documentId: 'doc1', fileNames: ['file1.pdf'] },
        { documentId: 'doc2', fileNames: ['file2.pdf'] },
      ],
    };

    store.updateApplicationId('4312');
    store.requestRevision(requestRevisionPayload);

    const revisionReq = httpMock.match('http://localhost:8097/prezius-application/ui-api/applications/4312/transitions/request-revision');
    expect(revisionReq.length).toBe(1);
    expect(revisionReq[0].request.method).toBe('POST');
    expect(revisionReq[0].request.body).toEqual(requestRevisionPayload);

    revisionReq[0].flush({});

    const detailsReq = httpMock.match('http://localhost:8097/prezius-application/ui-api/applications/4312');
    expect(detailsReq.length).toBe(1);
    detailsReq[0].flush(applicationDetails);

    const progressReq = httpMock.match('http://localhost:8097/prezius-application/ui-api/applications/4312/progress');
    expect(progressReq.length).toBe(1);
    progressReq[0].flush(applicationProgress);

    const actionsReq = httpMock.match('http://localhost:8097/prezius-application/ui-api/applications/4312/actions');
    expect(actionsReq.length).toBe(1);
    actionsReq[0].flush(applicationActions);
  });

  it('should call (POST) accept endpoint and reload application data when acceptApplication is called', () => {
    store.updateApplicationId('4312');
    store.acceptApplication();

    const awaitReq = httpMock.match('http://localhost:8097/prezius-application/ui-api/applications/4312/transitions/accept');
    expect(awaitReq.length).toBe(1);
    expect(awaitReq[0].request.method).toBe('POST');

    awaitReq[0].flush({});

    const detailsReq = httpMock.match('http://localhost:8097/prezius-application/ui-api/applications/4312');
    expect(detailsReq.length).toBe(1);
    detailsReq[0].flush(applicationDetails);

    const progressReq = httpMock.match('http://localhost:8097/prezius-application/ui-api/applications/4312/progress');
    expect(progressReq.length).toBe(1);
    progressReq[0].flush(applicationProgress);

    const actionsReq = httpMock.match('http://localhost:8097/prezius-application/ui-api/applications/4312/actions');
    expect(actionsReq.length).toBe(1);
    actionsReq[0].flush(applicationActions);
  });

  it('should call (POST) completeCustomerActions endpoint and reload application data when completeCustomerActions is called', () => {
    store.updateApplicationId('4312');
    store.completeCustomerActions();

    const readyReq = httpMock.match('http://localhost:8097/prezius-application/ui-api/applications/4312/transitions/complete-customer-actions');
    expect(readyReq.length).toBe(1);
    expect(readyReq[0].request.method).toBe('POST');

    readyReq[0].flush({});

    const detailsReq = httpMock.match('http://localhost:8097/prezius-application/ui-api/applications/4312');
    expect(detailsReq.length).toBe(1);
    detailsReq[0].flush(applicationDetails);

    const progressReq = httpMock.match('http://localhost:8097/prezius-application/ui-api/applications/4312/progress');
    expect(progressReq.length).toBe(1);
    progressReq[0].flush(applicationProgress);

    const actionsReq = httpMock.match('http://localhost:8097/prezius-application/ui-api/applications/4312/actions');
    expect(actionsReq.length).toBe(1);
    actionsReq[0].flush(applicationActions);
  });

  it('should call (POST) submit-for-approval endpoint and reload application data when submitForApproval is called', () => {
    store.updateApplicationId('4312');
    store.submitForApproval();

    const readyReq = httpMock.match('http://localhost:8097/prezius-application/ui-api/applications/4312/transitions/submit-for-approval');
    expect(readyReq.length).toBe(1);
    expect(readyReq[0].request.method).toBe('POST');

    readyReq[0].flush({});

    const detailsReq = httpMock.match('http://localhost:8097/prezius-application/ui-api/applications/4312');
    expect(detailsReq.length).toBe(1);
    detailsReq[0].flush(applicationDetails);

    const progressReq = httpMock.match('http://localhost:8097/prezius-application/ui-api/applications/4312/progress');
    expect(progressReq.length).toBe(1);
    progressReq[0].flush(applicationProgress);

    const actionsReq = httpMock.match('http://localhost:8097/prezius-application/ui-api/applications/4312/actions');
    expect(actionsReq.length).toBe(1);
    actionsReq[0].flush(applicationActions);
  });

  it('should call (POST) approveApplication endpoint and reload application data when approveApplication is called', () => {
    store.updateApplicationId('4312');
    store.approveApplication();

    const approveReq = httpMock.match('http://localhost:8097/prezius-application/ui-api/applications/4312/transitions/approve');
    expect(approveReq.length).toBe(1);
    expect(approveReq[0].request.method).toBe('POST');

    approveReq[0].flush({});

    const detailsReq = httpMock.match('http://localhost:8097/prezius-application/ui-api/applications/4312');
    expect(detailsReq.length).toBe(1);
    detailsReq[0].flush(applicationDetails);

    const progressReq = httpMock.match('http://localhost:8097/prezius-application/ui-api/applications/4312/progress');
    expect(progressReq.length).toBe(1);
    progressReq[0].flush(applicationProgress);

    const actionsReq = httpMock.match('http://localhost:8097/prezius-application/ui-api/applications/4312/actions');
    expect(actionsReq.length).toBe(1);
    actionsReq[0].flush(applicationActions);
  });

  it('should serialize mark attributes only for the approval action', () => {
    store.updateApplicationId('4312');
    const attributes = { charactersCombination: 'AB', numbersCombination: '0012', markDescriptorIds: ['d1', 'd2'], markFrameIds: ['f1'] };
    store.executeAction(StatusChangeActionItemDto.KeyEnum.Approve, [], '', '', attributes);
    const request = httpMock.expectOne('http://localhost:8097/prezius-application/ui-api/applications/4312/transitions/approve');
    expect(request.request.body).toEqual(attributes);
    request.flush(null, { status: 500, statusText: 'Error' });
    store.executeAction(StatusChangeActionItemDto.KeyEnum.Cancel, [], 'reason', 'reason', attributes);
    const canceled = httpMock.expectOne('http://localhost:8097/prezius-application/ui-api/applications/4312/transitions/cancel');
    expect(canceled.request.body).toEqual({ canceledReason: 'reason' });
    canceled.flush(null, { status: 500, statusText: 'Error' });
  });

  it('should call (POST) cancelApplication endpoint and reload application data when cancelApplication is called', () => {
    const cancelPayload: CancelApplicationRequest = {
      canceledReason: 'Customer requested cancellation',
    };

    store.updateApplicationId('4312');
    store.cancelApplication(cancelPayload);

    const cancelReq = httpMock.match('http://localhost:8097/prezius-application/ui-api/applications/4312/transitions/cancel');
    expect(cancelReq.length).toBe(1);
    expect(cancelReq[0].request.method).toBe('POST');
    expect(cancelReq[0].request.body).toEqual(cancelPayload);

    cancelReq[0].flush({});

    const detailsReq = httpMock.match('http://localhost:8097/prezius-application/ui-api/applications/4312');
    expect(detailsReq.length).toBe(1);
    detailsReq[0].flush(applicationDetails);

    const progressReq = httpMock.match('http://localhost:8097/prezius-application/ui-api/applications/4312/progress');
    expect(progressReq.length).toBe(1);
    progressReq[0].flush(applicationProgress);

    const actionsReq = httpMock.match('http://localhost:8097/prezius-application/ui-api/applications/4312/actions');
    expect(actionsReq.length).toBe(1);
    actionsReq[0].flush(applicationActions);
  });

  it('should call (DELETE) deleteDraftApplication endpoint and set deleted to true when deleteDraftApplication is called', () => {
    expect(store.deleted()).toBe(false);

    store.updateApplicationId('4312');
    store.deleteDraftApplication();

    const deleteReq = httpMock.match('http://localhost:8097/prezius-application/ui-api/applications/4312');
    expect(deleteReq.length).toBe(1);
    expect(deleteReq[0].request.method).toBe('DELETE');

    deleteReq[0].flush({});

    expect(store.deleted()).toBe(true);
  });

  describe('executeAction', () => {
    beforeEach(() => {
      store.updateApplicationId('4312');
    });

    it('should call submit when action is Submit', () => {
      store.executeAction(StatusChangeActionItemDto.KeyEnum.Submit);

      const submitReq = httpMock.expectOne('http://localhost:8097/prezius-application/ui-api/applications/4312/status/submitted');
      expect(submitReq.request.method).toBe('PUT');
      submitReq.flush({});

      // Verify reload calls
      const detailsReq = httpMock.expectOne('http://localhost:8097/prezius-application/ui-api/applications/4312');
      detailsReq.flush(applicationDetails);

      const progressReq = httpMock.expectOne('http://localhost:8097/prezius-application/ui-api/applications/4312/progress');
      progressReq.flush(applicationProgress);

      const actionsReq = httpMock.expectOne('http://localhost:8097/prezius-application/ui-api/applications/4312/actions');
      actionsReq.flush(applicationActions);
    });

    it('should call requestRevision with correct parameters when action is RequestRevision', () => {
      const documentsToReupload = [
        { documentId: 'doc1', fileNames: ['file1.pdf'] },
        { documentId: 'doc2', fileNames: ['file2.pdf'] },
      ];
      const reason = 'Documents need update';

      store.executeAction(StatusChangeActionItemDto.KeyEnum.RequestRevision, documentsToReupload, reason);

      const revisionReq = httpMock.expectOne('http://localhost:8097/prezius-application/ui-api/applications/4312/transitions/request-revision');
      expect(revisionReq.request.method).toBe('POST');
      expect(revisionReq.request.body).toEqual({
        documentsToReupload: documentsToReupload,
        reason: reason,
      });
      revisionReq.flush({});

      // Verify reload calls
      const detailsReq = httpMock.expectOne('http://localhost:8097/prezius-application/ui-api/applications/4312');
      detailsReq.flush(applicationDetails);

      const progressReq = httpMock.expectOne('http://localhost:8097/prezius-application/ui-api/applications/4312/progress');
      progressReq.flush(applicationProgress);

      const actionsReq = httpMock.expectOne('http://localhost:8097/prezius-application/ui-api/applications/4312/actions');
      actionsReq.flush(applicationActions);
    });

    it('should call requestRevision with empty arrays when parameters are undefined', () => {
      store.executeAction(StatusChangeActionItemDto.KeyEnum.RequestRevision);

      const revisionReq = httpMock.expectOne('http://localhost:8097/prezius-application/ui-api/applications/4312/transitions/request-revision');
      expect(revisionReq.request.method).toBe('POST');
      expect(revisionReq.request.body).toEqual({
        documentsToReupload: [],
        reason: '',
      });
      revisionReq.flush({});

      // Verify reload calls
      httpMock.expectOne('http://localhost:8097/prezius-application/ui-api/applications/4312').flush(applicationDetails);
      httpMock.expectOne('http://localhost:8097/prezius-application/ui-api/applications/4312/progress').flush(applicationProgress);
      httpMock.expectOne('http://localhost:8097/prezius-application/ui-api/applications/4312/actions').flush(applicationActions);
    });

    it('should call acceptApplication when action is Accept', () => {
      store.executeAction(StatusChangeActionItemDto.KeyEnum.Accept);

      const awaitReq = httpMock.expectOne('http://localhost:8097/prezius-application/ui-api/applications/4312/transitions/accept');
      expect(awaitReq.request.method).toBe('POST');
      awaitReq.flush({});

      // Verify reload calls
      httpMock.expectOne('http://localhost:8097/prezius-application/ui-api/applications/4312').flush(applicationDetails);
      httpMock.expectOne('http://localhost:8097/prezius-application/ui-api/applications/4312/progress').flush(applicationProgress);
      httpMock.expectOne('http://localhost:8097/prezius-application/ui-api/applications/4312/actions').flush(applicationActions);
    });

    it('should call submitForApproval when action is SubmitForApproval', () => {
      store.executeAction(StatusChangeActionItemDto.KeyEnum.SubmitForApproval);

      const readyReq = httpMock.expectOne('http://localhost:8097/prezius-application/ui-api/applications/4312/transitions/submit-for-approval');
      expect(readyReq.request.method).toBe('POST');
      readyReq.flush({});

      // Verify reload calls
      httpMock.expectOne('http://localhost:8097/prezius-application/ui-api/applications/4312').flush(applicationDetails);
      httpMock.expectOne('http://localhost:8097/prezius-application/ui-api/applications/4312/progress').flush(applicationProgress);
      httpMock.expectOne('http://localhost:8097/prezius-application/ui-api/applications/4312/actions').flush(applicationActions);
    });

    it('should call completeCustomerActions when action is CompleteCustomerActions', () => {
      store.executeAction(StatusChangeActionItemDto.KeyEnum.CompleteCustomerActions);

      const req = httpMock.expectOne('http://localhost:8097/prezius-application/ui-api/applications/4312/transitions/complete-customer-actions');
      expect(req.request.method).toBe('POST');
      req.flush({});

      // Verify reload calls
      httpMock.expectOne('http://localhost:8097/prezius-application/ui-api/applications/4312').flush(applicationDetails);
      httpMock.expectOne('http://localhost:8097/prezius-application/ui-api/applications/4312/progress').flush(applicationProgress);
      httpMock.expectOne('http://localhost:8097/prezius-application/ui-api/applications/4312/actions').flush(applicationActions);
    });

    it('should call approveApplication when action is Approve', () => {
      store.executeAction(StatusChangeActionItemDto.KeyEnum.Approve);

      const approveReq = httpMock.expectOne('http://localhost:8097/prezius-application/ui-api/applications/4312/transitions/approve');
      expect(approveReq.request.method).toBe('POST');
      approveReq.flush({});

      // Verify reload calls
      httpMock.expectOne('http://localhost:8097/prezius-application/ui-api/applications/4312').flush(applicationDetails);
      httpMock.expectOne('http://localhost:8097/prezius-application/ui-api/applications/4312/progress').flush(applicationProgress);
      httpMock.expectOne('http://localhost:8097/prezius-application/ui-api/applications/4312/actions').flush(applicationActions);
    });

    it('should call cancelApplication with correct reason when action is Cancel', () => {
      const canceledReason = 'Customer requested cancellation';

      store.executeAction(StatusChangeActionItemDto.KeyEnum.Cancel, undefined, undefined, canceledReason);

      const cancelReq = httpMock.expectOne('http://localhost:8097/prezius-application/ui-api/applications/4312/transitions/cancel');
      expect(cancelReq.request.method).toBe('POST');
      expect(cancelReq.request.body).toEqual({
        canceledReason: canceledReason,
      });
      cancelReq.flush({});

      // Verify reload calls
      httpMock.expectOne('http://localhost:8097/prezius-application/ui-api/applications/4312').flush(applicationDetails);
      httpMock.expectOne('http://localhost:8097/prezius-application/ui-api/applications/4312/progress').flush(applicationProgress);
      httpMock.expectOne('http://localhost:8097/prezius-application/ui-api/applications/4312/actions').flush(applicationActions);
    });

    it('should call cancelApplication with empty string when canceledReason is undefined', () => {
      store.executeAction(StatusChangeActionItemDto.KeyEnum.Cancel);

      const cancelReq = httpMock.expectOne('http://localhost:8097/prezius-application/ui-api/applications/4312/transitions/cancel');
      expect(cancelReq.request.method).toBe('POST');
      expect(cancelReq.request.body).toEqual({
        canceledReason: '',
      });
      cancelReq.flush({});

      // Verify reload calls
      httpMock.expectOne('http://localhost:8097/prezius-application/ui-api/applications/4312').flush(applicationDetails);
      httpMock.expectOne('http://localhost:8097/prezius-application/ui-api/applications/4312/progress').flush(applicationProgress);
      httpMock.expectOne('http://localhost:8097/prezius-application/ui-api/applications/4312/actions').flush(applicationActions);
    });

    it('should do nothing when action is not recognized (default case)', () => {
      store.executeAction('UNKNOWN_ACTION' as any);

      // Verify no HTTP requests were made
      httpMock.expectNone('http://localhost:8097/prezius-application/ui-api/applications/4312/status/submitted');
      httpMock.expectNone('http://localhost:8097/prezius-application/ui-api/applications/4312/transitions/request-revision');
      httpMock.expectNone('http://localhost:8097/prezius-application/ui-api/applications/4312/status/awaiting-customer-action');
      httpMock.expectNone('http://localhost:8097/prezius-application/ui-api/applications/4312/transitions/complete-customer-actions');
      httpMock.expectNone('http://localhost:8097/prezius-application/ui-api/applications/4312/transitions/submit-for-approval');
      httpMock.expectNone('http://localhost:8097/prezius-application/ui-api/applications/4312/status/approved');
      httpMock.expectNone('http://localhost:8097/prezius-application/ui-api/applications/4312/transitions/cancel');
    });
  });

  describe('loadRegistrationReference', () => {
    const registrationId = 'aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee';
    const registrationReferenceUrl = `http://localhost:8097/prezius-application/ui-api/registration-references/${registrationId}`;

    it('should update registrationBusinessId when loadRegistrationReference succeeds', () => {
      store.loadRegistrationReference(registrationId);

      const req = httpMock.expectOne(registrationReferenceUrl);
      expect(req.request.method).toBe('GET');

      req.flush({ id: registrationId, businessId: '260101-PREG-00-999999' });

      expect(store.registrationBusinessId()).toBe('260101-PREG-00-999999');
    });

    it('should not update registrationBusinessId when loadRegistrationReference fails', () => {
      const consoleErrorSpy = jest.spyOn(console, 'error').mockImplementation();

      store.loadRegistrationReference(registrationId);

      const req = httpMock.expectOne(registrationReferenceUrl);
      req.flush('error', { status: 500, statusText: 'Server Error' });

      expect(store.registrationBusinessId()).toBe('');
      consoleErrorSpy.mockRestore();
    });
  });

  describe('loadApplicationDetails with subjectRegistrationId', () => {
    const registrationId = 'bbbbbbbb-cccc-dddd-eeee-ffffffffffff';
    const registrationReferenceUrl = `http://localhost:8097/prezius-application/ui-api/registration-references/${registrationId}`;

    it('should call loadRegistrationReference when applicationDetails contains a subjectRegistrationId', () => {
      const detailsWithRegistration: ApplicationDetailsDto = {
        ...applicationDetails,
        subjectRegistrationId: registrationId,
      };

      store.updateApplicationId('4312');
      store.loadApplicationDetails();

      const detailsReq = httpMock.expectOne('http://localhost:8097/prezius-application/ui-api/applications/4312');
      detailsReq.flush(detailsWithRegistration);

      const registrationReq = httpMock.expectOne(registrationReferenceUrl);
      registrationReq.flush({ id: registrationId, businessId: '260101-PREG-00-999999' });

      expect(store.registrationBusinessId()).toBe('260101-PREG-00-999999');
    });

    it('should not call loadRegistrationReference when applicationDetails has no subjectRegistrationId', () => {
      store.updateApplicationId('4312');
      store.loadApplicationDetails();

      const detailsReq = httpMock.expectOne('http://localhost:8097/prezius-application/ui-api/applications/4312');
      detailsReq.flush(applicationDetails);

      httpMock.expectNone(registrationReferenceUrl);
      expect(store.registrationBusinessId()).toBe('');
    });
  });
});
