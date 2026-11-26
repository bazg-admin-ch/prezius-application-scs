import { ComponentFixture, TestBed } from '@angular/core/testing';
import { NO_ERRORS_SCHEMA, signal } from '@angular/core';
import { DialogRef } from '@angular/cdk/dialog';
import { TranslateModule } from '@ngx-translate/core';
import { DraftDetailsDialogComponent } from './draft-details-dialog.component';
import { DetailStore } from '../../detail-store';
import { DraftDetailsStore, LoadingStatus } from './draft-details-store';
import { ApplicationDetailsDto, ApplicationStatus, ApplicationType, BusinessActivityType, MarkImageSource, RegistrationDetailType } from '../../../../modules/openapi';
import { createFakeDialogRef } from '../../../../shared/test/service-mocks';

describe('DraftDetailsDialogComponent', () => {
  let component: DraftDetailsDialogComponent;
  let fixture: ComponentFixture<DraftDetailsDialogComponent>;
  let dialogRef: ReturnType<typeof createFakeDialogRef>;

  const mockDraftDetailsStore = {
    updateDraftDetailsStatus: signal<'idle' | 'loading' | 'success' | 'error'>('idle'),
    loadingStatus: signal<LoadingStatus>(LoadingStatus.SUCCESS),
    availableRegistrations: signal<{ id: string; businessId?: string; registrationDetailType: RegistrationDetailType }[]>([]),
    updateDraftDetails: jest.fn(),
    resetUpdateDraftDetailsStatus: jest.fn(),
    setReady: jest.fn(),
    loadAvailableRegistrations: jest.fn(),
  };

  const mockDetailStore = {
    applicationDetails: signal<ApplicationDetailsDto>({
      applicationType: ApplicationType.NewRegistration,
      status: ApplicationStatus.Draft,
      submittedAt: '',
      registrationDetailType: RegistrationDetailType.AssayersMark,
      requiredDocuments: [],
      businessActivity: 'Gold refining',
      markImageSource: MarkImageSource.Upload,
      businessPartner: {
        id: '123',
        name: 'Test Company',
        email: 'test@test.ch',
        phoneNumber: '0001234',
        addressStreet: 'Street 1',
        zipCode: '3000',
        city: 'Bern',
      },
      businessId: 'BID-001',
    }),
  };

  beforeEach(async () => {
    mockDraftDetailsStore.updateDraftDetails.mockClear();
    mockDraftDetailsStore.resetUpdateDraftDetailsStatus.mockClear();
    mockDraftDetailsStore.setReady.mockClear();
    mockDraftDetailsStore.loadAvailableRegistrations.mockClear();
    mockDraftDetailsStore.updateDraftDetailsStatus.set('idle');
    mockDraftDetailsStore.loadingStatus.set(LoadingStatus.SUCCESS);
    mockDraftDetailsStore.availableRegistrations.set([]);
    mockDetailStore.applicationDetails.set({
      applicationType: ApplicationType.NewRegistration,
      status: ApplicationStatus.Draft,
      submittedAt: '',
      registrationDetailType: RegistrationDetailType.AssayersMark,
      requiredDocuments: [],
      businessActivity: 'Gold refining',
      markImageSource: MarkImageSource.Upload,
      businessPartner: {
        id: '123',
        name: 'Test Company',
        email: 'test@test.ch',
        phoneNumber: '0001234',
        addressStreet: 'Street 1',
        zipCode: '3000',
        city: 'Bern',
      },
      businessId: 'BID-001',
    });

    dialogRef = createFakeDialogRef();

    await TestBed.configureTestingModule({
      imports: [TranslateModule.forRoot(), DraftDetailsDialogComponent],
      providers: [
        { provide: DialogRef, useValue: dialogRef },
        { provide: DetailStore, useValue: mockDetailStore },
      ],
      schemas: [NO_ERRORS_SCHEMA],
    })
      .overrideComponent(DraftDetailsDialogComponent, {
        set: { providers: [{ provide: DraftDetailsStore, useValue: mockDraftDetailsStore }] },
      })
      .compileComponents();
  });

  beforeEach(() => {
    fixture = TestBed.createComponent(DraftDetailsDialogComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  afterEach(() => {
    fixture.destroy();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('should initialize businessActivityOther with existing businessActivity from detailStore', () => {
    expect(component['form'].get('businessActivityOther')?.value).toBe('Gold refining');
  });

  it('should initialize businessActivityValues as empty array when businessActivityTypes is undefined', () => {
    expect(component['businessActivityValues']).toEqual([]);
  });

  it('should initialize businessActivityValues from businessActivityTypes when provided', async () => {
    mockDraftDetailsStore.setReady.mockClear();
    mockDetailStore.applicationDetails.set({
      ...mockDetailStore.applicationDetails(),
      businessActivityTypes: ['FACTORY', 'WHOLESALE'],
    });

    fixture = TestBed.createComponent(DraftDetailsDialogComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
    await fixture.whenStable();

    expect(component['businessActivityValues']).toEqual(['FACTORY', 'WHOLESALE']);
  });

  it('should initialize form with markImageSource from detailStore', () => {
    expect(component['form'].get('markImageSourceType')?.value).toBe(MarkImageSource.Upload);
  });

  it('should call resetUpdateDraftDetailsStatus on init', () => {
    expect(mockDraftDetailsStore.resetUpdateDraftDetailsStatus).toHaveBeenCalledTimes(1);
  });

  it('should call setReady on init when showMarkImageSourceSection is false', () => {
    expect(mockDraftDetailsStore.setReady).toHaveBeenCalledTimes(1);
    expect(mockDraftDetailsStore.loadAvailableRegistrations).not.toHaveBeenCalled();
  });

  it('should call loadAvailableRegistrations on init when showMarkImageSourceSection is true', () => {
    mockDetailStore.applicationDetails.set({
      ...mockDetailStore.applicationDetails(),
      registrationDetailType: RegistrationDetailType.IndividualMeltersLicence,
    });
    mockDraftDetailsStore.setReady.mockClear();
    mockDraftDetailsStore.loadAvailableRegistrations.mockClear();
    fixture = TestBed.createComponent(DraftDetailsDialogComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();

    expect(mockDraftDetailsStore.loadAvailableRegistrations).toHaveBeenCalledWith(RegistrationDetailType.IndividualMeltersLicence);
    expect(mockDraftDetailsStore.setReady).not.toHaveBeenCalled();
  });

  it('should enable registrationId control when existing markImageSource is FROM_EXISTING_REGISTRATION', () => {
    mockDetailStore.applicationDetails.set({
      ...mockDetailStore.applicationDetails(),
      registrationDetailType: RegistrationDetailType.IndividualMeltersLicence,
      markImageSource: MarkImageSource.FromExistingRegistration,
      markImageSourceRegistrationId: 'reg-001',
    });
    fixture = TestBed.createComponent(DraftDetailsDialogComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();

    expect(component['form'].get('markImageSourceRegistrationId')?.enabled).toBe(true);
  });

  describe('form field configs', () => {
    it('should never render the dialog fields as view-only, even inside a view-only page', () => {
      expect(component['businessActivityCheckboxesConfig'].viewonly).toBe(false);
      expect(component['businessActivityOtherConfig'].viewonly).toBe(false);
      expect(component['markImageSourceTypeConfig'].viewonly).toBe(false);
      expect(component['markImageSourceRegistrationConfig']().viewonly).toBe(false);
    });
  });

  describe('showMarkImageSourceSection', () => {
    it('should return false for AssayersMark registration detail type', () => {
      mockDetailStore.applicationDetails.set({
        ...mockDetailStore.applicationDetails(),
        registrationDetailType: RegistrationDetailType.AssayersMark,
      });
      fixture = TestBed.createComponent(DraftDetailsDialogComponent);
      component = fixture.componentInstance;
      fixture.detectChanges();

      expect(component['showMarkImageSourceSection']()).toBe(false);
    });

    it('should return true for IndividualMeltersLicence registration detail type', () => {
      mockDetailStore.applicationDetails.set({
        ...mockDetailStore.applicationDetails(),
        registrationDetailType: RegistrationDetailType.IndividualMeltersLicence,
      });
      fixture = TestBed.createComponent(DraftDetailsDialogComponent);
      component = fixture.componentInstance;
      fixture.detectChanges();

      expect(component['showMarkImageSourceSection']()).toBe(true);
    });

    it('should return true for IndividualMeltersMark registration detail type', () => {
      mockDetailStore.applicationDetails.set({
        ...mockDetailStore.applicationDetails(),
        registrationDetailType: RegistrationDetailType.IndividualMeltersMark,
      });
      fixture = TestBed.createComponent(DraftDetailsDialogComponent);
      component = fixture.componentInstance;
      fixture.detectChanges();

      expect(component['showMarkImageSourceSection']()).toBe(true);
    });
  });

  describe('isFormValid', () => {
    it('should return true when businessActivityOther has a value', () => {
      component['form'].patchValue({ businessActivityOther: 'Gold refining' });
      component['businessActivityValues'] = [];

      expect(component['isFormValid']()).toBe(true);
    });

    it('should return true when businessActivityValues has a selection', () => {
      component['form'].patchValue({ businessActivityOther: '' });
      component['businessActivityValues'] = ['FACTORY' as BusinessActivityType];

      expect(component['isFormValid']()).toBe(true);
    });

    it('should return false when both businessActivityOther and businessActivityValues are empty', () => {
      component['form'].patchValue({ businessActivityOther: '' });
      component['businessActivityValues'] = [];

      expect(component['isFormValid']()).toBe(false);
    });

    it('should return false when businessActivityOther is only whitespace and businessActivityValues are empty', () => {
      component['form'].patchValue({ businessActivityOther: '   ' });
      component['businessActivityValues'] = [];

      expect(component['isFormValid']()).toBe(false);
    });
  });

  describe('isLoading', () => {
    it('should return true when updateDraftDetailsStatus is loading', () => {
      mockDraftDetailsStore.updateDraftDetailsStatus.set('loading');
      fixture.detectChanges();

      expect(component['isLoading']()).toBe(true);
    });

    it('should return true when loadingStatus is LOADING', () => {
      mockDraftDetailsStore.loadingStatus.set(LoadingStatus.LOADING);
      fixture.detectChanges();

      expect(component['isLoading']()).toBe(true);
    });

    it('should return true when loadingStatus is INITIAL', () => {
      mockDraftDetailsStore.loadingStatus.set(LoadingStatus.INITIAL);
      fixture.detectChanges();

      expect(component['isLoading']()).toBe(true);
    });

    it('should return false when both statuses are idle/success', () => {
      mockDraftDetailsStore.updateDraftDetailsStatus.set('idle');
      mockDraftDetailsStore.loadingStatus.set(LoadingStatus.SUCCESS);
      fixture.detectChanges();

      expect(component['isLoading']()).toBe(false);
    });
  });

  describe('hasError', () => {
    it('should return true when updateDraftDetailsStatus is error', () => {
      mockDraftDetailsStore.updateDraftDetailsStatus.set('error');
      fixture.detectChanges();

      expect(component['hasError']()).toBe(true);
    });

    it('should return false when updateDraftDetailsStatus is not error', () => {
      mockDraftDetailsStore.updateDraftDetailsStatus.set('idle');
      fixture.detectChanges();

      expect(component['hasError']()).toBe(false);
    });
  });

  describe('template states', () => {
    it('should show save error element when hasError is true', () => {
      mockDraftDetailsStore.updateDraftDetailsStatus.set('error');
      fixture.detectChanges();

      const errorEl = fixture.nativeElement.querySelector('[data-test-id="e2e-draft-details-dialog-error"]');
      expect(errorEl).toBeTruthy();
    });

    it('should not show save error element when hasError is false', () => {
      mockDraftDetailsStore.updateDraftDetailsStatus.set('idle');
      fixture.detectChanges();

      const errorEl = fixture.nativeElement.querySelector('[data-test-id="e2e-draft-details-dialog-error"]');
      expect(errorEl).toBeFalsy();
    });

    it('should show load error when loadingStatus is ERROR', () => {
      mockDraftDetailsStore.loadingStatus.set(LoadingStatus.ERROR);
      fixture.detectChanges();

      const loadErrorEl = fixture.nativeElement.querySelector('[data-test-id="e2e-draft-details-dialog-load-error"]');
      expect(loadErrorEl).toBeTruthy();
    });

    it('should not show load error when loadingStatus is SUCCESS', () => {
      mockDraftDetailsStore.loadingStatus.set(LoadingStatus.SUCCESS);
      fixture.detectChanges();

      const loadErrorEl = fixture.nativeElement.querySelector('[data-test-id="e2e-draft-details-dialog-load-error"]');
      expect(loadErrorEl).toBeFalsy();
    });
  });

  describe('retryLoadingRegistrations', () => {
    it('should call loadAvailableRegistrations with the current registrationDetailType', () => {
      component['retryLoadingRegistrations']();

      expect(mockDraftDetailsStore.loadAvailableRegistrations).toHaveBeenCalledWith(RegistrationDetailType.AssayersMark);
    });
  });

  describe('onSubmit', () => {
    it('should call updateDraftDetails with businessActivityOther when no checkboxes selected', () => {
      component['form'].patchValue({ businessActivityOther: 'Refined gold' });
      component['businessActivityValues'] = [];

      component['onSubmit']();

      expect(mockDraftDetailsStore.updateDraftDetails).toHaveBeenCalledWith(expect.objectContaining({ businessActivity: 'Refined gold', businessActivityTypes: [] }));
    });

    it('should call updateDraftDetails with businessActivityTypes when businessActivityValues are set', () => {
      component['form'].patchValue({ businessActivityOther: '' });
      component['businessActivityValues'] = ['FACTORY' as BusinessActivityType, 'WORKSHOP' as BusinessActivityType];

      component['onSubmit']();

      expect(mockDraftDetailsStore.updateDraftDetails).toHaveBeenCalledWith(
        expect.objectContaining({ businessActivityTypes: ['FACTORY', 'WORKSHOP'], businessActivity: undefined }),
      );
    });

    it('should not call updateDraftDetails when form is invalid (no business activity)', () => {
      component['form'].patchValue({ businessActivityOther: '' });
      component['businessActivityValues'] = [];

      component['onSubmit']();

      expect(mockDraftDetailsStore.updateDraftDetails).not.toHaveBeenCalled();
    });

    it('should not call updateDraftDetails when isLoading is true', () => {
      mockDraftDetailsStore.updateDraftDetailsStatus.set('loading');
      component['form'].patchValue({ businessActivityOther: 'Gold' });
      component['businessActivityValues'] = [];

      component['onSubmit']();

      expect(mockDraftDetailsStore.updateDraftDetails).not.toHaveBeenCalled();
    });

    it('should trim whitespace from businessActivityOther before submitting', () => {
      component['form'].patchValue({ businessActivityOther: '  Trimmed  ' });
      component['businessActivityValues'] = [];

      component['onSubmit']();

      expect(mockDraftDetailsStore.updateDraftDetails).toHaveBeenCalledWith(expect.objectContaining({ businessActivity: 'Trimmed' }));
    });

    it('should submit undefined for businessActivity when both businessActivityValues and other are empty', () => {
      component['form'].patchValue({ businessActivityOther: '' });
      component['businessActivityValues'] = [];
      jest.spyOn(component as any, 'isFormValid').mockReturnValue(true);

      component['onSubmit']();

      expect(mockDraftDetailsStore.updateDraftDetails).toHaveBeenCalledWith(expect.objectContaining({ businessActivity: undefined }));
    });

    it('should use existing markImageSource from detailStore when showMarkImageSourceSection is false', () => {
      mockDetailStore.applicationDetails.set({
        ...mockDetailStore.applicationDetails(),
        registrationDetailType: RegistrationDetailType.AssayersMark,
        markImageSource: MarkImageSource.FromExistingRegistration,
      });
      fixture = TestBed.createComponent(DraftDetailsDialogComponent);
      component = fixture.componentInstance;
      fixture.detectChanges();
      component['form'].patchValue({ businessActivityOther: 'Gold' });
      component['businessActivityValues'] = [];

      component['onSubmit']();

      expect(mockDraftDetailsStore.updateDraftDetails).toHaveBeenCalledWith(expect.objectContaining({ markImageSourceType: MarkImageSource.FromExistingRegistration }));
    });
  });

  describe('onCancel', () => {
    it('should close dialog when onCancel is called', () => {
      component['onCancel']();

      expect(dialogRef.close).toHaveBeenCalled();
    });
  });

  describe('auto-close on success', () => {
    it('should close dialog when updateDraftDetailsStatus becomes success', () => {
      mockDraftDetailsStore.updateDraftDetailsStatus.set('success');
      fixture.detectChanges();
      TestBed.flushEffects();

      expect(dialogRef.close).toHaveBeenCalled();
    });

    it('should not close dialog when updateDraftDetailsStatus is not success', () => {
      mockDraftDetailsStore.updateDraftDetailsStatus.set('loading');
      fixture.detectChanges();
      TestBed.flushEffects();

      expect(dialogRef.close).not.toHaveBeenCalled();
    });
  });
});
