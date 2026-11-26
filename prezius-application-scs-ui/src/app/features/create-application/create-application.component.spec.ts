import { ComponentFixture, TestBed } from '@angular/core/testing';
import { CreateApplicationComponent } from './create-application.component';
import { ActivatedRoute, Router } from '@angular/router';
import { QdDialogService } from '@quadrel-enterprise-ui/framework';
import { of, throwError, Observable, Subject } from 'rxjs';
import { ApplicationStartFormDialogComponent } from '../overview/application-start-form-dialog/application-start-form-dialog.component';
import { DeletionConfirmationDialogComponent } from '../overview/deletion-confirmation-dialog/deletion-confirmation-dialog.component';
import { ErrorDialogComponent } from '../../shared/components/error-dialog/error-dialog.component';
import { AppPaths } from '../../app-routing-paths';
import { ApplicationType, GetRegistrationReferenceService, RegistrationReferenceDto } from '../../modules/openapi';
import { OverviewStore } from '../overview/overview-store';
import { LangChangeEvent, TranslateService } from '@ngx-translate/core';
import { EventEmitter, signal } from '@angular/core';
import { RegistrationDetailType } from '../../modules/openapi';

describe('CreateApplicationComponent', () => {
  let component: CreateApplicationComponent;
  let fixture: ComponentFixture<CreateApplicationComponent>;
  let mockRouter: Partial<Router>;
  let mockDialogService: Partial<QdDialogService>;
  let mockOverviewStore: any;
  let mockTranslateService: Partial<TranslateService>;
  let mockGetRegistrationReferenceService: Partial<GetRegistrationReferenceService>;
  let queryParams: Record<string, string | null>;

  const mockRegistrationReference: RegistrationReferenceDto = {
    registrationId: 'reg-uuid-123',
    businessId: '260101-PMAP-00-123456',
    registrationDetailType: RegistrationDetailType.ResponsibilityMark,
  };

  beforeEach(async () => {
    queryParams = {};

    mockRouter = {
      navigate: jest.fn(),
    };

    mockDialogService = {
      open: jest.fn().mockReturnValue({
        closed: of(null),
      }),
    };

    mockOverviewStore = {
      createdApplication: signal({}),
    };

    mockTranslateService = {
      currentLang: 'de',
      getCurrentLang: jest.fn().mockReturnValue('de'),
      getLangs: jest.fn().mockReturnValue(['de']),
      onLangChange: new EventEmitter<LangChangeEvent>(),
      get: jest.fn().mockImplementation((key: string, params?: object) => {
        if (params) {
          return of(`${key} [translated with params]`);
        }
        return of(`${key} [translated]`);
      }),
      stream: jest.fn().mockImplementation((key: string, params?: object) => {
        if (params) {
          return of(`${key} [translated with params]`);
        }
        return of(`${key} [translated]`);
      }),
    };

    mockGetRegistrationReferenceService = {
      getRegistrationReference: jest.fn().mockReturnValue(of(mockRegistrationReference)),
    };

    await TestBed.configureTestingModule({
      imports: [CreateApplicationComponent],
      providers: [
        { provide: Router, useValue: mockRouter },
        {
          provide: ActivatedRoute,
          useValue: {
            snapshot: {
              queryParamMap: {
                get: (key: string) => queryParams[key] ?? null,
              },
            },
          },
        },
        { provide: QdDialogService, useValue: mockDialogService },
        { provide: OverviewStore, useValue: mockOverviewStore },
        { provide: TranslateService, useValue: mockTranslateService },
        { provide: GetRegistrationReferenceService, useValue: mockGetRegistrationReferenceService },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(CreateApplicationComponent);
    component = fixture.componentInstance;
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('should redirect to overview if no relevant query params provided', () => {
    fixture.detectChanges();

    expect(mockRouter.navigate).toHaveBeenCalledWith([AppPaths.Overview]);
    expect(mockDialogService.open).not.toHaveBeenCalled();
  });

  it('should open ApplicationStartFormDialog with registrationDetailType for new registration', () => {
    queryParams['registrationDetailType'] = 'MELTERS_LICENCE';

    fixture.detectChanges();

    expect(mockDialogService.open).toHaveBeenCalledWith(
      ApplicationStartFormDialogComponent,
      expect.objectContaining({
        data: {
          registrationDetailType: 'MELTERS_LICENCE',
          applicationType: ApplicationType.NewRegistration,
        },
      }),
    );
  });

  it('should load registration reference and open DeletionConfirmationDialog for deletion', () => {
    queryParams['applicationType'] = ApplicationType.Deletion;
    queryParams['subjectRegistrationId'] = 'reg-uuid-123';

    fixture.detectChanges();

    expect(mockGetRegistrationReferenceService.getRegistrationReference).toHaveBeenCalledWith('reg-uuid-123');
    expect(mockDialogService.open).toHaveBeenCalledWith(
      DeletionConfirmationDialogComponent,
      expect.objectContaining({
        data: {
          subjectRegistrationId: 'reg-uuid-123',
          descriptionParams: {
            registrationType: 'i18n.applications.registrationDetailType.RESPONSIBILITY_MARK [translated]',
            businessId: '260101-PMAP-00-123456',
          },
        },
      }),
    );
  });

  it('should load registration reference and open ApplicationStartFormDialog for renewal', () => {
    queryParams['applicationType'] = ApplicationType.Renewal;
    queryParams['subjectRegistrationId'] = 'reg-uuid-456';

    (mockGetRegistrationReferenceService.getRegistrationReference as jest.Mock).mockReturnValue(of({ ...mockRegistrationReference, registrationId: 'reg-uuid-456' }));

    fixture.detectChanges();

    expect(mockGetRegistrationReferenceService.getRegistrationReference).toHaveBeenCalledWith('reg-uuid-456');
    expect(mockDialogService.open).toHaveBeenCalledWith(
      ApplicationStartFormDialogComponent,
      expect.objectContaining({
        data: {
          applicationType: ApplicationType.Renewal,
          subjectRegistrationId: 'reg-uuid-456',
        },
      }),
    );
  });

  it('should build dialog title with registration type and businessId using Observable-based translation', () => {
    queryParams['applicationType'] = ApplicationType.Deletion;
    queryParams['subjectRegistrationId'] = 'reg-uuid-123';

    fixture.detectChanges();

    expect(mockTranslateService.get).toHaveBeenCalledWith('i18n.applications.registrationDetailType.RESPONSIBILITY_MARK');
    expect(mockTranslateService.get).toHaveBeenCalledWith('i18n.deletion.confirmation.dialog.title', {
      registrationType: 'i18n.applications.registrationDetailType.RESPONSIBILITY_MARK [translated]',
      businessId: '260101-PMAP-00-123456',
    });
  });

  it('should show error dialog when registration reference loading fails for deletion', () => {
    queryParams['applicationType'] = ApplicationType.Deletion;
    queryParams['subjectRegistrationId'] = 'reg-uuid-123';

    (mockGetRegistrationReferenceService.getRegistrationReference as jest.Mock).mockReturnValue(throwError(() => ({ status: 500 })));

    fixture.detectChanges();

    expect(mockDialogService.open).toHaveBeenCalledWith(
      ErrorDialogComponent,
      expect.objectContaining({
        title: {
          i18n: 'i18n.error.dialog.title',
        },
        data: {
          message: 'i18n.error.generic',
        },
      }),
    );
  });

  it('should show not-found error dialog when registration reference returns 404 for deletion', () => {
    queryParams['applicationType'] = ApplicationType.Deletion;
    queryParams['subjectRegistrationId'] = 'reg-uuid-123';

    (mockGetRegistrationReferenceService.getRegistrationReference as jest.Mock).mockReturnValue(throwError(() => ({ status: 404 })));

    fixture.detectChanges();

    expect(mockDialogService.open).toHaveBeenCalledWith(
      ErrorDialogComponent,
      expect.objectContaining({
        data: {
          message: 'i18n.error.registration.not.found',
        },
      }),
    );
  });

  it('should navigate to overview when error dialog is closed', () => {
    queryParams['applicationType'] = ApplicationType.Deletion;
    queryParams['subjectRegistrationId'] = 'reg-uuid-123';

    (mockGetRegistrationReferenceService.getRegistrationReference as jest.Mock).mockReturnValue(throwError(() => ({ status: 404 })));

    fixture.detectChanges();

    expect(mockRouter.navigate).toHaveBeenCalledWith([AppPaths.Overview]);
  });

  it('should navigate to overview when dialog is closed and no application was created', () => {
    queryParams['registrationDetailType'] = 'MELTERS_LICENCE';

    fixture.detectChanges();

    expect(mockRouter.navigate).toHaveBeenCalledWith([AppPaths.Overview]);
  });

  it('should not navigate to overview when dialog is closed after successful creation', () => {
    const createdAppSignal = signal({} as any);
    mockOverviewStore.createdApplication = createdAppSignal;

    mockDialogService.open = jest.fn().mockReturnValue({
      closed: new Observable((subscriber) => {
        createdAppSignal.set({ id: 'new-app-id' });
        subscriber.next(null);
        subscriber.complete();
      }),
    });

    queryParams['registrationDetailType'] = 'MELTERS_LICENCE';

    fixture.detectChanges();

    expect(mockRouter.navigate).not.toHaveBeenCalled();
  });

  it('should navigate to overview when dialog is cancelled even if a previous application exists', () => {
    mockOverviewStore.createdApplication = signal({ id: 'previously-created-id' });
    queryParams['registrationDetailType'] = 'MELTERS_LICENCE';

    fixture.detectChanges();

    expect(mockRouter.navigate).toHaveBeenCalledWith([AppPaths.Overview]);
  });

  it('should wait for translations to be ready before resolving dialog context when currentLang is not set', () => {
    (mockTranslateService.getCurrentLang as jest.Mock).mockReturnValue(undefined);
    (mockTranslateService as any).translations = {};
    const onLangChange: EventEmitter<LangChangeEvent> = mockTranslateService.onLangChange as EventEmitter<LangChangeEvent>;

    queryParams['applicationType'] = ApplicationType.Deletion;
    queryParams['subjectRegistrationId'] = 'reg-uuid-123';

    fixture.detectChanges();

    expect(mockDialogService.open).not.toHaveBeenCalled();

    onLangChange.next({ lang: 'de', translations: {} });

    expect(mockDialogService.open).toHaveBeenCalledWith(
      DeletionConfirmationDialogComponent,
      expect.objectContaining({
        data: expect.objectContaining({
          subjectRegistrationId: 'reg-uuid-123',
        }),
      }),
    );
  });

  it('should resolve immediately when translations are already loaded', () => {
    (mockTranslateService.getCurrentLang as jest.Mock).mockReturnValue('fr');
    (mockTranslateService.getLangs as jest.Mock).mockReturnValue(['fr']);

    queryParams['applicationType'] = ApplicationType.Renewal;
    queryParams['subjectRegistrationId'] = 'reg-uuid-456';

    (mockGetRegistrationReferenceService.getRegistrationReference as jest.Mock).mockReturnValue(of({ ...mockRegistrationReference, registrationId: 'reg-uuid-456' }));

    fixture.detectChanges();

    expect(mockDialogService.open).toHaveBeenCalledWith(
      ApplicationStartFormDialogComponent,
      expect.objectContaining({
        title: {
          i18n: 'i18n.renewal.start.form.title [translated with params]',
        },
      }),
    );
  });

  it('should show error dialog when registration reference loading fails for renewal', () => {
    queryParams['applicationType'] = ApplicationType.Renewal;
    queryParams['subjectRegistrationId'] = 'reg-uuid-456';

    (mockGetRegistrationReferenceService.getRegistrationReference as jest.Mock).mockReturnValue(throwError(() => ({ status: 500 })));

    fixture.detectChanges();

    expect(mockDialogService.open).toHaveBeenCalledWith(
      ErrorDialogComponent,
      expect.objectContaining({
        title: {
          i18n: 'i18n.error.dialog.title',
        },
        data: {
          message: 'i18n.error.generic',
        },
      }),
    );
  });

  it('should show not-found error dialog when registration reference returns 404 for renewal', () => {
    queryParams['applicationType'] = ApplicationType.Renewal;
    queryParams['subjectRegistrationId'] = 'reg-uuid-456';

    (mockGetRegistrationReferenceService.getRegistrationReference as jest.Mock).mockReturnValue(throwError(() => ({ status: 404 })));

    fixture.detectChanges();

    expect(mockDialogService.open).toHaveBeenCalledWith(
      ErrorDialogComponent,
      expect.objectContaining({
        data: {
          message: 'i18n.error.registration.not.found',
        },
      }),
    );
  });

  it('should handle different registration detail types for deletion dialog', () => {
    const meltersMarkRef: RegistrationReferenceDto = {
      registrationId: 'reg-uuid-melters',
      businessId: '260101-MELT-00-999999',
      registrationDetailType: RegistrationDetailType.MeltersMark,
    };

    queryParams['applicationType'] = ApplicationType.Deletion;
    queryParams['subjectRegistrationId'] = 'reg-uuid-melters';

    (mockGetRegistrationReferenceService.getRegistrationReference as jest.Mock).mockReturnValue(of(meltersMarkRef));

    fixture.detectChanges();

    expect(mockTranslateService.get).toHaveBeenCalledWith('i18n.applications.registrationDetailType.MELTERS_MARK');
    expect(mockDialogService.open).toHaveBeenCalledWith(
      DeletionConfirmationDialogComponent,
      expect.objectContaining({
        data: expect.objectContaining({
          descriptionParams: {
            registrationType: 'i18n.applications.registrationDetailType.MELTERS_MARK [translated]',
            businessId: '260101-MELT-00-999999',
          },
        }),
      }),
    );
  });

  it('should handle different registration detail types for renewal dialog', () => {
    const purchaseLicenceRef: RegistrationReferenceDto = {
      registrationId: 'reg-uuid-purchase',
      businessId: '260101-PLCC-00-111111',
      registrationDetailType: RegistrationDetailType.PurchaseLicence,
    };

    queryParams['applicationType'] = ApplicationType.Renewal;
    queryParams['subjectRegistrationId'] = 'reg-uuid-purchase';

    (mockGetRegistrationReferenceService.getRegistrationReference as jest.Mock).mockReturnValue(of(purchaseLicenceRef));

    fixture.detectChanges();

    expect(mockTranslateService.get).toHaveBeenCalledWith('i18n.applications.registrationDetailType.PURCHASE_LICENCE');
    expect(mockDialogService.open).toHaveBeenCalledWith(
      ApplicationStartFormDialogComponent,
      expect.objectContaining({
        title: {
          i18n: 'i18n.renewal.start.form.title [translated with params]',
        },
      }),
    );
  });
});
