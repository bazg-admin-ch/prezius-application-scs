import { TestBed } from '@angular/core/testing';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideHttpClient } from '@angular/common/http';
import { signal } from '@angular/core';
import { DraftDetailsStore, LoadingStatus } from './draft-details-store';
import { DetailStore } from '../../detail-store';
import { MarkImageSource, RegistrationDetailType, UpdateApplicationDraftDetailsRequest } from '../../../../modules/openapi';

describe('DraftDetailsStore', () => {
  let store: InstanceType<typeof DraftDetailsStore>;
  let httpMock: HttpTestingController;
  const mockDetailStore = {
    applicationId: signal('app-4312'),
    loadApplicationDetails: jest.fn(),
  };

  const updateRequest: UpdateApplicationDraftDetailsRequest = {
    businessActivity: 'Gold refining',
    markImageSourceType: MarkImageSource.Upload as any,
  };

  beforeEach(() => {
    mockDetailStore.loadApplicationDetails.mockClear();

    TestBed.configureTestingModule({
      providers: [DraftDetailsStore, { provide: DetailStore, useValue: mockDetailStore }, provideHttpClient(), provideHttpClientTesting()],
    });

    store = TestBed.inject(DraftDetailsStore);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('should be created with idle updateDraftDetailsStatus and INITIAL loadingStatus', () => {
    expect(store.updateDraftDetailsStatus()).toBe('idle');
    expect(store.loadingStatus()).toBe(LoadingStatus.INITIAL);
    expect(store.availableRegistrations()).toEqual([]);
  });

  describe('updateDraftDetails', () => {
    it('should set status to loading then success and call loadApplicationDetails when updateDraftDetails succeeds', () => {
      store.updateDraftDetails(updateRequest);

      expect(store.updateDraftDetailsStatus()).toBe('loading');

      const req = httpMock.expectOne('http://localhost:8097/prezius-application/ui-api/applications/app-4312/application-details');
      expect(req.request.method).toBe('PUT');
      expect(req.request.body).toEqual(updateRequest);

      req.flush(null);

      expect(store.updateDraftDetailsStatus()).toBe('success');
      expect(mockDetailStore.loadApplicationDetails).toHaveBeenCalledTimes(1);
    });

    it('should set status to loading then error when updateDraftDetails fails', () => {
      store.updateDraftDetails(updateRequest);

      expect(store.updateDraftDetailsStatus()).toBe('loading');

      const req = httpMock.expectOne('http://localhost:8097/prezius-application/ui-api/applications/app-4312/application-details');
      req.flush('Server error', { status: 500, statusText: 'Internal Server Error' });

      expect(store.updateDraftDetailsStatus()).toBe('error');
      expect(mockDetailStore.loadApplicationDetails).not.toHaveBeenCalled();
    });

    it('should reset status to idle when resetUpdateDraftDetailsStatus is called', () => {
      store.updateDraftDetails(updateRequest);
      const req = httpMock.expectOne('http://localhost:8097/prezius-application/ui-api/applications/app-4312/application-details');
      req.flush(null);
      expect(store.updateDraftDetailsStatus()).toBe('success');

      store.resetUpdateDraftDetailsStatus();

      expect(store.updateDraftDetailsStatus()).toBe('idle');
    });

    it('should use the applicationId from DetailStore when calling the update endpoint', () => {
      mockDetailStore.applicationId.set('different-id');
      store.updateDraftDetails(updateRequest);

      const req = httpMock.expectOne('http://localhost:8097/prezius-application/ui-api/applications/different-id/application-details');
      expect(req.request.method).toBe('PUT');
      req.flush(null);
    });
  });

  describe('loadAvailableRegistrations', () => {
    it('should set loadingStatus to LOADING then SUCCESS and populate availableRegistrations on success', () => {
      const mockRegistrations = [{ id: 'reg-1', businessId: 'BID-001', registrationDetailType: RegistrationDetailType.IndividualMeltersLicence }];

      store.loadAvailableRegistrations(RegistrationDetailType.IndividualMeltersLicence);

      expect(store.loadingStatus()).toBe(LoadingStatus.LOADING);

      const req = httpMock.expectOne(
        (r) =>
          r.url.includes('/ui-api/available-mark-image-source-registrations') &&
          r.params.get('applicationRegistrationDetailType') === RegistrationDetailType.IndividualMeltersLicence,
      );
      expect(req.request.method).toBe('GET');
      req.flush({ registrations: mockRegistrations });

      expect(store.loadingStatus()).toBe(LoadingStatus.SUCCESS);
      expect(store.availableRegistrations()).toEqual(mockRegistrations);
    });

    it('should set loadingStatus to ERROR and clear availableRegistrations on failure', () => {
      store.loadAvailableRegistrations(RegistrationDetailType.IndividualMeltersLicence);

      const req = httpMock.expectOne((r) => r.url.includes('/ui-api/available-mark-image-source-registrations'));
      req.flush('Server error', { status: 500, statusText: 'Internal Server Error' });

      expect(store.loadingStatus()).toBe(LoadingStatus.ERROR);
      expect(store.availableRegistrations()).toEqual([]);
    });
  });

  describe('setReady', () => {
    it('should set loadingStatus to SUCCESS', () => {
      store.setReady();

      expect(store.loadingStatus()).toBe(LoadingStatus.SUCCESS);
    });
  });
});
