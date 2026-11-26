import { TestBed, fakeAsync, tick } from '@angular/core/testing';
import { ApplicationStartFormDialogStore, LoadingStatus } from './application-start-form-dialog-store';
import { AvailableMarkImageSourceRegistrationsService, RegistrationDetailType } from '../../../modules/openapi';
import { of, throwError, delay } from 'rxjs';

describe('ApplicationStartFormDialogStore', () => {
  let store: InstanceType<typeof ApplicationStartFormDialogStore>;
  let mockAvailableMarkImageSourceRegistrationsService: Partial<AvailableMarkImageSourceRegistrationsService>;

  beforeEach(() => {
    mockAvailableMarkImageSourceRegistrationsService = {
      getAvailableMarkImageSourceRegistrations: jest.fn().mockReturnValue(of({ registrations: [] })),
    };

    TestBed.configureTestingModule({
      providers: [
        ApplicationStartFormDialogStore,
        {
          provide: AvailableMarkImageSourceRegistrationsService,
          useValue: mockAvailableMarkImageSourceRegistrationsService,
        },
      ],
    });

    store = TestBed.inject(ApplicationStartFormDialogStore);
  });

  it('should create with initial state', () => {
    expect(store.availableRegistrations()).toEqual([]);
    expect(store.status()).toBe(LoadingStatus.INITIAL);
    expect(store.showMarkImageSourceSection()).toBe(false);
  });

  it('should transition to SUCCESS status and set registrations when API call succeeds', fakeAsync(() => {
    const mockRegistrations = [
      { id: 'reg1', businessId: 'BUS001', registrationDetailType: RegistrationDetailType.ResponsibilityMark },
      { id: 'reg2', businessId: 'BUS002', registrationDetailType: RegistrationDetailType.ResponsibilityMark },
    ];

    mockAvailableMarkImageSourceRegistrationsService.getAvailableMarkImageSourceRegistrations = jest.fn().mockReturnValue(of({ registrations: mockRegistrations }));

    store.loadAvailableRegistrations(RegistrationDetailType.IndividualMeltersLicence);
    tick();

    expect(store.status()).toBe(LoadingStatus.SUCCESS);
    expect(store.availableRegistrations()).toEqual(mockRegistrations);
    expect(store.showMarkImageSourceSection()).toBe(true);
  }));

  it('should set showMarkImageSourceSection to false when no registrations are returned', fakeAsync(() => {
    mockAvailableMarkImageSourceRegistrationsService.getAvailableMarkImageSourceRegistrations = jest.fn().mockReturnValue(of({ registrations: [] }));

    store.loadAvailableRegistrations(RegistrationDetailType.IndividualMeltersLicence);
    tick();

    expect(store.status()).toBe(LoadingStatus.SUCCESS);
    expect(store.availableRegistrations()).toEqual([]);
    expect(store.showMarkImageSourceSection()).toBe(false);
  }));

  it('should transition to ERROR status when API call fails', fakeAsync(() => {
    const consoleErrorSpy = jest.spyOn(console, 'error').mockImplementation();

    mockAvailableMarkImageSourceRegistrationsService.getAvailableMarkImageSourceRegistrations = jest.fn().mockReturnValue(throwError(() => new Error('API Error')));

    store.loadAvailableRegistrations(RegistrationDetailType.IndividualMeltersLicence);
    tick();

    expect(store.status()).toBe(LoadingStatus.ERROR);
    expect(store.availableRegistrations()).toEqual([]);
    expect(store.showMarkImageSourceSection()).toBe(false);
    expect(consoleErrorSpy).toHaveBeenCalled();
    consoleErrorSpy.mockRestore();
  }));

  it('should clear state on error', fakeAsync(() => {
    const mockRegistrations = [{ id: 'reg1', businessId: 'BUS001', registrationDetailType: RegistrationDetailType.ResponsibilityMark }];

    mockAvailableMarkImageSourceRegistrationsService.getAvailableMarkImageSourceRegistrations = jest.fn().mockReturnValue(of({ registrations: mockRegistrations }));

    store.loadAvailableRegistrations(RegistrationDetailType.IndividualMeltersLicence);
    tick();

    expect(store.availableRegistrations()).toEqual(mockRegistrations);

    mockAvailableMarkImageSourceRegistrationsService.getAvailableMarkImageSourceRegistrations = jest.fn().mockReturnValue(throwError(() => new Error('API Error')));

    jest.spyOn(console, 'error').mockImplementation();
    store.loadAvailableRegistrations(RegistrationDetailType.IndividualMeltersLicence);
    tick();

    expect(store.status()).toBe(LoadingStatus.ERROR);
    expect(store.availableRegistrations()).toEqual([]);
    expect(store.showMarkImageSourceSection()).toBe(false);
  }));

  it('should handle null registrations response', fakeAsync(() => {
    mockAvailableMarkImageSourceRegistrationsService.getAvailableMarkImageSourceRegistrations = jest.fn().mockReturnValue(of({ registrations: null as any }));

    store.loadAvailableRegistrations(RegistrationDetailType.IndividualMeltersLicence);
    tick();

    expect(store.status()).toBe(LoadingStatus.SUCCESS);
    expect(store.availableRegistrations()).toEqual([]);
    expect(store.showMarkImageSourceSection()).toBe(false);
  }));

  it('should allow retry after error by transitioning back to SUCCESS', fakeAsync(() => {
    const consoleErrorSpy = jest.spyOn(console, 'error').mockImplementation();

    mockAvailableMarkImageSourceRegistrationsService.getAvailableMarkImageSourceRegistrations = jest.fn().mockReturnValue(throwError(() => new Error('API Error')));

    store.loadAvailableRegistrations(RegistrationDetailType.IndividualMeltersLicence);
    tick();

    expect(store.status()).toBe(LoadingStatus.ERROR);

    const mockRegistrations = [{ id: 'reg1', businessId: 'BUS001', registrationDetailType: RegistrationDetailType.ResponsibilityMark }];
    mockAvailableMarkImageSourceRegistrationsService.getAvailableMarkImageSourceRegistrations = jest.fn().mockReturnValue(of({ registrations: mockRegistrations }));

    store.loadAvailableRegistrations(RegistrationDetailType.IndividualMeltersLicence);
    tick();

    expect(store.status()).toBe(LoadingStatus.SUCCESS);
    expect(store.availableRegistrations()).toEqual(mockRegistrations);
    consoleErrorSpy.mockRestore();
  }));

  it('should transition through LOADING state', fakeAsync(() => {
    mockAvailableMarkImageSourceRegistrationsService.getAvailableMarkImageSourceRegistrations = jest.fn().mockReturnValue(of({ registrations: [] }).pipe(delay(10)));

    expect(store.status()).toBe(LoadingStatus.INITIAL);

    store.loadAvailableRegistrations(RegistrationDetailType.IndividualMeltersLicence);

    expect(store.status()).toBe(LoadingStatus.LOADING);

    tick(10);

    expect(store.status()).toBe(LoadingStatus.SUCCESS);
  }));

  it('should set status to SUCCESS and showMarkImageSourceSection to false when setReady is called', () => {
    store.setReady();

    expect(store.status()).toBe(LoadingStatus.SUCCESS);
    expect(store.showMarkImageSourceSection()).toBe(false);
  });
});
