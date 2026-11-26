import { ComponentFixture, TestBed } from '@angular/core/testing';

import { ApplicationDetailComponent } from './application-detail.component';
import { Store, StoreModule } from '@ngrx/store';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { TranslateModule, TranslateService } from '@ngx-translate/core';
import { provideMockStore } from '@ngrx/store/testing';
import { NO_ERRORS_SCHEMA, signal } from '@angular/core';
import { featureFlagsSelector } from '../../shared/store/selectors/feature-flags.selector';
import { FeatureFlags } from '../../shared/model/feature-flags.model';
import { provideHttpClient } from '@angular/common/http';
import { QdAuthenticationService, QdAuthorizationService, QdConfigService } from '@quadrel-enterprise-ui/auth';
import { QdDialogAuthSessionEndService, QdPageTypeInspectConfig } from '@quadrel-enterprise-ui/framework';
import { fakeAuthenticationService, fakeAuthorizationService, fakeAuthSupportService, fakeConfigService } from '../../shared/test/service-mocks';
import { DetailStore } from './detail-store';
import {
  ApplicationStatus,
  ApplicationType,
  MarkImageSource,
  OtherActionItemDto,
  RegistrationDetailType,
  StatusChangeActionItemDto,
  ViolatedReasonType,
} from '../../modules/openapi';
import { ActivatedRoute, convertToParamMap } from '@angular/router';
import { of } from 'rxjs';
import { DraftDetailsDialogComponent } from './dialogs/draft-details-dialog/draft-details-dialog.component';

describe('ApplicationsDetail', (): void => {
  let component: ApplicationDetailComponent;
  let fixture: ComponentFixture<ApplicationDetailComponent>;
  let store: any;
  const mockFeatureFlags = {} as FeatureFlags;
  const applicationDetails = {
    applicationType: ApplicationType.NewRegistration,
    status: ApplicationStatus.Draft,
    submittedAt: '2025-11-27',
    registrationDetailType: RegistrationDetailType.AssayersMark,
    businessActivity: 'Refining',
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

  const setEmployeeRole = (isEmployee: boolean): void => {
    jest.spyOn(fakeAuthorizationService, 'hasRoleForAllPartners').mockReturnValue(of(isEmployee));
  };

  const createComponent = (): void => {
    fixture = TestBed.createComponent(ApplicationDetailComponent);
    TestBed.inject(Store);
    component = fixture.componentInstance;
    fixture.detectChanges();
  };

  const queryByTestId = (testId: string): HTMLElement | null => {
    return fixture.nativeElement.querySelector(`[data-test-id="${testId}"]`);
  };

  beforeEach(() => {
    store = {
      applicationDetails: signal(applicationDetails),
      loadedApplicationDetails: signal(false),
      loadedApplicationProgress: signal(false),
      progressBanner: signal(null),
      progressSteps: signal([]),
      statusChangeActions: signal([]),
      otherActions: signal([]),
      executeAction: jest.fn(),
      preziusRegisterServiceBaseUrl: signal('https://register.example.com'),
      registrationBusinessId: signal(''),
      preziusInputServiceBaseUrl: signal('https://input.example.com'),
      applicationId: signal(''),
      updateApplicationId: jest.fn(),
      loadApplicationDetails: jest.fn(),
      loadApplicationProgress: jest.fn(),
      loadApplicationActions: jest.fn(),
      loadServiceEndpoints: jest.fn(),
    };
  });

  beforeEach((): void => {
    TestBed.configureTestingModule({
      imports: [TranslateModule.forRoot(), ApplicationDetailComponent, StoreModule.forRoot({})],
      providers: [
        provideMockStore({
          initialState: { qdTable: {} },
          selectors: [
            {
              selector: featureFlagsSelector,
              value: mockFeatureFlags,
            },
          ],
        }),
        { provide: QdDialogAuthSessionEndService, useValue: fakeAuthSupportService },
        { provide: QdAuthorizationService, useValue: fakeAuthorizationService },
        { provide: QdAuthenticationService, useValue: fakeAuthenticationService },
        { provide: QdConfigService, useValue: fakeConfigService },
        { provide: DetailStore, useValue: store },
        {
          provide: ActivatedRoute,
          useValue: {
            data: of({}),
            params: of({ applicationId: '4312' }),
            queryParams: of(),
            url: of([]),
            snapshot: { paramMap: convertToParamMap({ applicationId: '4312' }) },
          },
        },
        provideHttpClientTesting(),
        provideHttpClient(),
      ],
      schemas: [NO_ERRORS_SCHEMA],
    });
    createComponent();
  });

  afterEach((): void => {
    jest.restoreAllMocks();
  });

  it('should create', (): void => {
    expect(component).toBeTruthy();
  });

  it('should show translated title with number sequence', (): void => {
    expect(component['pageConfig']().title.i18n).toBe('i18n.detail.page.title 251127-PMAP-00-123456');
  });

  it('should show spinner when applicationDetails and progress is not loaded', (): void => {
    fixture.detectChanges();
    const spinnerSection = queryByTestId('e2e-detail-loading-spinner');
    expect(spinnerSection).toBeTruthy();
    const ownerTileSection = queryByTestId('e2e-detail-owner-tile-section');
    expect(ownerTileSection).toBeFalsy();
    const progressTableSection = queryByTestId('e2e-detail-progress-table-section');
    expect(progressTableSection).toBeFalsy();
  });

  it('should show owner tile and progress table section when applicationDetails and progress are loaded', (): void => {
    store.loadedApplicationDetails.set(true);
    store.loadedApplicationProgress.set(true);
    fixture.detectChanges();
    const ownerTileSection = queryByTestId('e2e-detail-owner-tile-section');
    expect(ownerTileSection).toBeTruthy();
    const progressTableSection = queryByTestId('e2e-detail-progress-table-section');
    expect(progressTableSection).toBeTruthy();
    const spinnerSection = queryByTestId('e2e-detail-loading-spinner');
    expect(spinnerSection).toBeFalsy();
  });

  describe('progressData', (): void => {
    it('should return empty array when progressSteps is empty', (): void => {
      store.progressSteps.set([]);
      const result = component['progressData']();
      expect(result).toEqual([]);
    });

    it('should map completed step state to checkmark icon', (): void => {
      const mockStep = {
        labelKey: 'submitApplication',
        stepState: 'completed' as const,
        changedAt: '2025-12-01T10:00:00Z',
      };
      store.progressSteps.set([mockStep]);

      const result = component['progressData']();

      expect(result).toHaveLength(1);
      expect(result[0].status).toBe('checkmark');
      expect(result[0].action).toBe('NEW_REGISTRATION.submitApplication');
      expect(result[0].details).toEqual(['i18n.detail.progress-section.table.details.NEW_REGISTRATION.submitApplication']);
      expect(result[0].changedAt).toBe('2025-12-01T10:00:00Z');
    });

    it('should map active step state to arrowRightLight icon', (): void => {
      const mockStep = {
        labelKey: 'reviewApplication',
        stepState: 'active' as const,
        changedAt: '2025-12-02T14:30:00Z',
      };
      store.progressSteps = signal([mockStep]);

      const result = component['progressData']();

      expect(result).toHaveLength(1);
      expect(result[0].status).toBe('arrowRightLight');
      expect(result[0].action).toBe('NEW_REGISTRATION.reviewApplication');
      expect(result[0].details).toEqual(['i18n.detail.progress-section.table.details.NEW_REGISTRATION.reviewApplication']);
      expect(result[0].changedAt).toBe('2025-12-02T14:30:00Z');
    });

    it('should map upcoming step state to circle icon', (): void => {
      const mockStep = {
        labelKey: 'approveApplication',
        stepState: 'upcoming' as const,
        changedAt: '',
      };
      store.progressSteps = signal([mockStep]);

      const result = component['progressData']();

      expect(result).toHaveLength(1);
      expect(result[0].status).toBe('circle');
      expect(result[0].action).toBe('NEW_REGISTRATION.approveApplication');
      expect(result[0].details).toEqual(['i18n.detail.progress-section.table.details.NEW_REGISTRATION.approveApplication']);
      expect(result[0].changedAt).toBe('');
    });

    it('should handle uploadDocuments labelKey with multiple detail entries', (): void => {
      store.applicationDetails = signal({ ...applicationDetails, registrationDetailType: RegistrationDetailType.ResponsibilityMark });
      const mockStep = {
        labelKey: 'uploadDocuments',
        stepState: 'active' as const,
        changedAt: '2025-12-03T09:15:00Z',
      };
      store.progressSteps = signal([mockStep]);

      const result = component['progressData']();

      expect(result).toHaveLength(1);
      expect(result[0].status).toBe('arrowRightLight');
      expect(result[0].action).toBe('NEW_REGISTRATION.uploadDocuments');
      expect(result[0].details).toEqual([
        'i18n.detail.progress-section.table.details.NEW_REGISTRATION.uploadDocuments.1',
        'i18n.detail.progress-section.table.details.NEW_REGISTRATION.uploadDocuments.2',
        'i18n.detail.progress-section.table.details.NEW_REGISTRATION.uploadDocuments.3',
      ]);
      expect(result[0].changedAt).toBe('2025-12-03T09:15:00Z');
    });

    it('should handle multiple steps with different states', (): void => {
      store.applicationDetails = signal({ ...applicationDetails, registrationDetailType: RegistrationDetailType.ResponsibilityMark });
      const mockSteps = [
        {
          labelKey: 'submitApplication',
          stepState: 'completed' as const,
          changedAt: '2025-12-01T10:00:00Z',
        },
        {
          labelKey: 'uploadDocuments',
          stepState: 'completed' as const,
          changedAt: '2025-12-02T11:00:00Z',
        },
        {
          labelKey: 'reviewApplication',
          stepState: 'active' as const,
          changedAt: '2025-12-03T12:00:00Z',
        },
        {
          labelKey: 'approveApplication',
          stepState: 'upcoming' as const,
          changedAt: '',
        },
      ];
      store.progressSteps = signal(mockSteps);

      const result = component['progressData']();

      expect(result).toHaveLength(4);
      expect(result[0].status).toBe('checkmark');
      expect(result[0].action).toBe('NEW_REGISTRATION.submitApplication');
      expect(result[1].status).toBe('checkmark');
      expect(result[1].action).toBe('NEW_REGISTRATION.uploadDocuments');
      expect(result[1].details).toEqual([
        'i18n.detail.progress-section.table.details.NEW_REGISTRATION.uploadDocuments.1',
        'i18n.detail.progress-section.table.details.NEW_REGISTRATION.uploadDocuments.2',
        'i18n.detail.progress-section.table.details.NEW_REGISTRATION.uploadDocuments.3',
      ]);
      expect(result[2].status).toBe('arrowRightLight');
      expect(result[2].action).toBe('NEW_REGISTRATION.reviewApplication');
      expect(result[2].details).toStrictEqual(['i18n.detail.progress-section.table.details.NEW_REGISTRATION.reviewApplication']);
      expect(result[3].status).toBe('circle');
      expect(result[3].action).toBe('NEW_REGISTRATION.approveApplication');
      expect(result[3].changedAt).toBe('');
    });

    it('should handle steps with missing changedAt timestamp', (): void => {
      const mockSteps = [
        {
          labelKey: 'submitApplication',
          stepState: 'completed' as const,
          changedAt: '2025-12-01T10:00:00Z',
        },
        {
          labelKey: 'reviewApplication',
          stepState: 'upcoming' as const,
          changedAt: '',
        },
      ];
      store.progressSteps = signal(mockSteps);

      const result = component['progressData']();

      expect(result).toHaveLength(2);
      expect(result[0].changedAt).toBe('2025-12-01T10:00:00Z');
      expect(result[1].changedAt).toBe('');
    });

    it('should default to circle icon for unknown step state', (): void => {
      const mockStep = {
        labelKey: 'customStep',
        stepState: 'unknown' as any,
        changedAt: '2025-12-04T08:00:00Z',
      };
      store.progressSteps = signal([mockStep]);

      const result = component['progressData']();

      expect(result).toHaveLength(1);
      expect(result[0].status).toBe('circle');
      expect(result[0].action).toBe('NEW_REGISTRATION.customStep');
    });

    it('should use single detail key for RENEWAL uploadDocuments step', (): void => {
      store.applicationDetails = signal({ ...applicationDetails, applicationType: ApplicationType.Renewal });
      const mockStep = {
        labelKey: 'uploadDocuments',
        stepState: 'active' as const,
        changedAt: '2025-12-03T09:15:00Z',
      };
      store.progressSteps = signal([mockStep]);

      fixture = TestBed.createComponent(ApplicationDetailComponent);
      component = fixture.componentInstance;
      const result = component['progressData']();

      expect(result).toHaveLength(1);
      expect(result[0].action).toBe('RENEWAL.uploadDocuments');
      expect(result[0].details).toEqual(['i18n.detail.progress-section.table.details.RENEWAL.uploadDocuments']);
    });

    it('should use INDIVIDUAL_MELTERS_MARK key for INDIVIDUAL_MELTERS_MARK uploadDocuments step', (): void => {
      store.applicationDetails = signal({ ...applicationDetails, registrationDetailType: RegistrationDetailType.IndividualMeltersMark });
      const mockStep = {
        labelKey: 'uploadDocuments',
        stepState: 'active' as const,
        changedAt: '2025-12-03T09:15:00Z',
      };
      store.progressSteps = signal([mockStep]);

      fixture = TestBed.createComponent(ApplicationDetailComponent);
      component = fixture.componentInstance;
      const result = component['progressData']();

      expect(result[0].details).toEqual([
        'i18n.detail.progress-section.table.details.NEW_REGISTRATION.uploadDocuments.1',
        'i18n.detail.progress-section.table.details.NEW_REGISTRATION.uploadDocuments.2',
        'i18n.detail.progress-section.table.details.NEW_REGISTRATION.uploadDocuments.3',
      ]);
    });

    it('should use INDIVIDUAL_MELTERS_LICENCE_MARK key for INDIVIDUAL_MELTERS_LICENCE uploadDocuments step', (): void => {
      store.applicationDetails = signal({ ...applicationDetails, registrationDetailType: RegistrationDetailType.IndividualMeltersLicence });
      const mockStep = {
        labelKey: 'uploadDocuments',
        stepState: 'active' as const,
        changedAt: '2025-12-03T09:15:00Z',
      };
      store.progressSteps = signal([mockStep]);

      fixture = TestBed.createComponent(ApplicationDetailComponent);
      component = fixture.componentInstance;
      const result = component['progressData']();

      expect(result[0].details).toEqual([
        'i18n.detail.progress-section.table.details.NEW_REGISTRATION.uploadDocuments.INDIVIDUAL_MELTERS_LICENCE_MARK.1',
        'i18n.detail.progress-section.table.details.NEW_REGISTRATION.uploadDocuments.INDIVIDUAL_MELTERS_LICENCE_MARK.2',
        'i18n.detail.progress-section.table.details.NEW_REGISTRATION.uploadDocuments.INDIVIDUAL_MELTERS_LICENCE_MARK.3',
      ]);
    });

    it('should use INDIVIDUAL_MELTERS_MARK key for INDIVIDUAL_MELTERS_MARK physicalMarkImage step', (): void => {
      store.applicationDetails = signal({ ...applicationDetails, registrationDetailType: RegistrationDetailType.IndividualMeltersMark });
      const mockStep = {
        labelKey: 'physicalMarkImage',
        stepState: 'active' as const,
        changedAt: '2025-12-03T09:15:00Z',
      };
      store.progressSteps = signal([mockStep]);

      fixture = TestBed.createComponent(ApplicationDetailComponent);
      component = fixture.componentInstance;
      const result = component['progressData']();

      expect(result[0].details).toEqual(['i18n.detail.progress-section.table.details.NEW_REGISTRATION.physicalMarkImage']);
    });

    it('should use INDIVIDUAL_MELTERS_LICENCE_MARK key for INDIVIDUAL_MELTERS_LICENCE physicalMarkImage step', (): void => {
      store.applicationDetails = signal({ ...applicationDetails, registrationDetailType: RegistrationDetailType.IndividualMeltersLicence });
      const mockStep = {
        labelKey: 'physicalMarkImage',
        stepState: 'active' as const,
        changedAt: '2025-12-03T09:15:00Z',
      };
      store.progressSteps = signal([mockStep]);

      fixture = TestBed.createComponent(ApplicationDetailComponent);
      component = fixture.componentInstance;
      const result = component['progressData']();

      expect(result[0].details).toEqual(['i18n.detail.progress-section.table.details.NEW_REGISTRATION.physicalMarkImage.INDIVIDUAL_MELTERS_LICENCE_MARK']);
    });

    it('should use DELETION application type prefix in step keys', (): void => {
      store.applicationDetails = signal({ ...applicationDetails, applicationType: ApplicationType.Deletion });
      const mockStep = {
        labelKey: 'secondReview',
        stepState: 'active' as const,
        changedAt: '2025-12-03T09:15:00Z',
      };
      store.progressSteps = signal([mockStep]);

      fixture = TestBed.createComponent(ApplicationDetailComponent);
      component = fixture.componentInstance;
      const result = component['progressData']();

      expect(result).toHaveLength(1);
      expect(result[0].action).toBe('DELETION.secondReview');
      expect(result[0].details).toEqual(['i18n.detail.progress-section.table.details.DELETION.secondReview']);
    });

    it('should use PURCHASE_LICENCE key for PURCHASE_LICENCE uploadDocuments step in NEW_REGISTRATION', (): void => {
      store.applicationDetails = signal({ ...applicationDetails, registrationDetailType: RegistrationDetailType.PurchaseLicence });
      const mockStep = {
        labelKey: 'uploadDocuments',
        stepState: 'active' as const,
        changedAt: '2025-12-03T09:15:00Z',
      };
      store.progressSteps = signal([mockStep]);

      fixture = TestBed.createComponent(ApplicationDetailComponent);
      component = fixture.componentInstance;
      const result = component['progressData']();

      expect(result[0].details).toEqual(['i18n.detail.progress-section.table.details.NEW_REGISTRATION.uploadDocuments.PURCHASE_LICENCE']);
    });

    it('should use PURCHASE_LICENCE key for PURCHASE_LICENCE uploadDocuments step in RENEWAL', (): void => {
      store.applicationDetails = signal({ ...applicationDetails, applicationType: ApplicationType.Renewal, registrationDetailType: RegistrationDetailType.PurchaseLicence });
      const mockStep = {
        labelKey: 'uploadDocuments',
        stepState: 'active' as const,
        changedAt: '2025-12-03T09:15:00Z',
      };
      store.progressSteps = signal([mockStep]);

      fixture = TestBed.createComponent(ApplicationDetailComponent);
      component = fixture.componentInstance;
      const result = component['progressData']();

      expect(result[0].details).toEqual(['i18n.detail.progress-section.table.details.RENEWAL.uploadDocuments.PURCHASE_LICENCE']);
    });

    it('should use PURCHASE_REGISTRATION multi-line keys for PURCHASE_REGISTRATION uploadDocuments step in NEW_REGISTRATION', (): void => {
      store.applicationDetails = signal({ ...applicationDetails, registrationDetailType: RegistrationDetailType.PurchaseRegistration });
      const mockStep = {
        labelKey: 'uploadDocuments',
        stepState: 'active' as const,
        changedAt: '2025-12-03T09:15:00Z',
      };
      store.progressSteps = signal([mockStep]);

      fixture = TestBed.createComponent(ApplicationDetailComponent);
      component = fixture.componentInstance;
      const result = component['progressData']();

      expect(result[0].details).toEqual([
        'i18n.detail.progress-section.table.details.NEW_REGISTRATION.uploadDocuments.PURCHASE_REGISTRATION.1',
        'i18n.detail.progress-section.table.details.NEW_REGISTRATION.uploadDocuments.PURCHASE_REGISTRATION.2',
        'i18n.detail.progress-section.table.details.NEW_REGISTRATION.uploadDocuments.PURCHASE_REGISTRATION.3',
      ]);
    });

    it('should use ADDITIONAL_LICENCE_FOR_TRADING_IN_BANKING key for that type uploadDocuments step in NEW_REGISTRATION', (): void => {
      store.applicationDetails = signal({ ...applicationDetails, registrationDetailType: RegistrationDetailType.AdditionalLicenceForTradingInBanking });
      const mockStep = {
        labelKey: 'uploadDocuments',
        stepState: 'active' as const,
        changedAt: '2025-12-03T09:15:00Z',
      };
      store.progressSteps = signal([mockStep]);

      fixture = TestBed.createComponent(ApplicationDetailComponent);
      component = fixture.componentInstance;
      const result = component['progressData']();

      expect(result[0].details).toEqual(['i18n.detail.progress-section.table.details.NEW_REGISTRATION.uploadDocuments.ADDITIONAL_LICENCE_FOR_TRADING_IN_BANKING']);
    });

    it.each([
      [RegistrationDetailType.MeltersLicence, 'MELTERS_LICENCE'],
      [RegistrationDetailType.MeltersMark, 'MELTERS_MARK'],
      [RegistrationDetailType.AssayerLicence, 'ASSAYER_LICENCE'],
      [RegistrationDetailType.AssayersMark, 'ASSAYERS_MARK'],
    ])('should use the %s key for the uploadDocuments step in NEW_REGISTRATION', (registrationDetailType, expectedTypeKey): void => {
      store.applicationDetails = signal({ ...applicationDetails, registrationDetailType });
      const mockStep = {
        labelKey: 'uploadDocuments',
        stepState: 'active' as const,
        changedAt: '2025-12-03T09:15:00Z',
      };
      store.progressSteps = signal([mockStep]);

      fixture = TestBed.createComponent(ApplicationDetailComponent);
      component = fixture.componentInstance;
      const result = component['progressData']();

      expect(result[0].details).toEqual([`i18n.detail.progress-section.table.details.NEW_REGISTRATION.uploadDocuments.${expectedTypeKey}`]);
    });

    it('should use the MELTERS_LICENCE key for the uploadDocuments step in RENEWAL', (): void => {
      store.applicationDetails = signal({ ...applicationDetails, applicationType: ApplicationType.Renewal, registrationDetailType: RegistrationDetailType.MeltersLicence });
      const mockStep = {
        labelKey: 'uploadDocuments',
        stepState: 'active' as const,
        changedAt: '2025-12-03T09:15:00Z',
      };
      store.progressSteps = signal([mockStep]);

      fixture = TestBed.createComponent(ApplicationDetailComponent);
      component = fixture.componentInstance;
      const result = component['progressData']();

      expect(result[0].details).toEqual(['i18n.detail.progress-section.table.details.RENEWAL.uploadDocuments.MELTERS_LICENCE']);
    });

    it('should use the generic uploadDocuments key in RENEWAL for MELTERS_MARK, which has no type-specific wording', (): void => {
      store.applicationDetails = signal({ ...applicationDetails, applicationType: ApplicationType.Renewal, registrationDetailType: RegistrationDetailType.MeltersMark });
      const mockStep = {
        labelKey: 'uploadDocuments',
        stepState: 'active' as const,
        changedAt: '2025-12-03T09:15:00Z',
      };
      store.progressSteps = signal([mockStep]);

      fixture = TestBed.createComponent(ApplicationDetailComponent);
      component = fixture.componentInstance;
      const result = component['progressData']();

      expect(result[0].details).toEqual(['i18n.detail.progress-section.table.details.RENEWAL.uploadDocuments']);
    });

    it.each([
      [RegistrationDetailType.MeltersLicence, 'MELTERS_LICENCE'],
      [RegistrationDetailType.MeltersMark, 'MELTERS_MARK'],
      [RegistrationDetailType.AssayerLicence, 'ASSAYER_LICENCE'],
      [RegistrationDetailType.AssayersMark, 'ASSAYERS_MARK'],
    ])('should use a full-replacement %s key for the payment step in NEW_REGISTRATION', (registrationDetailType, expectedTypeKey): void => {
      store.applicationDetails = signal({ ...applicationDetails, registrationDetailType });
      const mockStep = {
        labelKey: 'payment',
        stepState: 'active' as const,
        changedAt: '2025-12-03T09:15:00Z',
      };
      store.progressSteps = signal([mockStep]);

      fixture = TestBed.createComponent(ApplicationDetailComponent);
      component = fixture.componentInstance;
      const result = component['progressData']();

      expect(result[0].details).toEqual([`i18n.detail.progress-section.table.details.NEW_REGISTRATION.payment.${expectedTypeKey}`]);
    });

    it('should use the generic payment key for MELTERS_LICENCE in RENEWAL', (): void => {
      store.applicationDetails = signal({ ...applicationDetails, applicationType: ApplicationType.Renewal, registrationDetailType: RegistrationDetailType.MeltersLicence });
      const mockStep = {
        labelKey: 'payment',
        stepState: 'active' as const,
        changedAt: '2025-12-03T09:15:00Z',
      };
      store.progressSteps = signal([mockStep]);

      fixture = TestBed.createComponent(ApplicationDetailComponent);
      component = fixture.componentInstance;
      const result = component['progressData']();

      expect(result[0].details).toEqual(['i18n.detail.progress-section.table.details.RENEWAL.payment']);
    });

    it('should use the generic payment key in RENEWAL for MELTERS_MARK, which has no type-specific wording', (): void => {
      store.applicationDetails = signal({ ...applicationDetails, applicationType: ApplicationType.Renewal, registrationDetailType: RegistrationDetailType.MeltersMark });
      const mockStep = {
        labelKey: 'payment',
        stepState: 'active' as const,
        changedAt: '2025-12-03T09:15:00Z',
      };
      store.progressSteps = signal([mockStep]);

      fixture = TestBed.createComponent(ApplicationDetailComponent);
      component = fixture.componentInstance;
      const result = component['progressData']();

      expect(result[0].details).toEqual(['i18n.detail.progress-section.table.details.RENEWAL.payment']);
    });

    it.each([
      ['NEW_REGISTRATION' as const, ApplicationType.NewRegistration],
      ['RENEWAL' as const, ApplicationType.Renewal],
    ])('should use the generic audit action and detail keys for %s', (applicationTypePrefix, applicationType): void => {
      store.applicationDetails = signal({ ...applicationDetails, applicationType, registrationDetailType: RegistrationDetailType.MeltersLicence });
      const mockStep = {
        labelKey: 'audit',
        stepState: 'active' as const,
        changedAt: '2025-12-03T09:15:00Z',
      };
      store.progressSteps = signal([mockStep]);

      fixture = TestBed.createComponent(ApplicationDetailComponent);
      component = fixture.componentInstance;
      const result = component['progressData']();

      expect(result[0].action).toBe(`${applicationTypePrefix}.audit`);
      expect(result[0].details).toEqual([`i18n.detail.progress-section.table.details.${applicationTypePrefix}.audit`]);
    });

    it('should use a full-replacement PURCHASE_LICENCE key for the payment step in NEW_REGISTRATION', (): void => {
      store.applicationDetails = signal({ ...applicationDetails, registrationDetailType: RegistrationDetailType.PurchaseLicence });
      const mockStep = {
        labelKey: 'payment',
        stepState: 'active' as const,
        changedAt: '2025-12-03T09:15:00Z',
      };
      store.progressSteps = signal([mockStep]);

      fixture = TestBed.createComponent(ApplicationDetailComponent);
      component = fixture.componentInstance;
      const result = component['progressData']();

      expect(result[0].details).toEqual(['i18n.detail.progress-section.table.details.NEW_REGISTRATION.payment.PURCHASE_LICENCE']);
    });

    it('should use a full-replacement ADDITIONAL_LICENCE_FOR_TRADING_IN_BANKING key for the payment step in NEW_REGISTRATION', (): void => {
      store.applicationDetails = signal({ ...applicationDetails, registrationDetailType: RegistrationDetailType.AdditionalLicenceForTradingInBanking });
      const mockStep = {
        labelKey: 'payment',
        stepState: 'active' as const,
        changedAt: '2025-12-03T09:15:00Z',
      };
      store.progressSteps = signal([mockStep]);

      fixture = TestBed.createComponent(ApplicationDetailComponent);
      component = fixture.componentInstance;
      const result = component['progressData']();

      expect(result[0].details).toEqual(['i18n.detail.progress-section.table.details.NEW_REGISTRATION.payment.ADDITIONAL_LICENCE_FOR_TRADING_IN_BANKING']);
    });

    it('should use the generic payment key for PURCHASE_LICENCE in RENEWAL', (): void => {
      store.applicationDetails = signal({ ...applicationDetails, applicationType: ApplicationType.Renewal, registrationDetailType: RegistrationDetailType.PurchaseLicence });
      const mockStep = {
        labelKey: 'payment',
        stepState: 'active' as const,
        changedAt: '2025-12-03T09:15:00Z',
      };
      store.progressSteps = signal([mockStep]);

      fixture = TestBed.createComponent(ApplicationDetailComponent);
      component = fixture.componentInstance;
      const result = component['progressData']();

      expect(result[0].details).toEqual(['i18n.detail.progress-section.table.details.RENEWAL.payment']);
    });

    it('should use the generic payment key for COLLECTIVE_RESPONSIBILITY_MARK in RENEWAL', (): void => {
      store.applicationDetails = signal({
        ...applicationDetails,
        applicationType: ApplicationType.Renewal,
        registrationDetailType: RegistrationDetailType.CollectiveResponsibilityMark,
      });
      const mockStep = {
        labelKey: 'payment',
        stepState: 'active' as const,
        changedAt: '2025-12-03T09:15:00Z',
      };
      store.progressSteps = signal([mockStep]);

      fixture = TestBed.createComponent(ApplicationDetailComponent);
      component = fixture.componentInstance;
      const result = component['progressData']();

      expect(result[0].details).toEqual(['i18n.detail.progress-section.table.details.RENEWAL.payment']);
    });

    it('should use the collective uploadDocuments key for COLLECTIVE_RESPONSIBILITY_MARK in RENEWAL', (): void => {
      store.applicationDetails = signal({
        ...applicationDetails,
        applicationType: ApplicationType.Renewal,
        registrationDetailType: RegistrationDetailType.CollectiveResponsibilityMark,
      });
      const mockStep = {
        labelKey: 'uploadDocuments',
        stepState: 'active' as const,
        changedAt: '2025-12-03T09:15:00Z',
      };
      store.progressSteps = signal([mockStep]);

      fixture = TestBed.createComponent(ApplicationDetailComponent);
      component = fixture.componentInstance;
      const result = component['progressData']();

      expect(result[0].details).toEqual(['i18n.detail.progress-section.table.details.RENEWAL.uploadDocuments.COLLECTIVE_RESPONSIBILITY_MARK']);
    });

    it('should use the INDIVIDUAL_MELTERS_LICENCE uploadDocuments key in RENEWAL', (): void => {
      store.applicationDetails = signal({
        ...applicationDetails,
        applicationType: ApplicationType.Renewal,
        registrationDetailType: RegistrationDetailType.IndividualMeltersLicence,
      });
      const mockStep = {
        labelKey: 'uploadDocuments',
        stepState: 'active' as const,
        changedAt: '2025-12-03T09:15:00Z',
      };
      store.progressSteps = signal([mockStep]);

      fixture = TestBed.createComponent(ApplicationDetailComponent);
      component = fixture.componentInstance;
      const result = component['progressData']();

      expect(result[0].details).toEqual(['i18n.detail.progress-section.table.details.RENEWAL.uploadDocuments.INDIVIDUAL_MELTERS_LICENCE']);
    });

    it('should use the collective uploadDocuments and physicalMarkImage keys for COLLECTIVE_RESPONSIBILITY_MARK in NEW_REGISTRATION', (): void => {
      store.applicationDetails = signal({ ...applicationDetails, registrationDetailType: RegistrationDetailType.CollectiveResponsibilityMark });
      store.progressSteps = signal([
        { labelKey: 'uploadDocuments', stepState: 'completed' as const, changedAt: '2025-12-03T09:15:00Z' },
        { labelKey: 'physicalMarkImage', stepState: 'active' as const, changedAt: '2025-12-03T09:15:00Z' },
      ]);

      fixture = TestBed.createComponent(ApplicationDetailComponent);
      component = fixture.componentInstance;
      const result = component['progressData']();

      expect(result[0].details).toEqual([
        'i18n.detail.progress-section.table.details.NEW_REGISTRATION.uploadDocuments.COLLECTIVE_RESPONSIBILITY_MARK.1',
        'i18n.detail.progress-section.table.details.NEW_REGISTRATION.uploadDocuments.COLLECTIVE_RESPONSIBILITY_MARK.2',
        'i18n.detail.progress-section.table.details.NEW_REGISTRATION.uploadDocuments.COLLECTIVE_RESPONSIBILITY_MARK.3',
      ]);
      expect(result[1].details).toEqual(['i18n.detail.progress-section.table.details.NEW_REGISTRATION.physicalMarkImage.COLLECTIVE_RESPONSIBILITY_MARK']);
    });

    it('should not append a type-specific final sentence to the payment step for types without type-specific wording', (): void => {
      store.applicationDetails = signal({ ...applicationDetails, registrationDetailType: RegistrationDetailType.ResponsibilityMark });
      const mockStep = {
        labelKey: 'payment',
        stepState: 'active' as const,
        changedAt: '2025-12-03T09:15:00Z',
      };
      store.progressSteps = signal([mockStep]);

      fixture = TestBed.createComponent(ApplicationDetailComponent);
      component = fixture.componentInstance;
      const result = component['progressData']();

      expect(result[0].details).toEqual(['i18n.detail.progress-section.table.details.NEW_REGISTRATION.payment']);
    });

    it('should use the type-specific action label for the firstReview step for PURCHASE_LICENCE in RENEWAL', (): void => {
      store.applicationDetails = signal({ ...applicationDetails, applicationType: ApplicationType.Renewal, registrationDetailType: RegistrationDetailType.PurchaseLicence });
      const mockStep = {
        labelKey: 'firstReview',
        stepState: 'active' as const,
        changedAt: '2025-12-03T09:15:00Z',
      };
      store.progressSteps = signal([mockStep]);

      fixture = TestBed.createComponent(ApplicationDetailComponent);
      component = fixture.componentInstance;
      const result = component['progressData']();

      expect(result[0].action).toBe('RENEWAL.firstReview.PURCHASE_LICENCE');
    });

    it('should use the generic action label for the firstReview step in RENEWAL for other types', (): void => {
      store.applicationDetails = signal({ ...applicationDetails, applicationType: ApplicationType.Renewal });
      const mockStep = {
        labelKey: 'firstReview',
        stepState: 'active' as const,
        changedAt: '2025-12-03T09:15:00Z',
      };
      store.progressSteps = signal([mockStep]);

      fixture = TestBed.createComponent(ApplicationDetailComponent);
      component = fixture.componentInstance;
      const result = component['progressData']();

      expect(result[0].action).toBe('RENEWAL.firstReview');
    });

    it('should use the type-specific action label and detail key for the payment step for PURCHASE_REGISTRATION in NEW_REGISTRATION', (): void => {
      store.applicationDetails = signal({ ...applicationDetails, registrationDetailType: RegistrationDetailType.PurchaseRegistration });
      const mockStep = {
        labelKey: 'payment',
        stepState: 'active' as const,
        changedAt: '2025-12-03T09:15:00Z',
      };
      store.progressSteps = signal([mockStep]);

      fixture = TestBed.createComponent(ApplicationDetailComponent);
      component = fixture.componentInstance;
      const result = component['progressData']();

      expect(result[0].action).toBe('NEW_REGISTRATION.payment.PURCHASE_REGISTRATION');
      expect(result[0].details).toEqual(['i18n.detail.progress-section.table.details.NEW_REGISTRATION.payment.PURCHASE_REGISTRATION']);
    });

    it('should use the generic firstReview action and detail keys for PURCHASE_REGISTRATION in NEW_REGISTRATION', (): void => {
      store.applicationDetails = signal({ ...applicationDetails, registrationDetailType: RegistrationDetailType.PurchaseRegistration });
      const mockStep = {
        labelKey: 'firstReview',
        stepState: 'active' as const,
        changedAt: '2025-12-03T09:15:00Z',
      };
      store.progressSteps = signal([mockStep]);

      fixture = TestBed.createComponent(ApplicationDetailComponent);
      component = fixture.componentInstance;
      const result = component['progressData']();

      expect(result[0].action).toBe('NEW_REGISTRATION.firstReview');
      expect(result[0].details).toEqual(['i18n.detail.progress-section.table.details.NEW_REGISTRATION.firstReview']);
    });

    it('should use the generic createApplication action and detail keys for PURCHASE_REGISTRATION in NEW_REGISTRATION', (): void => {
      store.applicationDetails = signal({ ...applicationDetails, registrationDetailType: RegistrationDetailType.PurchaseRegistration });
      const mockStep = {
        labelKey: 'createApplication',
        stepState: 'completed' as const,
        changedAt: '2025-12-03T09:15:00Z',
      };
      store.progressSteps = signal([mockStep]);

      fixture = TestBed.createComponent(ApplicationDetailComponent);
      component = fixture.componentInstance;
      const result = component['progressData']();

      expect(result[0].action).toBe('NEW_REGISTRATION.createApplication');
      expect(result[0].details).toEqual(['i18n.detail.progress-section.table.details.NEW_REGISTRATION.createApplication']);
    });

    it('should use the generic DELETION keys for PURCHASE_REGISTRATION DELETION applications', (): void => {
      store.applicationDetails = signal({ ...applicationDetails, applicationType: ApplicationType.Deletion, registrationDetailType: RegistrationDetailType.PurchaseRegistration });
      const mockSteps = [
        {
          labelKey: 'createApplication',
          stepState: 'completed' as const,
          changedAt: '2025-12-01T10:00:00Z',
        },
        {
          labelKey: 'secondReview',
          stepState: 'active' as const,
          changedAt: '',
        },
      ];
      store.progressSteps = signal(mockSteps);

      fixture = TestBed.createComponent(ApplicationDetailComponent);
      component = fixture.componentInstance;
      const result = component['progressData']();

      expect(result).toHaveLength(2);
      expect(result[0].action).toBe('DELETION.createApplication');
      expect(result[0].details).toEqual(['i18n.detail.progress-section.table.details.DELETION.createApplication']);
      expect(result[1].action).toBe('DELETION.secondReview');
      expect(result[1].details).toEqual(['i18n.detail.progress-section.table.details.DELETION.secondReview']);
    });
  });

  describe('progressBannerState', (): void => {
    it('should derive banner state from progressBanner config signal', (): void => {
      const progressBanner = component['progressBanner'];
      const progressBannerState = component['progressBannerState'];
      expect(progressBannerState()).toBe(progressBanner()?.state ?? 'info');
    });
  });

  describe('generateCustomActions', (): void => {
    it('should return empty array when no actions are available', (): void => {
      store.statusChangeActions.set([]);
      store.otherActions.set([]);

      const result = component['generateCustomActions']();

      expect(result).toEqual([]);
    });

    it('should create modal action when multiple status change actions exist', (): void => {
      store.statusChangeActions.set([
        { key: 'submit' as any, enabled: true },
        { key: 'cancel' as any, enabled: true },
      ]);
      store.otherActions.set([]);

      const result = component['generateCustomActions']();

      expect(result).toHaveLength(1);
      expect(result[0].label).toEqual({ i18n: 'i18n.detail.application.decision' });
      expect(result[0].isDisabled).toBe(false);
    });

    it('should not create buttons when only one button exists where enabled is false and reason is WRONG_ACTOR_TYPE', (): void => {
      store.statusChangeActions.set([{ key: 'action1' as any, enabled: false, disabledReasonKey: ViolatedReasonType.WrongActorType }]);
      store.otherActions.set([]);

      const result = component['generateCustomActions']();

      expect(result).toHaveLength(0);
    });

    it('should filter out buttons when only one button exists where enabled is false and reason is WRONG_ACTOR_TYPE', (): void => {
      store.statusChangeActions.set([
        { key: 'action1' as any, enabled: true },
        { key: 'action2' as any, enabled: false, disabledReasonKey: ViolatedReasonType.WrongActorType },
      ]);
      store.otherActions.set([]);

      const result = component['generateCustomActions']();

      expect(result).toHaveLength(1);
      expect(result[0].label).toEqual({ i18n: 'i18n.detail.application.action.action1' });
      expect(result[0].isDisabled).toBe(false);
    });

    it('should make button disabled when enabled is false', (): void => {
      store.statusChangeActions.set([{ key: 'submit' as any, enabled: false, disabledReasonKey: ViolatedReasonType.MissingDocuments }]);
      store.otherActions.set([]);

      const result = component['generateCustomActions']();

      expect(result).toHaveLength(1);
      expect(result[0].label).toEqual({ i18n: 'i18n.detail.application.action.submit' });
      expect(result[0].isDisabled).toBe(true);
    });

    it('should open actions dialog when modal action handler is called', (): void => {
      store.statusChangeActions.set([
        { key: 'submit' as any, enabled: true },
        { key: 'cancel' as any, enabled: true },
      ]);
      store.otherActions.set([]);
      const openActionsDialogSpy = jest.spyOn(component as any, 'openActionsDialog');

      const result = component['generateCustomActions']();
      result[0].handler();

      expect(openActionsDialogSpy).toHaveBeenCalled();
    });

    it('should create single submit action when only one status change action exists', (): void => {
      store.statusChangeActions.set([{ key: 'submit' as any, enabled: true }]);
      store.otherActions.set([]);

      const result = component['generateCustomActions']();

      expect(result).toHaveLength(1);
      expect(result[0].label).toEqual({ i18n: 'i18n.detail.application.action.submit' });
      expect(result[0].isDisabled).toBe(false);
    });

    it('should open the attribute dialog instead of directly executing a single eligible approval', (): void => {
      store.applicationDetails.set({
        ...store.applicationDetails(),
        applicationType: ApplicationType.NewRegistration,
        registrationDetailType: RegistrationDetailType.ResponsibilityMark,
        markImageSource: MarkImageSource.Upload,
      });
      store.statusChangeActions.set([{ key: StatusChangeActionItemDto.KeyEnum.Approve, enabled: true }]);
      store.otherActions.set([]);
      const openDialog = jest.spyOn(component as unknown as { openActionsDialog(): void }, 'openActionsDialog');
      component['generateCustomActions']()[0].handler();
      expect(openDialog).toHaveBeenCalled();
      expect(store.executeAction).not.toHaveBeenCalled();
    });

    it('should disable single action when status change action is not enabled', (): void => {
      store.statusChangeActions.set([{ key: 'submit' as any, enabled: false }]);
      store.otherActions.set([]);

      const result = component['generateCustomActions']();

      expect(result).toHaveLength(1);
      expect(result[0].isDisabled).toBe(true);
    });

    it('should call executeAction when single action handler is called', (): void => {
      const mockAction = { key: 'submit' as any, enabled: true };
      store.statusChangeActions.set([mockAction]);
      store.otherActions.set([]);

      const result = component['generateCustomActions']();
      result[0].handler();

      expect(store.executeAction).toHaveBeenCalledWith('submit', [], '', '');
    });

    it('should create delete action when delete action exists in otherActions', (): void => {
      store.statusChangeActions.set([]);
      store.otherActions.set([{ key: OtherActionItemDto.KeyEnum.DeleteApplication }]);

      const result = component['generateCustomActions']();

      expect(result).toHaveLength(1);
      expect(result[0].label).toEqual({ i18n: 'i18n.detail.application.action.delete' });
      expect(result[0].isDisabled).toBe(false);
    });

    it('should open delete confirmation dialog when delete action handler is called', (): void => {
      store.statusChangeActions.set([]);
      store.otherActions.set([{ key: OtherActionItemDto.KeyEnum.DeleteApplication }]);
      const openDeleteDialogSpy = jest.spyOn(component as any, 'openDeleteConfirmationDialog');

      const result = component['generateCustomActions']();
      result[0].handler();

      expect(openDeleteDialogSpy).toHaveBeenCalled();
    });

    it('should create both submit and delete actions when multiple status actions and delete action exist', (): void => {
      store.statusChangeActions.set([
        { key: 'submit' as any, enabled: true },
        { key: 'cancel' as any, enabled: true },
      ]);
      store.otherActions.set([{ key: OtherActionItemDto.KeyEnum.DeleteApplication }]);

      const result = component['generateCustomActions']();

      expect(result).toHaveLength(2);
      expect(result[0].label).toEqual({ i18n: 'i18n.detail.application.decision' });
      expect(result[1].label).toEqual({ i18n: 'i18n.detail.application.action.delete' });
    });

    it('should create both single submit and delete actions when one status action and delete action exist', (): void => {
      store.statusChangeActions.set([{ key: 'submit' as any, enabled: true }]);
      store.otherActions.set([{ key: OtherActionItemDto.KeyEnum.DeleteApplication }]);

      const result = component['generateCustomActions']();

      expect(result).toHaveLength(2);
      expect(result[0].label).toEqual({ i18n: 'i18n.detail.application.action.submit' });
      expect(result[1].label).toEqual({ i18n: 'i18n.detail.application.action.delete' });
    });

    it('should handle undefined enabled property as false for single action', (): void => {
      store.statusChangeActions.set([{ key: 'submit' as any }]);
      store.otherActions.set([]);

      const result = component['generateCustomActions']();

      expect(result).toHaveLength(1);
      expect(result[0].isDisabled).toBe(true);
    });

    it('should not create delete action when otherActions does not contain deleteApplication', (): void => {
      store.statusChangeActions.set([{ key: 'submit' as any, enabled: true }]);
      store.otherActions.set([{ key: 'editDocuments' as any }]);

      const result = component['generateCustomActions']();

      expect(result).toHaveLength(1);
      expect(result[0].label).toEqual({ i18n: 'i18n.detail.application.action.submit' });
    });
  });

  describe('pageConfig header actions by role', (): void => {
    it('should use the inspect page type without edit for business partners', (): void => {
      const config = component['pageConfig']();

      expect(config.pageType).toBe('inspect');
      expect((config.pageTypeConfig as QdPageTypeInspectConfig).hideEdit).toBe(true);
    });

    it('should not expose delete or custom actions for business partners when none are available', (): void => {
      const pageTypeConfig = component['pageConfig']().pageTypeConfig as QdPageTypeInspectConfig;

      expect(pageTypeConfig.delete).toBeUndefined();
      expect(pageTypeConfig.customActions).toEqual([]);
    });

    it('should expose delete header action for business partners when delete is available and status is DRAFT', (): void => {
      store.otherActions.set([{ key: OtherActionItemDto.KeyEnum.DeleteApplication }]);
      store.applicationDetails.set({ ...applicationDetails, status: ApplicationStatus.Draft });

      const pageTypeConfig = component['pageConfig']().pageTypeConfig as QdPageTypeInspectConfig;

      expect(pageTypeConfig.delete).toBeDefined();
    });

    it('should not expose delete header action for business partners when status is not DRAFT', (): void => {
      store.otherActions.set([{ key: OtherActionItemDto.KeyEnum.DeleteApplication }]);
      store.applicationDetails.set({ ...applicationDetails, status: ApplicationStatus.Submitted });

      const pageTypeConfig = component['pageConfig']().pageTypeConfig as QdPageTypeInspectConfig;

      expect(pageTypeConfig.delete).toBeUndefined();
    });

    it('should expose manage documents header action for business partners when document management is available', (): void => {
      store.otherActions.set([{ key: OtherActionItemDto.KeyEnum.EditDocuments }]);

      const pageTypeConfig = component['pageConfig']().pageTypeConfig as QdPageTypeInspectConfig;

      expect(pageTypeConfig.customActions).toEqual([expect.objectContaining({ label: { i18n: 'i18n.detail.sections.document.btn.manage' } })]);
    });

    it('should not do anything when the inspect cancel handler is invoked', (): void => {
      const pageTypeConfig = component['pageConfig']().pageTypeConfig as QdPageTypeInspectConfig;
      const redirectSpy = jest.spyOn(component as any, 'redirectToInputUi').mockImplementation();
      const deleteSpy = jest.spyOn(component as any, 'openDeleteConfirmationDialog').mockImplementation();

      expect(pageTypeConfig.cancel.handler()).toBeUndefined();
      expect(redirectSpy).not.toHaveBeenCalled();
      expect(deleteSpy).not.toHaveBeenCalled();
    });

    it('should redirect to the input UI when the manage documents header action is executed', (): void => {
      store.otherActions.set([{ key: OtherActionItemDto.KeyEnum.EditDocuments }]);
      const redirectSpy = jest.spyOn(component as any, 'redirectToInputUi').mockImplementation();
      const pageTypeConfig = component['pageConfig']().pageTypeConfig as QdPageTypeInspectConfig;

      pageTypeConfig.customActions?.[0].handler();

      expect(redirectSpy).toHaveBeenCalledTimes(1);
    });

    it('should open the delete confirmation dialog when the delete header action is executed', (): void => {
      store.otherActions.set([{ key: OtherActionItemDto.KeyEnum.DeleteApplication }]);
      store.applicationDetails.set({ ...applicationDetails, status: ApplicationStatus.Draft });
      const deleteSpy = jest.spyOn(component as any, 'openDeleteConfirmationDialog').mockImplementation();
      const pageTypeConfig = component['pageConfig']().pageTypeConfig as QdPageTypeInspectConfig;

      pageTypeConfig.delete?.handler();

      expect(deleteSpy).toHaveBeenCalledTimes(1);
    });

    it('should expose the same title for business partners and EMK users', (): void => {
      const gpConfig = component['pageConfig']();
      setEmployeeRole(true);
      createComponent();
      const emkConfig = component['pageConfig']();

      expect(emkConfig.title).toEqual(gpConfig.title);
    });

    it('should make the detail inputs editable-looking only for business partners', (): void => {
      expect(component['businessActivityInputConfig']().readonly).toBe(false);
      expect(component['markImageSourceInputConfig']().readonly).toBe(false);

      setEmployeeRole(true);
      createComponent();

      expect(component['businessActivityInputConfig']().readonly).toBe(true);
      expect(component['markImageSourceInputConfig']().readonly).toBe(true);
    });

    it('should expose custom actions for EMK users as before', (): void => {
      store.statusChangeActions.set([{ key: 'submit' as any, enabled: true }]);
      store.otherActions.set([{ key: OtherActionItemDto.KeyEnum.DeleteApplication }]);
      setEmployeeRole(true);
      createComponent();

      const config = component['pageConfig']();

      expect(config.pageType).toBe('custom');
      expect(config.pageTypeConfig?.customActions).toEqual([
        expect.objectContaining({
          label: { i18n: 'i18n.detail.application.action.submit' },
          isDisabled: false,
        }),
        expect.objectContaining({
          label: { i18n: 'i18n.detail.application.action.delete' },
          isDisabled: false,
        }),
      ]);
    });

    it('should show the EMK document redirect section only for EMK users', (): void => {
      store.otherActions.set([{ key: OtherActionItemDto.KeyEnum.EditDocuments }]);
      fixture.detectChanges();

      expect(queryByTestId('e2e-detail-button-redirect-to-input')).toBeFalsy();

      setEmployeeRole(true);
      createComponent();

      expect(queryByTestId('e2e-detail-button-redirect-to-input')).toBeTruthy();
    });
  });

  describe('ownerContactData', (): void => {
    it('should map the business partner to the contact card data', (): void => {
      expect(component['ownerContactData']()).toEqual({
        contactFunction: { i18n: 'i18n.detail.sections.contact-data.owner' },
        companyName: 'fritz',
        address: { street: '12', postalCode: '3000', city: 'Bern', countryCode: 'CH' },
        phoneNumber: '123456789',
        emailAddress: 'fritz@mail.ch',
      });
    });

    it('should fall back to an empty city when the business partner is missing', (): void => {
      store.applicationDetails.set({ ...applicationDetails, businessPartner: undefined });

      const contactData = component['ownerContactData']();

      expect(contactData.companyName).toBeUndefined();
      expect(contactData.address?.city).toBe('');
    });
  });

  describe('subjectRegistrationLinkParams', (): void => {
    it('should provide the translated registration type and the registration business id', (): void => {
      const translateService = TestBed.inject(TranslateService);
      jest.spyOn(translateService, 'instant').mockReturnValue('Prüferzeichen');
      store.registrationBusinessId = signal('REG-1');

      expect(component['subjectRegistrationLinkParams']()).toEqual({ registrationType: 'Prüferzeichen', businessId: 'REG-1' });
    });

    it('should recompute when translations change', (): void => {
      const translateService = TestBed.inject(TranslateService);
      const instantSpy = jest.spyOn(translateService, 'instant').mockReturnValue('first');
      expect(component['subjectRegistrationLinkParams']()['registrationType']).toBe('first');

      instantSpy.mockReturnValue('second');
      translateService.setTranslation('de', {}, true);

      expect(component['subjectRegistrationLinkParams']()['registrationType']).toBe('second');
    });
  });

  describe('showDeleteAction', (): void => {
    it('should return true when delete application is available in other actions', (): void => {
      store.otherActions.set([{ key: OtherActionItemDto.KeyEnum.DeleteApplication }]);

      expect(component['showDeleteAction']()).toBe(true);
    });

    it('should return false when delete application is not available in other actions', (): void => {
      store.otherActions.set([{ key: OtherActionItemDto.KeyEnum.EditDocuments }]);

      expect(component['showDeleteAction']()).toBe(false);
    });
  });

  describe('GP floating primary action', (): void => {
    beforeEach(async (): Promise<void> => {
      await fixture.whenStable();
    });

    it('should show the GP floating action for a single business-partner status action and execute it on click', async (): Promise<void> => {
      store.statusChangeActions.set([{ key: 'submit' as any, enabled: true }]);
      fixture.detectChanges();
      await fixture.whenStable();
      fixture.detectChanges();

      const floatingAction = queryByTestId('e2e-detail-gp-floating-action');
      const floatingActionButton = queryByTestId('e2e-detail-gp-floating-action-button');

      expect(floatingAction).toBeTruthy();
      expect(floatingActionButton).toBeTruthy();

      floatingActionButton?.dispatchEvent(new Event('click'));

      expect(store.executeAction).toHaveBeenCalledWith('submit', [], '', '');
    });

    it('should show the GP floating action for multiple business-partner status actions and open the actions dialog on click', async (): Promise<void> => {
      store.statusChangeActions.set([
        { key: 'submit' as any, enabled: true },
        { key: 'cancel' as any, enabled: true },
      ]);
      const openActionsDialogSpy = jest.spyOn(component as any, 'openActionsDialog');
      fixture.detectChanges();
      await fixture.whenStable();
      fixture.detectChanges();

      const floatingActionButton = queryByTestId('e2e-detail-gp-floating-action-button');

      expect(queryByTestId('e2e-detail-gp-floating-action')).toBeTruthy();

      floatingActionButton?.dispatchEvent(new Event('click'));

      expect(openActionsDialogSpy).toHaveBeenCalled();
    });

    it('should not show the GP floating action when all status actions are filtered out', async (): Promise<void> => {
      store.statusChangeActions.set([{ key: 'submit' as any, enabled: false, disabledReasonKey: ViolatedReasonType.WrongActorType }]);
      fixture.detectChanges();
      await fixture.whenStable();
      fixture.detectChanges();

      expect(queryByTestId('e2e-detail-gp-floating-action')).toBeFalsy();
    });

    it('should not show the GP floating action for EMK users even when status actions exist', async (): Promise<void> => {
      store.statusChangeActions.set([{ key: 'submit' as any, enabled: true }]);
      setEmployeeRole(true);
      createComponent();
      await fixture.whenStable();
      fixture.detectChanges();

      expect(queryByTestId('e2e-detail-gp-floating-action')).toBeFalsy();
    });
  });

  describe('redirectToInputUi', (): void => {
    let windowOpenSpy: jest.SpyInstance;
    let originalUrl: string;

    beforeEach((): void => {
      originalUrl = window.location.href;
      window.history.replaceState({}, '', '/application/details/123');
      windowOpenSpy = jest.spyOn(window, 'open').mockImplementation();
    });

    afterEach((): void => {
      window.history.replaceState({}, '', originalUrl);
      windowOpenSpy.mockRestore();
    });

    it('should open input UI with correct URL and encoded back parameter', (): void => {
      store.preziusInputServiceBaseUrl = signal('https://input-service.example.com');
      store.applicationId = signal('test-app-id-123');
      store.applicationDetails = signal({ ...applicationDetails, registrationDetailType: RegistrationDetailType.AssayersMark });
      store.otherActions.set([{ key: OtherActionItemDto.KeyEnum.EditDocuments }]);
      setEmployeeRole(true);
      createComponent();

      const section = queryByTestId('e2e-detail-button-redirect-to-input');
      expect(section).toBeTruthy();
      const redirectButton = section?.querySelector('button');
      expect(redirectButton).toBeTruthy();
      redirectButton?.dispatchEvent(new Event('click'));

      const expectedBackUrl = encodeURIComponent(btoa(window.location.href));
      const expectedUrl = `https://input-service.example.com/views/application-inputs?correlationId=test-app-id-123&back=${expectedBackUrl}&registrationDetailType=${RegistrationDetailType.AssayersMark}&applicationBusinessId=${applicationDetails.businessId}&applicationType=${applicationDetails.applicationType}`;

      expect(windowOpenSpy).toHaveBeenCalledWith(expectedUrl, '_self');
      expect(windowOpenSpy).toHaveBeenCalledTimes(1);
    });

    it('should include the purchase licence registration detail type in the redirect URL', (): void => {
      store.preziusInputServiceBaseUrl = signal('https://input-service.example.com');
      store.applicationId = signal('test-app-id-123');
      store.applicationDetails = signal({ ...applicationDetails, registrationDetailType: RegistrationDetailType.PurchaseLicence });
      store.otherActions.set([{ key: OtherActionItemDto.KeyEnum.EditDocuments }]);
      setEmployeeRole(true);
      createComponent();

      const section = queryByTestId('e2e-detail-button-redirect-to-input');
      const redirectButton = section?.querySelector('button');
      redirectButton?.dispatchEvent(new Event('click'));

      const expectedBackUrl = encodeURIComponent(btoa(window.location.href));
      const expectedUrl = `https://input-service.example.com/views/application-inputs?correlationId=test-app-id-123&back=${expectedBackUrl}&registrationDetailType=${RegistrationDetailType.PurchaseLicence}&applicationBusinessId=${applicationDetails.businessId}&applicationType=${applicationDetails.applicationType}`;

      expect(windowOpenSpy).toHaveBeenCalledWith(expectedUrl, '_self');
    });
  });

  describe('isIndividualMeltersType', (): void => {
    it('should return true for INDIVIDUAL_MELTERS_LICENCE', (): void => {
      store.applicationDetails.set({ ...applicationDetails, registrationDetailType: RegistrationDetailType.IndividualMeltersLicence });

      expect(component['isIndividualMeltersLicence']()).toBe(true);
    });

    it('should return true for INDIVIDUAL_MELTERS_MARK', (): void => {
      store.applicationDetails.set({ ...applicationDetails, registrationDetailType: RegistrationDetailType.IndividualMeltersMark });

      expect(component['isIndividualMeltersLicence']()).toBe(false);
    });

    it('should return false for other registration detail types', (): void => {
      store.applicationDetails.set({ ...applicationDetails, registrationDetailType: RegistrationDetailType.AssayersMark });

      expect(component['isIndividualMeltersLicence']()).toBe(false);
    });
  });

  describe('markImageSourceTranslationKey', (): void => {
    it('should return translation key for UPLOAD source', (): void => {
      store.applicationDetails.set({ ...applicationDetails, markImageSource: MarkImageSource.Upload });

      expect(component['markImageSourceTranslationKey']()).toBe('i18n.detail.sections.applicationDetails.markImageSource.UPLOAD');
    });

    it('should return translation key for FROM_EXISTING_REGISTRATION source', (): void => {
      store.applicationDetails.set({ ...applicationDetails, markImageSource: MarkImageSource.FromExistingRegistration });

      expect(component['markImageSourceTranslationKey']()).toBe('i18n.detail.sections.applicationDetails.markImageSource.FROM_EXISTING_REGISTRATION');
    });

    it('should return empty string when markImageSource is not set', (): void => {
      store.applicationDetails.set({ ...applicationDetails, markImageSource: undefined });

      expect(component['markImageSourceTranslationKey']()).toBe('');
    });
  });

  describe('Application details section', (): void => {
    it('should show application details section when application details are loaded', (): void => {
      store.loadedApplicationDetails.set(true);
      fixture.detectChanges();

      const applicationDetailsSection = queryByTestId('e2e-detail-application-details-section');
      expect(applicationDetailsSection).toBeTruthy();
    });

    it('should not show application details section when application details are not loaded', (): void => {
      store.loadedApplicationDetails.set(false);
      fixture.detectChanges();

      const applicationDetailsSection = queryByTestId('e2e-detail-application-details-section');
      expect(applicationDetailsSection).toBeFalsy();
    });

    it('should show the owner tile with name, address, phone number and email', (): void => {
      store.loadedApplicationDetails.set(true);
      fixture.detectChanges();

      const ownerTile = queryByTestId('e2e-detail-owner-tile');

      expect(queryByTestId('e2e-detail-owner-tile-section')).toBeTruthy();
      expect(ownerTile?.textContent).toContain('fritz');
      expect(ownerTile?.textContent).toContain('3000');
      expect(ownerTile?.textContent).toContain('Bern');
      expect(ownerTile?.textContent).toContain('123456789');
      expect(ownerTile?.textContent).toContain('fritz@mail.ch');
    });

    it('should omit owner tile phone number and email when they are not available', (): void => {
      store.loadedApplicationDetails.set(true);
      store.applicationDetails.set({
        ...applicationDetails,
        businessPartner: {
          ...applicationDetails.businessPartner,
          phoneNumber: undefined,
          email: undefined,
        },
      });
      fixture.detectChanges();

      const ownerTile = queryByTestId('e2e-detail-owner-tile');

      expect(ownerTile?.textContent).toContain('3000');
      expect(ownerTile?.textContent).toContain('Bern');
      expect(ownerTile?.textContent).not.toContain('123456789');
      expect(ownerTile?.textContent).not.toContain('fritz@mail.ch');
    });

    it('should show business activity for non-deletion application types', (): void => {
      store.loadedApplicationDetails.set(true);
      fixture.detectChanges();

      const businessActivityField = queryByTestId('e2e-detail-application-details-business-activity');
      expect(businessActivityField).toBeTruthy();
    });

    it('should not show business activity for deletion application types', (): void => {
      store.loadedApplicationDetails.set(true);
      store.applicationDetails.set({
        ...applicationDetails,
        applicationType: ApplicationType.Deletion,
      });
      fixture.detectChanges();

      const businessActivityField = queryByTestId('e2e-detail-application-details-business-activity');
      expect(businessActivityField).toBeFalsy();
    });

    it('should show mark image source field for INDIVIDUAL_MELTERS_LICENCE', (): void => {
      store.loadedApplicationDetails.set(true);
      store.applicationDetails.set({
        ...applicationDetails,
        registrationDetailType: RegistrationDetailType.IndividualMeltersLicence,
        markImageSource: MarkImageSource.Upload,
      });
      fixture.detectChanges();

      const markImageSourceField = queryByTestId('e2e-detail-application-details-mark-image-source');
      expect(markImageSourceField).toBeTruthy();
    });

    it('should show the affected mark label and link when a subject registration link is present', (): void => {
      store.loadedApplicationDetails.set(true);
      store.applicationDetails.set({
        ...applicationDetails,
        applicationType: ApplicationType.Renewal,
        subjectRegistrationId: 'some-uuid',
      });
      fixture.detectChanges();

      expect(queryByTestId('e2e-detail-registration-detail-type')).toBeTruthy();
      expect(queryByTestId('e2e-detail-subject-registration-link')).toBeTruthy();
    });

    it('should not show the affected mark label and link when no subject registration link is present', (): void => {
      store.loadedApplicationDetails.set(true);
      store.applicationDetails.set({ ...applicationDetails, subjectRegistrationId: undefined });
      fixture.detectChanges();

      expect(queryByTestId('e2e-detail-registration-detail-type')).toBeFalsy();
      expect(queryByTestId('e2e-detail-subject-registration-link')).toBeFalsy();
    });

    it('should show mark image source field for INDIVIDUAL_MELTERS_MARK', (): void => {
      store.loadedApplicationDetails.set(true);
      store.applicationDetails.set({
        ...applicationDetails,
        registrationDetailType: RegistrationDetailType.IndividualMeltersMark,
        markImageSource: MarkImageSource.FromExistingRegistration,
      });
      fixture.detectChanges();

      const markImageSourceField = queryByTestId('e2e-detail-application-details-mark-image-source');
      expect(markImageSourceField).toBeTruthy();
    });

    it('should not show mark image source field for other registration detail types', (): void => {
      store.loadedApplicationDetails.set(true);
      store.applicationDetails.set({
        ...applicationDetails,
        registrationDetailType: RegistrationDetailType.AssayersMark,
      });
      fixture.detectChanges();

      const markImageSourceField = queryByTestId('e2e-detail-application-details-mark-image-source');
      expect(markImageSourceField).toBeFalsy();
    });
  });

  describe('showSubjectRegistrationLink', (): void => {
    it('should return true when subjectRegistrationId is set for RENEWAL', (): void => {
      store.applicationDetails.set({ ...applicationDetails, applicationType: ApplicationType.Renewal, subjectRegistrationId: 'some-uuid' });
      fixture.detectChanges();
      expect(component['showSubjectRegistrationLink']()).toBe(true);
    });

    it('should return true when subjectRegistrationId is set for DELETION', (): void => {
      store.applicationDetails.set({ ...applicationDetails, applicationType: ApplicationType.Deletion, subjectRegistrationId: 'some-uuid' });
      fixture.detectChanges();
      expect(component['showSubjectRegistrationLink']()).toBe(true);
    });

    it('should return true when subjectRegistrationId is set for NEW_REGISTRATION', (): void => {
      store.applicationDetails.set({ ...applicationDetails, applicationType: ApplicationType.NewRegistration, subjectRegistrationId: 'some-uuid' });
      fixture.detectChanges();
      expect(component['showSubjectRegistrationLink']()).toBe(true);
    });

    it('should return false when subjectRegistrationId is null', (): void => {
      store.applicationDetails.set({ ...applicationDetails, subjectRegistrationId: null as any });
      fixture.detectChanges();
      expect(component['showSubjectRegistrationLink']()).toBe(false);
    });

    it('should return false when subjectRegistrationId is empty string', (): void => {
      store.applicationDetails.set({ ...applicationDetails, subjectRegistrationId: '' });
      fixture.detectChanges();
      expect(component['showSubjectRegistrationLink']()).toBe(false);
    });
  });

  describe('subjectRegistrationDeeplink', (): void => {
    it('should build correct deeplink URL from store values', (): void => {
      store.applicationDetails.set({ ...applicationDetails, subjectRegistrationId: 'test-reg-uuid' });
      store.preziusRegisterServiceBaseUrl = signal('https://register.example.com');
      fixture.detectChanges();

      expect(component['subjectRegistrationDeeplink']()).toBe('https://register.example.com/views/mark-registrations/test-reg-uuid');
    });
  });

  describe('subjectRegistrationLinkParams', (): void => {
    it('should return registrationType and businessId from store', (): void => {
      store.applicationDetails.set({ ...applicationDetails, registrationDetailType: RegistrationDetailType.AssayersMark });
      store.registrationBusinessId = signal('260101-PREG-00-123456');
      fixture.detectChanges();

      const params = component['subjectRegistrationLinkParams']();
      expect(params['businessId']).toBe('260101-PREG-00-123456');
      expect(params['registrationType']).toBeDefined();
    });
  });

  describe('openSubjectRegistration', (): void => {
    let windowOpenSpy: jest.SpyInstance;

    beforeEach((): void => {
      windowOpenSpy = jest.spyOn(window, 'open').mockImplementation();
    });

    afterEach((): void => {
      windowOpenSpy.mockRestore();
    });

    it('should open subject registration deeplink in new tab', (): void => {
      store.applicationDetails.set({ ...applicationDetails, subjectRegistrationId: 'test-reg-uuid' });
      store.preziusRegisterServiceBaseUrl = signal('https://register.example.com');
      fixture.detectChanges();

      component['openSubjectRegistration']();

      expect(windowOpenSpy).toHaveBeenCalledWith('https://register.example.com/views/mark-registrations/test-reg-uuid', '_blank', 'noopener,noreferrer');
    });
  });

  describe('isDraftStatus', (): void => {
    it('should return true when application status is DRAFT', (): void => {
      store.applicationDetails.set({ ...applicationDetails, status: ApplicationStatus.Draft });

      expect(component['isDraftStatus']()).toBe(true);
    });

    it('should return false when application status is SUBMITTED', (): void => {
      store.applicationDetails.set({ ...applicationDetails, status: ApplicationStatus.Submitted });

      expect(component['isDraftStatus']()).toBe(false);
    });

    it('should return false when application status is APPROVED', (): void => {
      store.applicationDetails.set({ ...applicationDetails, status: ApplicationStatus.Approved });

      expect(component['isDraftStatus']()).toBe(false);
    });
  });

  describe('edit button visibility', (): void => {
    it('should show edit button when application is loaded and status is DRAFT', (): void => {
      store.loadedApplicationDetails.set(true);
      store.applicationDetails.set({ ...applicationDetails, status: ApplicationStatus.Draft });
      fixture.detectChanges();

      const editButton = fixture.nativeElement.querySelector('[data-test-id="e2e-detail-application-details-edit-button"]');
      expect(editButton).toBeTruthy();
    });

    it('should not show edit button for EMK users even when status is DRAFT', (): void => {
      store.loadedApplicationDetails.set(true);
      store.applicationDetails.set({ ...applicationDetails, status: ApplicationStatus.Draft });
      setEmployeeRole(true);
      createComponent();

      const editButton = fixture.nativeElement.querySelector('[data-test-id="e2e-detail-application-details-edit-button"]');
      expect(editButton).toBeFalsy();
    });

    it('should not show edit button when application status is not DRAFT', (): void => {
      store.loadedApplicationDetails.set(true);
      store.applicationDetails.set({ ...applicationDetails, status: ApplicationStatus.Submitted });
      fixture.detectChanges();

      const editButton = fixture.nativeElement.querySelector('[data-test-id="e2e-detail-application-details-edit-button"]');
      expect(editButton).toBeFalsy();
    });

    it('should not show edit button when application details are not loaded', (): void => {
      store.loadedApplicationDetails.set(false);
      store.applicationDetails.set({ ...applicationDetails, status: ApplicationStatus.Draft });
      fixture.detectChanges();

      const editButton = fixture.nativeElement.querySelector('[data-test-id="e2e-detail-application-details-edit-button"]');
      expect(editButton).toBeFalsy();
    });
  });

  describe('openDraftDetailsDialog', (): void => {
    it('should open draft details dialog when called', (): void => {
      const dialogServiceSpy = jest.spyOn(component['dialogService'], 'open');

      component['openDraftDetailsDialog']();

      expect(dialogServiceSpy).toHaveBeenCalledWith(
        DraftDetailsDialogComponent,
        expect.objectContaining({
          title: { i18n: 'i18n.draft.details.dialog.title' },
          hideCloseHeaderButton: false,
        }),
      );
    });
  });
});
