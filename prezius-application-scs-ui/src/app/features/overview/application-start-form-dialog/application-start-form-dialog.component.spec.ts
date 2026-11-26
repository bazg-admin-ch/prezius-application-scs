import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ApplicationStartFormDialogComponent } from './application-start-form-dialog.component';
import { TranslateModule, TranslateService } from '@ngx-translate/core';
import { DialogRef } from '@angular/cdk/dialog';
import { OverviewStore } from '../overview-store';
import { ApplicationType, RegistrationDetailType } from '../../../modules/openapi';
import { Subject, of } from 'rxjs';
import { signal, EventEmitter } from '@angular/core';
import { ReactiveFormsModule } from '@angular/forms';
import { ApplicationStartFormDialogStore, LoadingStatus } from './application-start-form-dialog-store';
import { createFakeDialogRef } from '../../../shared/test/service-mocks';

describe('ApplicationStartFormDialogComponent', () => {
  let component: ApplicationStartFormDialogComponent;
  let fixture: ComponentFixture<ApplicationStartFormDialogComponent>;
  let mockDialogRef: Partial<DialogRef>;
  let mockOverviewStore: any;
  let mockDialogStore: any;
  let mockTranslateService: Partial<TranslateService>;

  beforeEach(async () => {
    const createApplicationSubject = new Subject();

    mockDialogRef = createFakeDialogRef({ registrationDetailType: RegistrationDetailType.ResponsibilityMark }) as any;

    mockOverviewStore = {
      createApplication: Object.assign(
        jest.fn((req) => createApplicationSubject.next(req)),
        {
          unsubscribe: jest.fn(),
        },
      ),
    };

    mockDialogStore = {
      availableRegistrations: signal([]),
      status: signal(LoadingStatus.SUCCESS),
      showMarkImageSourceSection: signal(false),
      loadAvailableRegistrations: jest.fn(),
      setReady: jest.fn(),
    };

    const translations: Record<string, string> = {
      'i18n.business.activity.factory': 'Fabrik',
      'i18n.business.activity.workshop': 'Atelier',
      'i18n.business.activity.wholesale': 'Grosshandel',
      'i18n.business.activity.retail': 'Detailhandel',
    };

    mockTranslateService = {
      instant: jest.fn((key: string) => translations[key] || key),
      get: jest.fn((key: string) => of(translations[key] || key)),
      onLangChange: new EventEmitter(),
      onTranslationChange: new EventEmitter(),
      onDefaultLangChange: new EventEmitter(),
      onFallbackLangChange: new EventEmitter(),
      currentLang: 'de',
      defaultLang: 'de',
    } as any;

    await TestBed.configureTestingModule({
      imports: [ApplicationStartFormDialogComponent, TranslateModule.forRoot(), ReactiveFormsModule],
      providers: [
        { provide: DialogRef, useValue: mockDialogRef },
        { provide: OverviewStore, useValue: mockOverviewStore },
        { provide: TranslateService, useValue: mockTranslateService },
      ],
    })
      .overrideComponent(ApplicationStartFormDialogComponent, {
        set: {
          providers: [{ provide: ApplicationStartFormDialogStore, useValue: mockDialogStore }],
        },
      })
      .compileComponents();

    fixture = TestBed.createComponent(ApplicationStartFormDialogComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('should initialize form with default values', () => {
    expect(component['form']).toBeDefined();
    expect(component['form'].get('businessActivityCheckboxes')?.value).toEqual([]);
    expect(component['form'].get('businessActivityOther')?.value).toBe('');
    expect(component['form'].get('markImageSourceType')?.value).toBe('UPLOAD');
  });

  it('should validate form requires at least one business activity', () => {
    expect(component['isFormValid']()).toBe(false);

    component['form'].get('businessActivityCheckboxes')?.setValue(['FACTORY']);
    expect(component['isFormValid']()).toBe(true);
  });

  it('should validate form with only text input for business activity', () => {
    component['form'].get('businessActivityOther')?.setValue('Custom business');
    expect(component['isFormValid']()).toBe(true);
  });

  it('should build business activity types correctly with checkboxes', () => {
    component['form'].get('businessActivityCheckboxes')?.setValue(['FACTORY', 'RETAIL']);
    component['form'].get('businessActivityOther')?.setValue('');

    component['onSubmit']();

    expect(mockOverviewStore.createApplication).toHaveBeenCalledWith(
      expect.objectContaining({
        businessActivityTypes: ['FACTORY', 'RETAIL'],
        businessActivity: undefined,
      }),
    );
  });

  it('should submit with both businessActivityTypes and businessActivity other text', () => {
    component['form'].get('businessActivityCheckboxes')?.setValue(['FACTORY']);
    component['form'].get('businessActivityOther')?.setValue('Custom');

    component['onSubmit']();

    expect(mockOverviewStore.createApplication).toHaveBeenCalledWith(
      expect.objectContaining({
        businessActivityTypes: ['FACTORY'],
        businessActivity: 'Custom',
      }),
    );
  });

  it('should not show mark image source section for non-INDIVIDUAL_MELTERS_LICENCE types', () => {
    expect(component['showMarkImageSourceSection']()).toBe(false);
  });

  it('should load available registrations for INDIVIDUAL_MELTERS_LICENCE', async () => {
    const mockRegistrations = [{ id: 'reg1', businessId: 'BUS001', registrationDetailType: RegistrationDetailType.ResponsibilityMark }];

    mockDialogStore.availableRegistrations.set(mockRegistrations);
    mockDialogStore.showMarkImageSourceSection.set(true);

    mockDialogRef.config!.data = {
      registrationDetailType: RegistrationDetailType.IndividualMeltersLicence,
    };

    fixture = TestBed.createComponent(ApplicationStartFormDialogComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
    await fixture.whenStable();

    expect(component['showMarkImageSourceSection']()).toBe(true);
    expect(component['dialogStore'].availableRegistrations()).toEqual(mockRegistrations);
  });

  it('should not show mark image source section when no registrations available', async () => {
    mockDialogStore.availableRegistrations.set([]);
    mockDialogStore.showMarkImageSourceSection.set(false);

    mockDialogRef.config!.data = {
      registrationDetailType: RegistrationDetailType.IndividualMeltersLicence,
    };

    fixture = TestBed.createComponent(ApplicationStartFormDialogComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
    await fixture.whenStable();

    expect(component['showMarkImageSourceSection']()).toBe(false);
  });

  it('should handle error when loading available registrations', async () => {
    mockDialogStore.status.set(LoadingStatus.ERROR);

    mockDialogRef.config!.data = {
      registrationDetailType: RegistrationDetailType.IndividualMeltersLicence,
    };

    fixture = TestBed.createComponent(ApplicationStartFormDialogComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
    await fixture.whenStable();

    expect(component['hasError']()).toBe(true);
  });

  it('should enable registration dropdown when FROM_EXISTING_REGISTRATION is selected', () => {
    mockDialogStore.showMarkImageSourceSection.set(true);
    component['form'].get('markImageSourceType')?.setValue('FROM_EXISTING_REGISTRATION');

    expect(component['form'].get('markImageSourceRegistrationId')?.enabled).toBe(true);
  });

  it('should disable and clear registration dropdown when UPLOAD is selected', () => {
    mockDialogStore.showMarkImageSourceSection.set(true);
    component['form'].get('markImageSourceRegistrationId')?.setValue('reg1');
    component['form'].get('markImageSourceType')?.setValue('UPLOAD');

    expect(component['form'].get('markImageSourceRegistrationId')?.disabled).toBe(true);
    expect(component['form'].get('markImageSourceRegistrationId')?.value).toBeNull();
  });

  it('should require registration selection when FROM_EXISTING_REGISTRATION is selected', () => {
    mockDialogStore.showMarkImageSourceSection.set(true);
    component['form'].get('businessActivityCheckboxes')?.setValue(['FACTORY']);
    component['form'].get('markImageSourceType')?.setValue('FROM_EXISTING_REGISTRATION');

    expect(component['isFormValid']()).toBe(false);

    component['form'].get('markImageSourceRegistrationId')?.setValue('reg1');
    expect(component['isFormValid']()).toBe(true);
  });

  it('should submit with UPLOAD type when mark image source section is not shown', () => {
    component['form'].get('businessActivityCheckboxes')?.setValue(['FACTORY']);
    component['onSubmit']();

    expect(mockOverviewStore.createApplication).toHaveBeenCalledWith({
      applicationType: ApplicationType.NewRegistration,
      registrationDetailType: RegistrationDetailType.ResponsibilityMark,
      businessActivity: undefined,
      businessActivityTypes: ['FACTORY'],
      markImageSourceType: 'UPLOAD',
      markImageSourceRegistrationId: null,
    });
  });

  it('should submit with null mark image source for PURCHASE_REGISTRATION', () => {
    mockDialogRef.config!.data = {
      registrationDetailType: RegistrationDetailType.PurchaseRegistration,
    };

    fixture = TestBed.createComponent(ApplicationStartFormDialogComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();

    component['form'].get('businessActivityCheckboxes')?.setValue(['FACTORY']);
    component['onSubmit']();

    expect(mockOverviewStore.createApplication).toHaveBeenCalledWith({
      applicationType: ApplicationType.NewRegistration,
      registrationDetailType: RegistrationDetailType.PurchaseRegistration,
      businessActivity: undefined,
      businessActivityTypes: ['FACTORY'],
      markImageSourceType: null,
      markImageSourceRegistrationId: null,
    });
  });

  it('should submit with FROM_EXISTING_REGISTRATION type when selected', () => {
    mockDialogStore.showMarkImageSourceSection.set(true);
    component['form'].get('businessActivityCheckboxes')?.setValue(['FACTORY']);
    component['form'].get('markImageSourceType')?.setValue('FROM_EXISTING_REGISTRATION');
    component['form'].get('markImageSourceRegistrationId')?.setValue('reg123');

    component['onSubmit']();

    expect(mockOverviewStore.createApplication).toHaveBeenCalledWith({
      applicationType: ApplicationType.NewRegistration,
      registrationDetailType: RegistrationDetailType.ResponsibilityMark,
      businessActivity: undefined,
      businessActivityTypes: ['FACTORY'],
      markImageSourceType: 'FROM_EXISTING_REGISTRATION',
      markImageSourceRegistrationId: 'reg123',
    });
  });

  it('should not submit when form is invalid', () => {
    component['onSubmit']();

    expect(mockOverviewStore.createApplication).not.toHaveBeenCalled();
  });

  it('should close dialog when cancel is clicked', () => {
    component['onCancel']();

    expect(mockDialogRef.close).toHaveBeenCalledWith(null);
  });

  it('should trim whitespace from other business activity input', () => {
    component['form'].get('businessActivityOther')?.setValue('  Custom  ');

    component['onSubmit']();

    expect(mockOverviewStore.createApplication).toHaveBeenCalledWith(expect.objectContaining({ businessActivity: 'Custom' }));
  });

  it('should not include empty other business activity in submission', () => {
    component['form'].get('businessActivityCheckboxes')?.setValue(['FACTORY']);
    component['form'].get('businessActivityOther')?.setValue('   ');

    component['onSubmit']();

    expect(mockOverviewStore.createApplication).toHaveBeenCalledWith(
      expect.objectContaining({
        businessActivityTypes: ['FACTORY'],
        businessActivity: undefined,
      }),
    );
  });

  it('should submit only other text when no checkboxes are selected', () => {
    component['form'].get('businessActivityCheckboxes')?.setValue([]);
    component['form'].get('businessActivityOther')?.setValue('Atelier');

    component['onSubmit']();

    expect(mockOverviewStore.createApplication).toHaveBeenCalledWith(
      expect.objectContaining({
        businessActivityTypes: [],
        businessActivity: 'Atelier',
      }),
    );
  });

  it('should show spinner when status is LOADING', () => {
    mockDialogStore.status.set(LoadingStatus.LOADING);
    fixture.detectChanges();

    expect(component['isLoading']()).toBe(true);
    expect(component['hasError']()).toBe(false);
  });

  it('should show error message when status is ERROR', () => {
    mockDialogStore.status.set(LoadingStatus.ERROR);
    fixture.detectChanges();

    expect(component['isLoading']()).toBe(false);
    expect(component['hasError']()).toBe(true);
  });

  it('should call loadAvailableRegistrations when retry button is clicked', () => {
    const spy = jest.spyOn(mockDialogStore, 'loadAvailableRegistrations');
    mockDialogRef.config!.data = {
      registrationDetailType: RegistrationDetailType.IndividualMeltersLicence,
    };

    fixture = TestBed.createComponent(ApplicationStartFormDialogComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();

    component['retryLoadingRegistrations']();

    expect(spy).toHaveBeenCalledWith(RegistrationDetailType.IndividualMeltersLicence);
  });

  it('should call setReady instead of loadAvailableRegistrations when applicationType is RENEWAL', async () => {
    const setReadySpy = jest.spyOn(mockDialogStore, 'setReady');
    mockDialogStore.loadAvailableRegistrations.mockClear();
    mockDialogRef.config!.data = {
      registrationDetailType: RegistrationDetailType.ResponsibilityMark,
      applicationType: ApplicationType.Renewal,
      subjectRegistrationId: 'some-subject-uuid',
    };

    fixture = TestBed.createComponent(ApplicationStartFormDialogComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
    await fixture.whenStable();

    expect(setReadySpy).toHaveBeenCalled();
    expect(mockDialogStore.loadAvailableRegistrations).not.toHaveBeenCalled();
  });

  it('should submit with RENEWAL request when applicationType is RENEWAL', () => {
    mockDialogRef.config!.data = {
      registrationDetailType: RegistrationDetailType.ResponsibilityMark,
      applicationType: ApplicationType.Renewal,
      subjectRegistrationId: 'renewal-subject-uuid',
    };

    fixture = TestBed.createComponent(ApplicationStartFormDialogComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();

    component['form'].get('businessActivityCheckboxes')?.setValue(['FACTORY']);
    component['onSubmit']();

    expect(mockOverviewStore.createApplication).toHaveBeenCalledWith({
      applicationType: ApplicationType.Renewal,
      subjectRegistrationId: 'renewal-subject-uuid',
      businessActivity: undefined,
      businessActivityTypes: ['FACTORY'],
    });
  });
});
