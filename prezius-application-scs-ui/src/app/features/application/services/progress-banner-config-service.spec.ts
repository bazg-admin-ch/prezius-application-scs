import { TestBed, fakeAsync, tick } from '@angular/core/testing';
import { signal } from '@angular/core';
import { TranslateModule, TranslateService } from '@ngx-translate/core';
import { of } from 'rxjs';
import { ProgressBannerConfigService } from './progress-banner-config-service';
import { DetailStore } from '../detail-store';
import { AuthorizationService } from '../../../shared/services/authorization.service';
import { QdDialogService } from '@quadrel-enterprise-ui/framework';
import { ApplicationStatus, ApplicationType, DocumentType, ProgressBannerDto } from '../../../modules/openapi';
import { FurtherInfoDialogComponent } from '../dialogs/further-info-dialog/further-info-dialog.component';
import deTranslations from '../../../../assets/i18n/de.json';
import enTranslations from '../../../../assets/i18n/en.json';
import frTranslations from '../../../../assets/i18n/fr.json';
import itTranslations from '../../../../assets/i18n/it.json';
const StateEnum = ProgressBannerDto.StateEnum;

const expectSingleInlineActionLink = (linkText: string): void => {
  const container: HTMLDivElement = document.createElement('div');
  container.innerHTML = linkText;
  const anchors: NodeListOf<HTMLAnchorElement> = container.querySelectorAll('a[href="#info-banner-action"]');
  const anchorText: string = anchors[0]?.textContent?.trim() ?? '';
  expect(anchors).toHaveLength(1);
  expect(anchorText).not.toBe('');
  expect(container.textContent?.trim().length ?? 0).toBeGreaterThan(anchorText.length);
};

describe('ProgressBannerConfigService', (): void => {
  let bannerConfigService: ProgressBannerConfigService;
  let dialogService: QdDialogService;
  let translateService: TranslateService;

  const fakeDetailStore = {
    progressBanner: signal<ProgressBannerDto | null>(null),
    applicationDetails: signal<any>({ applicationType: ApplicationType.NewRegistration }),
    preziusInputServiceBaseUrl: signal<string>('https://input-service.example.com'),
    applicationId: signal<string>('test-app-id-123'),
  };

  const fakeAuthorizationService = {
    isAuthorizedAsEmployee: jest.fn(),
    getAuthorizedBusinessPartnerId: jest.fn(),
  };

  const fakeDialogService = {
    open: jest.fn(),
  };

  beforeEach((): void => {
    fakeAuthorizationService.isAuthorizedAsEmployee.mockReturnValue(of(false));
    fakeAuthorizationService.getAuthorizedBusinessPartnerId.mockReturnValue(of(null));
    fakeDetailStore.progressBanner.set(null);
    fakeDetailStore.applicationDetails.set({ applicationType: ApplicationType.NewRegistration });

    TestBed.configureTestingModule({
      imports: [TranslateModule.forRoot()],
      providers: [
        ProgressBannerConfigService,
        { provide: DetailStore, useValue: fakeDetailStore },
        { provide: AuthorizationService, useValue: fakeAuthorizationService },
        { provide: QdDialogService, useValue: fakeDialogService },
      ],
    });

    dialogService = TestBed.inject(QdDialogService);
    translateService = TestBed.inject(TranslateService);
    translateService.use('de');
  });

  describe('info banner config for authorized business partner', (): void => {
    it.each([
      {
        state: StateEnum.PreconditionsNotMet,
        status: ApplicationStatus.Draft,
        expectedBannerType: 'warning',
        expectedDescription: 'i18n.detail.info-banner.business-partner.description.NEW_REGISTRATION.PRECONDITIONS_NOT_MET.DRAFT',
        expectedTitle: 'i18n.detail.info-banner.business-partner.title.NEW_REGISTRATION.PRECONDITIONS_NOT_MET.DRAFT',
      },
      {
        state: StateEnum.ReadyForUserAction,
        status: ApplicationStatus.Draft,
        expectedBannerType: 'warning',
        expectedDescription: 'i18n.detail.info-banner.business-partner.description.NEW_REGISTRATION.READY_FOR_USER_ACTION.DRAFT',
        expectedTitle: 'i18n.detail.info-banner.business-partner.title.NEW_REGISTRATION.READY_FOR_USER_ACTION.DRAFT',
      },
      {
        state: StateEnum.AwaitingCounterpartAction,
        status: ApplicationStatus.Submitted,
        expectedBannerType: 'info',
        expectedDescription: 'i18n.detail.info-banner.business-partner.description.NEW_REGISTRATION.AWAITING_COUNTERPART_ACTION.SUBMITTED',
        expectedTitle: 'i18n.detail.info-banner.business-partner.title.NEW_REGISTRATION.AWAITING_COUNTERPART_ACTION.SUBMITTED',
      },
      {
        state: StateEnum.ReadyForUserAction,
        status: ApplicationStatus.CustomerReviewRequested,
        expectedBannerType: 'warning',
        expectedDescription: 'i18n.detail.info-banner.business-partner.description.NEW_REGISTRATION.READY_FOR_USER_ACTION.CUSTOMER_REVIEW_REQUESTED',
        expectedTitle: 'i18n.detail.info-banner.business-partner.title.NEW_REGISTRATION.READY_FOR_USER_ACTION.CUSTOMER_REVIEW_REQUESTED',
      },
      {
        state: StateEnum.ReadyForUserAction,
        status: ApplicationStatus.AwaitingCustomerAction,
        expectedBannerType: 'warning',
        expectedDescription: 'i18n.detail.info-banner.business-partner.description.NEW_REGISTRATION.READY_FOR_USER_ACTION.AWAITING_CUSTOMER_ACTION',
        expectedTitle: 'i18n.detail.info-banner.business-partner.title.NEW_REGISTRATION.READY_FOR_USER_ACTION.AWAITING_CUSTOMER_ACTION',
      },
      {
        state: StateEnum.PreconditionsNotMet,
        status: ApplicationStatus.AwaitingPayment,
        expectedBannerType: 'warning',
        expectedDescription: 'i18n.detail.info-banner.business-partner.description.NEW_REGISTRATION.PRECONDITIONS_NOT_MET.AWAITING_PAYMENT',
        expectedTitle: 'i18n.detail.info-banner.business-partner.title.NEW_REGISTRATION.PRECONDITIONS_NOT_MET.AWAITING_PAYMENT',
      },
      {
        state: StateEnum.AwaitingCounterpartAction,
        status: ApplicationStatus.ReadyForApproval,
        expectedBannerType: 'info',
        expectedDescription: 'i18n.detail.info-banner.business-partner.description.NEW_REGISTRATION.AWAITING_COUNTERPART_ACTION.READY_FOR_APPROVAL',
        expectedTitle: 'i18n.detail.info-banner.business-partner.title.NEW_REGISTRATION.AWAITING_COUNTERPART_ACTION.READY_FOR_APPROVAL',
      },
      {
        state: StateEnum.ReadyForUserAction,
        status: ApplicationStatus.FinalReworkRequested,
        expectedBannerType: 'warning',
        expectedDescription: 'i18n.detail.info-banner.business-partner.description.NEW_REGISTRATION.READY_FOR_USER_ACTION.FINAL_REWORK_REQUESTED',
        expectedTitle: 'i18n.detail.info-banner.business-partner.title.NEW_REGISTRATION.READY_FOR_USER_ACTION.FINAL_REWORK_REQUESTED',
      },
      {
        state: StateEnum.Approved,
        status: ApplicationStatus.Approved,
        expectedBannerType: 'positive',
        expectedDescription: 'i18n.detail.info-banner.business-partner.description.NEW_REGISTRATION.APPROVED.APPROVED',
        expectedTitle: 'i18n.detail.info-banner.business-partner.title.NEW_REGISTRATION.APPROVED.APPROVED',
      },
    ])(
      'should return correct info banner ($expectedBannerType) when state is $state and status $status and authorized as business partner',
      fakeAsync(({ state, status, expectedBannerType, expectedDescription, expectedTitle }: any) => {
        const mockProgressBanner: ProgressBannerDto = {
          state: state,
          applicationStatus: status,
        };
        fakeDetailStore.progressBanner.set(mockProgressBanner);
        fakeAuthorizationService.isAuthorizedAsEmployee.mockReturnValue(of(false));
        fakeAuthorizationService.getAuthorizedBusinessPartnerId.mockReturnValue(of('12345'));

        bannerConfigService = TestBed.inject(ProgressBannerConfigService);
        const result = bannerConfigService.getInfoBannerConfig();

        // Wait for the async subscription to complete
        tick();
        const bannerConfig = result()!;
        expect(bannerConfig).toBeDefined();
        expect(bannerConfig.state).toBe(expectedBannerType);
        expect(bannerConfig.i18n).toBe(expectedDescription);
        expect(bannerConfig.title?.i18n).toBe(expectedTitle);
      }),
    );

    it('should return the audit pending info banner for a business partner', fakeAsync((): void => {
      const mockProgressBanner: ProgressBannerDto = {
        state: StateEnum.PreconditionsNotMet,
        applicationStatus: ApplicationStatus.AwaitingPayment,
        requirementsNotMetReason: ProgressBannerDto.RequirementsNotMetReasonEnum.AuditPending,
      };
      fakeDetailStore.progressBanner.set(mockProgressBanner);
      fakeAuthorizationService.isAuthorizedAsEmployee.mockReturnValue(of(false));
      fakeAuthorizationService.getAuthorizedBusinessPartnerId.mockReturnValue(of('12345'));

      bannerConfigService = TestBed.inject(ProgressBannerConfigService);
      const result = bannerConfigService.getInfoBannerConfig();

      tick();
      const bannerConfig = result()!;
      expect(bannerConfig.state).toBe('warning');
      expect(bannerConfig.i18n).toBe('i18n.detail.info-banner.business-partner.description.NEW_REGISTRATION.PRECONDITIONS_NOT_MET.AWAITING_PAYMENT.AUDIT_PENDING');
      expect(bannerConfig.title?.i18n).toBe('i18n.detail.info-banner.business-partner.title.NEW_REGISTRATION.PRECONDITIONS_NOT_MET.AWAITING_PAYMENT.AUDIT_PENDING');
    }));

    it('should return null when progressBanner is null', (): void => {
      fakeDetailStore.progressBanner.set(null);

      bannerConfigService = TestBed.inject(ProgressBannerConfigService);
      const result = bannerConfigService.getInfoBannerConfig();

      expect(result()).toBeNull();
    });

    it('should return null when user is neither employee nor business partner', (): void => {
      const mockProgressBanner: ProgressBannerDto = {
        state: StateEnum.ReadyForUserAction,
        applicationStatus: ApplicationStatus.Draft,
      };
      fakeDetailStore.progressBanner.set(mockProgressBanner);
      fakeAuthorizationService.isAuthorizedAsEmployee.mockReturnValue(of(false));
      fakeAuthorizationService.getAuthorizedBusinessPartnerId.mockReturnValue(of(null));

      bannerConfigService = TestBed.inject(ProgressBannerConfigService);
      const result = bannerConfigService.getInfoBannerConfig();

      expect(result()).toBeNull();
    });

    it('should return critical banner when state is Cancelled and authorized as business partner', fakeAsync((): void => {
      const mockTranslatedDescription = 'Application has been cancelled';
      const mockProgressBanner: ProgressBannerDto = {
        state: StateEnum.Canceled,
        applicationStatus: ApplicationStatus.Cancelled,
        comment: mockTranslatedDescription,
      };

      fakeDetailStore.progressBanner.set(mockProgressBanner);
      fakeAuthorizationService.isAuthorizedAsEmployee.mockReturnValue(of(false));
      fakeAuthorizationService.getAuthorizedBusinessPartnerId.mockReturnValue(of('12345'));
      jest.spyOn(translateService, 'stream').mockReturnValue(of(mockTranslatedDescription));

      bannerConfigService = TestBed.inject(ProgressBannerConfigService);
      const result = bannerConfigService.getInfoBannerConfig();

      // Wait for the async subscription to complete
      tick();
      const bannerConfig = result()!;
      expect(bannerConfig).toBeDefined();
      expect(bannerConfig.state).toBe('critical');
      expect(bannerConfig.i18n).toBe(mockTranslatedDescription);
      expect(bannerConfig.title?.i18n).toBe('i18n.detail.info-banner.business-partner.title.NEW_REGISTRATION.CANCELED.CANCELLED');
      expect(translateService.stream).toHaveBeenCalledWith('i18n.detail.info-banner.business-partner.description.NEW_REGISTRATION.CANCELED.CANCELLED', {
        comments: mockTranslatedDescription,
      });
    }));

    it('should return warning banner with link when AwaitingCustomerAction status and authorized as business partner', fakeAsync((): void => {
      const mockProgressBanner: ProgressBannerDto = {
        state: StateEnum.PreconditionsNotMet,
        applicationStatus: ApplicationStatus.AwaitingCustomerAction,
      };
      fakeDetailStore.progressBanner.set(mockProgressBanner);
      fakeAuthorizationService.isAuthorizedAsEmployee.mockReturnValue(of(false));
      fakeAuthorizationService.getAuthorizedBusinessPartnerId.mockReturnValue(of('12345'));

      bannerConfigService = TestBed.inject(ProgressBannerConfigService);
      const result = bannerConfigService.getInfoBannerConfig();

      // Wait for the async subscription to complete
      tick();
      const bannerConfig = result()!;
      expect(bannerConfig).toBeDefined();
      expect(bannerConfig.state).toBe('warning');
      expect(bannerConfig.i18n).toBe('i18n.detail.info-banner.business-partner.description.NEW_REGISTRATION.PRECONDITIONS_NOT_MET.AWAITING_CUSTOMER_ACTION');
      expect(bannerConfig.title?.i18n).toBe('i18n.detail.info-banner.business-partner.title.NEW_REGISTRATION.PRECONDITIONS_NOT_MET.AWAITING_CUSTOMER_ACTION');
      expect(bannerConfig.link).toBeDefined();
      expect(bannerConfig.link?.i18n).toBe('i18n.detail.info-banner.business-partner.description.NEW_REGISTRATION.PRECONDITIONS_NOT_MET.AWAITING_CUSTOMER_ACTION.link');
    }));

    it('should open dialog when link handler is called when AwaitingCustomerAction status and authorized as business partner', fakeAsync((): void => {
      const mockProgressBanner: ProgressBannerDto = {
        state: StateEnum.PreconditionsNotMet,
        applicationStatus: ApplicationStatus.AwaitingCustomerAction,
      };
      fakeDetailStore.progressBanner.set(mockProgressBanner);
      fakeAuthorizationService.isAuthorizedAsEmployee.mockReturnValue(of(false));
      fakeAuthorizationService.getAuthorizedBusinessPartnerId.mockReturnValue(of('12345'));

      bannerConfigService = TestBed.inject(ProgressBannerConfigService);
      const result = bannerConfigService.getInfoBannerConfig();
      // Wait for the async subscription to complete
      tick();
      const bannerConfig = result()!;
      bannerConfig.link?.handler?.();

      expect(dialogService.open).toHaveBeenCalledWith(
        expect.anything(),
        expect.objectContaining({
          title: { i18n: 'i18n.further-info.dialog.title' },
          hideCloseHeaderButton: false,
        }),
      );
    }));

    it('should return banner with two placeholders when CustomerReviewRequested status and authorized as business partner', fakeAsync((): void => {
      const mockTranslatedDescription = 'Translated description with placeholders';
      const comment = 'Please review the documents';
      const mockProgressBanner: ProgressBannerDto = {
        state: StateEnum.PreconditionsNotMet,
        applicationStatus: ApplicationStatus.CustomerReviewRequested,
        comment: comment,
        missingDocuments: [DocumentType.MarkImage, DocumentType.ExtractOfCommercialRegister],
      };
      fakeDetailStore.progressBanner.set(mockProgressBanner);
      fakeAuthorizationService.isAuthorizedAsEmployee.mockReturnValue(of(false));
      fakeAuthorizationService.getAuthorizedBusinessPartnerId.mockReturnValue(of('12345'));
      jest
        .spyOn(translateService, 'stream')
        .mockReturnValueOnce(of('MARK_IMAGE'))
        .mockReturnValueOnce(of('EXTRACT_OF_COMMERCIAL_REGISTER'))
        .mockReturnValueOnce(of(mockTranslatedDescription));
      bannerConfigService = TestBed.inject(ProgressBannerConfigService);
      const result = bannerConfigService.getInfoBannerConfig();

      // Wait for the async subscription to complete
      tick();
      const bannerConfig = result()!;
      expect(bannerConfig).toBeDefined();
      expect(bannerConfig.state).toBe('warning');
      expect(bannerConfig.i18n).toBe(mockTranslatedDescription);
      expect(bannerConfig.title?.i18n).toBe('i18n.detail.info-banner.business-partner.title.NEW_REGISTRATION.PRECONDITIONS_NOT_MET.CUSTOMER_REVIEW_REQUESTED');
      expect(translateService.stream).toHaveBeenCalledWith(
        'i18n.detail.info-banner.business-partner.description.NEW_REGISTRATION.PRECONDITIONS_NOT_MET.CUSTOMER_REVIEW_REQUESTED',
        {
          comments: comment,
          documents: 'MARK_IMAGE, EXTRACT_OF_COMMERCIAL_REGISTER',
        },
      );
    }));

    it('should return banner with two placeholders when FinalReworkRequested status and authorized as business partner', fakeAsync((): void => {
      const mockTranslatedDescription = 'Translated description';
      const comment = 'Final changes needed';
      const mockProgressBanner: ProgressBannerDto = {
        state: StateEnum.PreconditionsNotMet,
        applicationStatus: ApplicationStatus.FinalReworkRequested,
        comment: comment,
        missingDocuments: [DocumentType.MarkImage, DocumentType.PhysicalMarkImage],
      };
      fakeDetailStore.progressBanner.set(mockProgressBanner);
      fakeAuthorizationService.isAuthorizedAsEmployee.mockReturnValue(of(false));
      fakeAuthorizationService.getAuthorizedBusinessPartnerId.mockReturnValue(of('123'));
      jest
        .spyOn(translateService, 'stream')
        .mockReturnValueOnce(of('MARK_IMAGE'))
        .mockReturnValueOnce(of('PHYSICAL_MARK_IMAGE'))
        .mockReturnValueOnce(of(mockTranslatedDescription));

      bannerConfigService = TestBed.inject(ProgressBannerConfigService);
      const result = bannerConfigService.getInfoBannerConfig();

      // Wait for the async subscription to complete
      tick();
      const bannerConfig = result()!;
      expect(bannerConfig).toBeDefined();
      expect(bannerConfig.state).toBe('warning');
      expect(bannerConfig.i18n).toBe(mockTranslatedDescription);
      expect(bannerConfig.title?.i18n).toBe('i18n.detail.info-banner.business-partner.title.NEW_REGISTRATION.PRECONDITIONS_NOT_MET.FINAL_REWORK_REQUESTED');
      expect(translateService.stream).toHaveBeenCalledWith('i18n.detail.info-banner.business-partner.description.document.MARK_IMAGE');
      expect(translateService.stream).toHaveBeenCalledWith('i18n.detail.info-banner.business-partner.description.document.PHYSICAL_MARK_IMAGE');
      expect(translateService.stream).toHaveBeenCalledWith('i18n.detail.info-banner.business-partner.description.NEW_REGISTRATION.PRECONDITIONS_NOT_MET.FINAL_REWORK_REQUESTED', {
        comments: comment,
        documents: 'MARK_IMAGE, PHYSICAL_MARK_IMAGE',
      });
    }));

    it('should handle empty missingDocuments array when authorized as business partner and missingDocuments empty', fakeAsync((): void => {
      const mockTranslatedDescription = 'Missing documents because of skill';
      const mockProgressBanner: ProgressBannerDto = {
        state: StateEnum.PreconditionsNotMet,
        applicationStatus: ApplicationStatus.CustomerReviewRequested,
        comment: mockTranslatedDescription,
        missingDocuments: [],
      };
      fakeDetailStore.progressBanner.set(mockProgressBanner);
      fakeAuthorizationService.isAuthorizedAsEmployee.mockReturnValue(of(false));
      fakeAuthorizationService.getAuthorizedBusinessPartnerId.mockReturnValue(of('12345'));
      jest.spyOn(translateService, 'stream').mockReturnValue(of(mockTranslatedDescription));

      bannerConfigService = TestBed.inject(ProgressBannerConfigService);
      const result = bannerConfigService.getInfoBannerConfig();

      // Wait for the async subscription to complete
      tick();
      const bannerConfig = result()!;
      expect(bannerConfig).toBeDefined();
      expect(bannerConfig.state).toBe('warning');
      expect(bannerConfig.i18n).toBe(mockTranslatedDescription);
      expect(bannerConfig.title?.i18n).toBe('i18n.detail.info-banner.business-partner.title.NEW_REGISTRATION.PRECONDITIONS_NOT_MET.CUSTOMER_REVIEW_REQUESTED');
      expect(translateService.stream).toHaveBeenCalledWith(
        'i18n.detail.info-banner.business-partner.description.NEW_REGISTRATION.PRECONDITIONS_NOT_MET.CUSTOMER_REVIEW_REQUESTED',
        {
          comments: mockTranslatedDescription,
          documents: '',
        },
      );
    }));
  });

  describe('info banner config with further info modal link for NEW_REGISTRATION AWAITING_CUSTOMER_ACTION READY_FOR_USER_ACTION as business partner', (): void => {
    beforeEach((): void => {
      fakeAuthorizationService.isAuthorizedAsEmployee.mockReturnValue(of(false));
      fakeAuthorizationService.getAuthorizedBusinessPartnerId.mockReturnValue(of('12345'));
    });

    it('should return warning banner with further info modal link when applicationStatus is AWAITING_CUSTOMER_ACTION, applicationType is NEW_REGISTRATION, actor is business-partner and bannerState is READY_FOR_USER_ACTION', fakeAsync((): void => {
      const mockProgressBanner: ProgressBannerDto = {
        state: StateEnum.ReadyForUserAction,
        applicationStatus: ApplicationStatus.AwaitingCustomerAction,
      };
      fakeDetailStore.progressBanner.set(mockProgressBanner);
      fakeDetailStore.applicationDetails.set({ applicationType: ApplicationType.NewRegistration });

      bannerConfigService = TestBed.inject(ProgressBannerConfigService);
      const result = bannerConfigService.getInfoBannerConfig();

      tick();
      const bannerConfig = result()!;
      expect(bannerConfig).toBeDefined();
      expect(bannerConfig.state).toBe('warning');
      expect(bannerConfig.title?.i18n).toBe('i18n.detail.info-banner.business-partner.title.NEW_REGISTRATION.READY_FOR_USER_ACTION.AWAITING_CUSTOMER_ACTION');
      expect(bannerConfig.i18n).toBe('i18n.detail.info-banner.business-partner.description.NEW_REGISTRATION.READY_FOR_USER_ACTION.AWAITING_CUSTOMER_ACTION');
      expect(bannerConfig.link?.i18n).toBe('i18n.detail.info-banner.business-partner.description.NEW_REGISTRATION.READY_FOR_USER_ACTION.AWAITING_CUSTOMER_ACTION.link');
      expect(bannerConfig.link?.handler).toBeDefined();
    }));

    it('should open the further info dialog when the link handler is called', fakeAsync((): void => {
      const mockProgressBanner: ProgressBannerDto = {
        state: StateEnum.ReadyForUserAction,
        applicationStatus: ApplicationStatus.AwaitingCustomerAction,
      };
      fakeDetailStore.progressBanner.set(mockProgressBanner);
      fakeDetailStore.applicationDetails.set({ applicationType: ApplicationType.NewRegistration });

      bannerConfigService = TestBed.inject(ProgressBannerConfigService);
      const result = bannerConfigService.getInfoBannerConfig();

      tick();
      const bannerConfig = result()!;
      bannerConfig.link?.handler?.();

      expect(fakeDialogService.open).toHaveBeenCalledWith(FurtherInfoDialogComponent, expect.objectContaining({ title: { i18n: 'i18n.further-info.dialog.title' } }));
    }));

    it('should not use the further info modal link when applicationStatus is not AWAITING_CUSTOMER_ACTION', fakeAsync((): void => {
      const mockProgressBanner: ProgressBannerDto = {
        state: StateEnum.ReadyForUserAction,
        applicationStatus: ApplicationStatus.Draft,
      };
      fakeDetailStore.progressBanner.set(mockProgressBanner);
      fakeDetailStore.applicationDetails.set({ applicationType: ApplicationType.NewRegistration });

      bannerConfigService = TestBed.inject(ProgressBannerConfigService);
      const result = bannerConfigService.getInfoBannerConfig();

      tick();
      const bannerConfig = result()!;
      expect(bannerConfig.link).toBeUndefined();
    }));

    it('should not use the further info modal link when applicationType is not NEW_REGISTRATION', fakeAsync((): void => {
      const mockProgressBanner: ProgressBannerDto = {
        state: StateEnum.ReadyForUserAction,
        applicationStatus: ApplicationStatus.AwaitingCustomerAction,
      };
      fakeDetailStore.progressBanner.set(mockProgressBanner);
      fakeDetailStore.applicationDetails.set({ applicationType: ApplicationType.Renewal });

      bannerConfigService = TestBed.inject(ProgressBannerConfigService);
      const result = bannerConfigService.getInfoBannerConfig();

      tick();
      const bannerConfig = result()!;
      expect(bannerConfig.link).toBeUndefined();
    }));

    it('should not use the further info modal link when actor is employee instead of business-partner', fakeAsync((): void => {
      fakeAuthorizationService.isAuthorizedAsEmployee.mockReturnValue(of(true));
      fakeAuthorizationService.getAuthorizedBusinessPartnerId.mockReturnValue(of(null));

      const mockProgressBanner: ProgressBannerDto = {
        state: StateEnum.ReadyForUserAction,
        applicationStatus: ApplicationStatus.AwaitingCustomerAction,
      };
      fakeDetailStore.progressBanner.set(mockProgressBanner);
      fakeDetailStore.applicationDetails.set({ applicationType: ApplicationType.NewRegistration });

      bannerConfigService = TestBed.inject(ProgressBannerConfigService);
      const result = bannerConfigService.getInfoBannerConfig();

      tick();
      const bannerConfig = result()!;
      expect(bannerConfig.link).toBeUndefined();
    }));

    it('should not use the further info modal link when bannerState is not READY_FOR_USER_ACTION', fakeAsync((): void => {
      const mockProgressBanner: ProgressBannerDto = {
        state: StateEnum.AwaitingCounterpartAction,
        applicationStatus: ApplicationStatus.AwaitingCustomerAction,
      };
      fakeDetailStore.progressBanner.set(mockProgressBanner);
      fakeDetailStore.applicationDetails.set({ applicationType: ApplicationType.NewRegistration });

      bannerConfigService = TestBed.inject(ProgressBannerConfigService);
      const result = bannerConfigService.getInfoBannerConfig();

      tick();
      const bannerConfig = result()!;
      expect(bannerConfig.link).toBeUndefined();
    }));
  });

  describe('info banner config with input-scs link for DRAFT status (PURCHASE_LICENCE / ADDITIONAL_LICENCE_FOR_TRADING_IN_BANKING)', (): void => {
    let windowOpenSpy: jest.SpyInstance;

    beforeEach((): void => {
      fakeAuthorizationService.isAuthorizedAsEmployee.mockReturnValue(of(false));
      fakeAuthorizationService.getAuthorizedBusinessPartnerId.mockReturnValue(of('12345'));
      windowOpenSpy = jest.spyOn(window, 'open').mockImplementation();
      jest.spyOn(translateService, 'instant').mockImplementation((key: string | string[]) => {
        if (typeof key === 'string' && (key.endsWith('.PURCHASE_LICENCE') || key.endsWith('.ADDITIONAL_LICENCE_FOR_TRADING_IN_BANKING'))) {
          return 'translated';
        }
        return key as string;
      });
    });

    afterEach((): void => {
      windowOpenSpy.mockRestore();
    });

    it.each([['PURCHASE_LICENCE'], ['ADDITIONAL_LICENCE_FOR_TRADING_IN_BANKING']])(
      'should return warning banner with input-scs link for NEW_REGISTRATION DRAFT and registrationDetailType %s',
      fakeAsync((registrationDetailType: string): void => {
        const mockProgressBanner: ProgressBannerDto = {
          state: StateEnum.PreconditionsNotMet,
          applicationStatus: ApplicationStatus.Draft,
        };
        fakeDetailStore.progressBanner.set(mockProgressBanner);
        fakeDetailStore.applicationDetails.set({ applicationType: ApplicationType.NewRegistration, registrationDetailType });

        bannerConfigService = TestBed.inject(ProgressBannerConfigService);
        const result = bannerConfigService.getInfoBannerConfig();

        tick();
        const bannerConfig = result()!;
        expect(bannerConfig.state).toBe('warning');
        expect(bannerConfig.i18n).toBe(`i18n.detail.info-banner.business-partner.description.NEW_REGISTRATION.PRECONDITIONS_NOT_MET.DRAFT.${registrationDetailType}`);
        expect(bannerConfig.link).toBeDefined();
        expect(bannerConfig.link?.i18n).toBe(`i18n.detail.info-banner.business-partner.description.NEW_REGISTRATION.PRECONDITIONS_NOT_MET.DRAFT.${registrationDetailType}.link`);
      }),
    );

    it('should return warning banner with input-scs link for RENEWAL DRAFT and registrationDetailType PURCHASE_LICENCE', fakeAsync((): void => {
      const mockProgressBanner: ProgressBannerDto = {
        state: StateEnum.PreconditionsNotMet,
        applicationStatus: ApplicationStatus.Draft,
      };
      fakeDetailStore.progressBanner.set(mockProgressBanner);
      fakeDetailStore.applicationDetails.set({ applicationType: ApplicationType.Renewal, registrationDetailType: 'PURCHASE_LICENCE' });

      bannerConfigService = TestBed.inject(ProgressBannerConfigService);
      const result = bannerConfigService.getInfoBannerConfig();

      tick();
      const bannerConfig = result()!;
      expect(bannerConfig.link).toBeDefined();
      expect(bannerConfig.link?.i18n).toBe('i18n.detail.info-banner.business-partner.description.RENEWAL.PRECONDITIONS_NOT_MET.DRAFT.PURCHASE_LICENCE.link');
    }));

    it('should not add an input-scs link for NEW_REGISTRATION DRAFT and other registration detail types', fakeAsync((): void => {
      const mockProgressBanner: ProgressBannerDto = {
        state: StateEnum.PreconditionsNotMet,
        applicationStatus: ApplicationStatus.Draft,
      };
      fakeDetailStore.progressBanner.set(mockProgressBanner);
      fakeDetailStore.applicationDetails.set({ applicationType: ApplicationType.NewRegistration, registrationDetailType: 'ASSAYERS_MARK' });

      bannerConfigService = TestBed.inject(ProgressBannerConfigService);
      const result = bannerConfigService.getInfoBannerConfig();

      tick();
      const bannerConfig = result()!;
      expect(bannerConfig.link).toBeUndefined();
    }));

    it('should redirect to input-scs with correlationId, back and registrationDetailType when the link handler is called', fakeAsync((): void => {
      const mockProgressBanner: ProgressBannerDto = {
        state: StateEnum.PreconditionsNotMet,
        applicationStatus: ApplicationStatus.Draft,
      };
      fakeDetailStore.progressBanner.set(mockProgressBanner);
      fakeDetailStore.applicationDetails.set({ applicationType: ApplicationType.NewRegistration, registrationDetailType: 'PURCHASE_LICENCE' });

      bannerConfigService = TestBed.inject(ProgressBannerConfigService);
      const result = bannerConfigService.getInfoBannerConfig();

      tick();
      const bannerConfig = result()!;
      bannerConfig.link?.handler?.();

      expect(windowOpenSpy).toHaveBeenCalledWith(expect.stringContaining('https://input-service.example.com/views/application-inputs?correlationId=test-app-id-123'), '_self');
      expect(windowOpenSpy).toHaveBeenCalledWith(expect.stringContaining('registrationDetailType=PURCHASE_LICENCE'), '_self');
    }));
  });

  describe('info banner config for RENEWAL application type as business partner', (): void => {
    beforeEach((): void => {
      fakeDetailStore.applicationDetails.set({ applicationType: ApplicationType.Renewal });
      fakeAuthorizationService.isAuthorizedAsEmployee.mockReturnValue(of(false));
      fakeAuthorizationService.getAuthorizedBusinessPartnerId.mockReturnValue(of('12345'));
    });

    it.each([
      {
        state: StateEnum.PreconditionsNotMet,
        status: ApplicationStatus.Draft,
        expectedBannerType: 'warning',
        expectedDescription: 'i18n.detail.info-banner.business-partner.description.RENEWAL.PRECONDITIONS_NOT_MET.DRAFT',
        expectedTitle: 'i18n.detail.info-banner.business-partner.title.RENEWAL.PRECONDITIONS_NOT_MET.DRAFT',
      },
      {
        state: StateEnum.ReadyForUserAction,
        status: ApplicationStatus.Draft,
        expectedBannerType: 'warning',
        expectedDescription: 'i18n.detail.info-banner.business-partner.description.RENEWAL.READY_FOR_USER_ACTION.DRAFT',
        expectedTitle: 'i18n.detail.info-banner.business-partner.title.RENEWAL.READY_FOR_USER_ACTION.DRAFT',
      },
      {
        state: StateEnum.AwaitingCounterpartAction,
        status: ApplicationStatus.Submitted,
        expectedBannerType: 'info',
        expectedDescription: 'i18n.detail.info-banner.business-partner.description.RENEWAL.AWAITING_COUNTERPART_ACTION.SUBMITTED',
        expectedTitle: 'i18n.detail.info-banner.business-partner.title.RENEWAL.AWAITING_COUNTERPART_ACTION.SUBMITTED',
      },
      {
        state: StateEnum.ReadyForUserAction,
        status: ApplicationStatus.CustomerReviewRequested,
        expectedBannerType: 'warning',
        expectedDescription: 'i18n.detail.info-banner.business-partner.description.RENEWAL.READY_FOR_USER_ACTION.CUSTOMER_REVIEW_REQUESTED',
        expectedTitle: 'i18n.detail.info-banner.business-partner.title.RENEWAL.READY_FOR_USER_ACTION.CUSTOMER_REVIEW_REQUESTED',
      },
      {
        state: StateEnum.PreconditionsNotMet,
        status: ApplicationStatus.AwaitingPayment,
        expectedBannerType: 'warning',
        expectedDescription: 'i18n.detail.info-banner.business-partner.description.RENEWAL.PRECONDITIONS_NOT_MET.AWAITING_PAYMENT',
        expectedTitle: 'i18n.detail.info-banner.business-partner.title.RENEWAL.PRECONDITIONS_NOT_MET.AWAITING_PAYMENT',
      },
    ])(
      'should return correct RENEWAL info banner ($expectedBannerType) when state is $state and status $status',
      fakeAsync(({ state, status, expectedBannerType, expectedDescription, expectedTitle }: any) => {
        const mockProgressBanner: ProgressBannerDto = {
          state: state,
          applicationStatus: status,
        };
        fakeDetailStore.progressBanner.set(mockProgressBanner);

        bannerConfigService = TestBed.inject(ProgressBannerConfigService);
        const result = bannerConfigService.getInfoBannerConfig();

        tick();
        const bannerConfig = result()!;
        expect(bannerConfig).toBeDefined();
        expect(bannerConfig.state).toBe(expectedBannerType);
        expect(bannerConfig.i18n).toBe(expectedDescription);
        expect(bannerConfig.title?.i18n).toBe(expectedTitle);
      }),
    );

    it('should return positive banner with validity date when RENEWAL APPROVED', fakeAsync((): void => {
      const mockTranslatedDescription = 'Renewal approved until 2026-01-01';
      fakeDetailStore.applicationDetails.set({ applicationType: ApplicationType.Renewal, registrationDetailType: 'RESPONSIBILITY_MARK' });
      const mockProgressBanner: ProgressBannerDto = {
        state: StateEnum.Approved,
        applicationStatus: ApplicationStatus.Approved,
        expiresOn: '2026-01-01',
      };
      fakeDetailStore.progressBanner.set(mockProgressBanner);
      jest.spyOn(translateService, 'stream').mockReturnValue(of(mockTranslatedDescription));

      bannerConfigService = TestBed.inject(ProgressBannerConfigService);
      const result = bannerConfigService.getInfoBannerConfig();

      tick();
      const bannerConfig = result()!;
      expect(bannerConfig).toBeDefined();
      expect(bannerConfig.state).toBe('positive');
      expect(bannerConfig.i18n).toBe(mockTranslatedDescription);
      expect(bannerConfig.title?.i18n).toBe('i18n.detail.info-banner.business-partner.title.RENEWAL.APPROVED.APPROVED');
      expect(translateService.stream).toHaveBeenCalledWith('i18n.detail.info-banner.business-partner.description.RENEWAL.APPROVED.APPROVED', {
        registrationDetailType: 'i18n.detail.info-banner.registration-type-name.RESPONSIBILITY_MARK',
        validityDate: '01.01.2026',
      });
    }));

    it('should return critical banner with comment when RENEWAL CANCELLED', fakeAsync((): void => {
      const mockTranslatedDescription = 'Renewal was cancelled';
      const comment = 'Cancelled by employee';
      const mockProgressBanner: ProgressBannerDto = {
        state: StateEnum.Canceled,
        applicationStatus: ApplicationStatus.Cancelled,
        comment: comment,
      };
      fakeDetailStore.progressBanner.set(mockProgressBanner);
      jest.spyOn(translateService, 'stream').mockReturnValue(of(mockTranslatedDescription));

      bannerConfigService = TestBed.inject(ProgressBannerConfigService);
      const result = bannerConfigService.getInfoBannerConfig();

      tick();
      const bannerConfig = result()!;
      expect(bannerConfig).toBeDefined();
      expect(bannerConfig.state).toBe('critical');
      expect(bannerConfig.i18n).toBe(mockTranslatedDescription);
      expect(bannerConfig.title?.i18n).toBe('i18n.detail.info-banner.business-partner.title.RENEWAL.CANCELED.CANCELLED');
      expect(translateService.stream).toHaveBeenCalledWith('i18n.detail.info-banner.business-partner.description.RENEWAL.CANCELED.CANCELLED', {
        comments: comment,
      });
    }));

    it('should return banner with two placeholders when RENEWAL CustomerReviewRequested', fakeAsync((): void => {
      const mockTranslatedDescription = 'Review requested with docs';
      const comment = 'Please fix documents';
      const mockProgressBanner: ProgressBannerDto = {
        state: StateEnum.PreconditionsNotMet,
        applicationStatus: ApplicationStatus.CustomerReviewRequested,
        comment: comment,
        missingDocuments: [DocumentType.MarkImage],
      };
      fakeDetailStore.progressBanner.set(mockProgressBanner);
      jest.spyOn(translateService, 'stream').mockReturnValueOnce(of('MARK_IMAGE')).mockReturnValueOnce(of(mockTranslatedDescription));

      bannerConfigService = TestBed.inject(ProgressBannerConfigService);
      const result = bannerConfigService.getInfoBannerConfig();

      tick();
      const bannerConfig = result()!;
      expect(bannerConfig).toBeDefined();
      expect(bannerConfig.state).toBe('warning');
      expect(bannerConfig.title?.i18n).toBe('i18n.detail.info-banner.business-partner.title.RENEWAL.PRECONDITIONS_NOT_MET.CUSTOMER_REVIEW_REQUESTED');
      expect(translateService.stream).toHaveBeenCalledWith('i18n.detail.info-banner.business-partner.description.RENEWAL.PRECONDITIONS_NOT_MET.CUSTOMER_REVIEW_REQUESTED', {
        comments: comment,
        documents: 'MARK_IMAGE',
      });
    }));
  });

  describe('banner texts with German translations for registration types', (): void => {
    beforeEach((): void => {
      fakeAuthorizationService.isAuthorizedAsEmployee.mockReturnValue(of(false));
      fakeAuthorizationService.getAuthorizedBusinessPartnerId.mockReturnValue(of('12345'));
      translateService.setTranslation('de', deTranslations);
    });

    it.each([
      ['RESPONSIBILITY_MARK', 'Ihr Gesuch wurde genehmigt und Ihre Verantwortlichkeitsmarke wird erneuert! Neues Gültigkeitsdatum: 23.10.2046'],
      ['COLLECTIVE_RESPONSIBILITY_MARK', 'Ihr Gesuch wurde genehmigt und Ihre Kollektivverantwortlichkeitsmarke wird erneuert! Neues Gültigkeitsdatum: 23.10.2046'],
      [
        'INDIVIDUAL_MELTERS_LICENCE',
        'Ihr Gesuch wurde genehmigt und Ihre individuelle Schmelzbewilligung inklusive Ihrer Zeichen werden erneuert! Neues Gültigkeitsdatum: 23.10.2046',
      ],
      ['MELTERS_LICENCE', 'Ihr Gesuch wurde genehmigt und Ihre Schmelzbewilligung wird erneuert! Neues Gültigkeitsdatum: 23.10.2046'],
      ['PURCHASE_LICENCE', 'Ihr Gesuch wurde genehmigt und Ihre Bewilligung wird erneuert. Neues Gültigkeitsdatum: 23.10.2046'],
    ])(
      'should show the approved renewal text with the registration type and the validity date in dd.MM.yyyy for %s',
      fakeAsync((registrationDetailType: string, expectedText: string): void => {
        fakeDetailStore.applicationDetails.set({ applicationType: ApplicationType.Renewal, registrationDetailType });
        fakeDetailStore.progressBanner.set({ state: StateEnum.Approved, applicationStatus: ApplicationStatus.Approved, expiresOn: '2046-10-23' });

        bannerConfigService = TestBed.inject(ProgressBannerConfigService);
        const result = bannerConfigService.getInfoBannerConfig();

        tick();
        expect(result()!.i18n).toBe(expectedText);
      }),
    );

    it('should show the collective renewal draft banner with the collective wording', fakeAsync((): void => {
      fakeDetailStore.applicationDetails.set({ applicationType: ApplicationType.Renewal, registrationDetailType: 'COLLECTIVE_RESPONSIBILITY_MARK' });
      fakeDetailStore.progressBanner.set({ state: StateEnum.PreconditionsNotMet, applicationStatus: ApplicationStatus.Draft });

      bannerConfigService = TestBed.inject(ProgressBannerConfigService);
      const result = bannerConfigService.getInfoBannerConfig();

      tick();
      expect(result()!.i18n).toBe('i18n.detail.info-banner.business-partner.description.RENEWAL.PRECONDITIONS_NOT_MET.DRAFT.COLLECTIVE_RESPONSIBILITY_MARK');
    }));

    it('should name the collective responsibility mark in the deletion approved banner', fakeAsync((): void => {
      fakeDetailStore.applicationDetails.set({ applicationType: ApplicationType.Deletion, registrationDetailType: 'COLLECTIVE_RESPONSIBILITY_MARK' });
      fakeDetailStore.progressBanner.set({ state: StateEnum.Approved, applicationStatus: ApplicationStatus.Approved });

      bannerConfigService = TestBed.inject(ProgressBannerConfigService);
      const result = bannerConfigService.getInfoBannerConfig();

      tick();
      expect(result()!.i18n).toBe('Ihr Gesuch zur Löschung wurde genehmigt und Ihre Kollektivverantwortlichkeitsmarke wird deaktiviert!');
    }));

    it("should show the individual melter's licence wording in the renewal draft banner", fakeAsync((): void => {
      fakeDetailStore.applicationDetails.set({ applicationType: ApplicationType.Renewal, registrationDetailType: 'INDIVIDUAL_MELTERS_LICENCE' });
      fakeDetailStore.progressBanner.set({ state: StateEnum.PreconditionsNotMet, applicationStatus: ApplicationStatus.Draft });

      bannerConfigService = TestBed.inject(ProgressBannerConfigService);
      const result = bannerConfigService.getInfoBannerConfig();

      tick();
      expect(translateService.instant(result()!.i18n)).toBe(
        'Willkommen in Ihrem Gesuch!\nFür die Erneuerung Ihrer individuellen Schmelzbewilligung benötigen wir:\n\nEinen Handelsregisterauszug oder, falls Sie nicht im Handelsregister eingetragen sind,\neine Wohnsitzbestätigung  (Das Dokument darf nicht älter als 1 Jahr sein)',
      );
    }));

    it.each([[StateEnum.PreconditionsNotMet], [StateEnum.ReadyForUserAction]])(
      "should show the individual melter's licence wording in the deletion draft banner for state %s",
      fakeAsync((state: ProgressBannerDto.StateEnum): void => {
        fakeDetailStore.applicationDetails.set({ applicationType: ApplicationType.Deletion, registrationDetailType: 'INDIVIDUAL_MELTERS_LICENCE' });
        fakeDetailStore.progressBanner.set({ state, applicationStatus: ApplicationStatus.Draft });

        bannerConfigService = TestBed.inject(ProgressBannerConfigService);
        const result = bannerConfigService.getInfoBannerConfig();

        tick();
        expect(result()!.i18n).toBe(
          'Willkommen in Ihrem Gesuch!\nMit diesem Gesuch können Sie die Löschung Ihrer Registrierung beantragen.\nHinweis: eine gelöschte individuelle Schmelzbewilligung kann nicht reaktiviert werden.',
        );
        expect(result()!.title?.i18n).toBe(`i18n.detail.info-banner.business-partner.title.DELETION.${state}.DRAFT.INDIVIDUAL_MELTERS_LICENCE_MARK`);
      }),
    );

    it("should show the individual melter's licence wording in the deletion approved banner", fakeAsync((): void => {
      fakeDetailStore.applicationDetails.set({ applicationType: ApplicationType.Deletion, registrationDetailType: 'INDIVIDUAL_MELTERS_LICENCE' });
      fakeDetailStore.progressBanner.set({ state: StateEnum.Approved, applicationStatus: ApplicationStatus.Approved });

      bannerConfigService = TestBed.inject(ProgressBannerConfigService);
      const result = bannerConfigService.getInfoBannerConfig();

      tick();
      expect(result()!.i18n).toBe('Ihr Gesuch zur Löschung wurde genehmigt und Ihre individuelle Schmelzbewilligung inklusive Ihrer Zeichen werden deaktiviert!');
    }));

    it('should translate the further info link of the awaiting customer action banner', fakeAsync((): void => {
      fakeDetailStore.applicationDetails.set({ applicationType: ApplicationType.NewRegistration });
      fakeDetailStore.progressBanner.set({ state: StateEnum.ReadyForUserAction, applicationStatus: ApplicationStatus.AwaitingCustomerAction });

      bannerConfigService = TestBed.inject(ProgressBannerConfigService);
      const content = bannerConfigService.getInfoBannerContent();

      tick(100);
      expectSingleInlineActionLink(content()!.linkText);
    }));
  });

  describe('further info link for individual melter types awaiting customer action', (): void => {
    const supportedTranslations: ReadonlyArray<Readonly<Record<string, string>>> = [deTranslations, enTranslations, frTranslations, itTranslations];

    beforeEach((): void => {
      fakeAuthorizationService.isAuthorizedAsEmployee.mockReturnValue(of(false));
      fakeAuthorizationService.getAuthorizedBusinessPartnerId.mockReturnValue(of('12345'));
      translateService.setTranslation('de', deTranslations);
    });

    it.each([['INDIVIDUAL_MELTERS_LICENCE'], ['INDIVIDUAL_MELTERS_MARK']])(
      'should have a further info link translation in every supported language for %s',
      fakeAsync((registrationDetailType: string): void => {
        fakeDetailStore.applicationDetails.set({ applicationType: ApplicationType.NewRegistration, registrationDetailType });
        fakeDetailStore.progressBanner.set({ state: StateEnum.ReadyForUserAction, applicationStatus: ApplicationStatus.AwaitingCustomerAction });

        bannerConfigService = TestBed.inject(ProgressBannerConfigService);
        const result = bannerConfigService.getInfoBannerConfig();

        tick();
        const linkKey: string = result()?.link?.i18n ?? '';
        supportedTranslations.forEach((translations: Readonly<Record<string, string>>): void => {
          expect(translations[linkKey]).toBeTruthy();
        });
      }),
    );

    it.each([['INDIVIDUAL_MELTERS_LICENCE'], ['INDIVIDUAL_MELTERS_MARK']])(
      'should render the further info link text instead of its translation key for %s',
      fakeAsync((registrationDetailType: string): void => {
        fakeDetailStore.applicationDetails.set({ applicationType: ApplicationType.NewRegistration, registrationDetailType });
        fakeDetailStore.progressBanner.set({ state: StateEnum.ReadyForUserAction, applicationStatus: ApplicationStatus.AwaitingCustomerAction });

        bannerConfigService = TestBed.inject(ProgressBannerConfigService);
        const content = bannerConfigService.getInfoBannerContent();

        tick(100);
        expect(content()!.linkText).toBeTruthy();
        expect(content()!.linkText).not.toMatch(/^i18n\./);
      }),
    );

    it('should wrap only the action word in an inline link for every awaiting customer action further info text', (): void => {
      supportedTranslations.forEach((translations: Readonly<Record<string, string>>): void => {
        const linkKeys: string[] = Object.keys(translations).filter((key: string): boolean => key.includes('AWAITING_CUSTOMER_ACTION') && key.endsWith('.link'));
        expect(linkKeys.length).toBeGreaterThan(0);
        linkKeys.forEach((key: string): void => expectSingleInlineActionLink(translations[key]));
      });
    });
  });

  describe('further info description for MELTERS_LICENCE awaiting customer action', (): void => {
    beforeEach((): void => {
      fakeAuthorizationService.isAuthorizedAsEmployee.mockReturnValue(of(false));
      fakeAuthorizationService.getAuthorizedBusinessPartnerId.mockReturnValue(of('12345'));
      translateService.setTranslation('de', deTranslations);
    });

    it.each([
      [StateEnum.ReadyForUserAction, 'READY_FOR_USER_ACTION.AWAITING_CUSTOMER_ACTION.MELTERS_LICENCE'],
      [StateEnum.PreconditionsNotMet, 'PRECONDITIONS_NOT_MET.AWAITING_CUSTOMER_ACTION.MELTERS_LICENCE_MARK'],
    ])(
      'should resolve a translated description key for MELTERS_LICENCE in state %s',
      fakeAsync((state: ProgressBannerDto.StateEnum, keySuffix: string): void => {
        fakeDetailStore.applicationDetails.set({ applicationType: ApplicationType.NewRegistration, registrationDetailType: 'MELTERS_LICENCE' });
        fakeDetailStore.progressBanner.set({ state, applicationStatus: ApplicationStatus.AwaitingCustomerAction });

        bannerConfigService = TestBed.inject(ProgressBannerConfigService);
        const result = bannerConfigService.getInfoBannerConfig();

        tick();
        expect(result()!.i18n).toBe(`i18n.detail.info-banner.business-partner.description.NEW_REGISTRATION.${keySuffix}`);
        expect(translateService.instant(result()!.i18n)).not.toMatch(/^i18n\./);
      }),
    );
  });

  describe('info banner config for DELETION application type as business partner', (): void => {
    beforeEach((): void => {
      fakeDetailStore.applicationDetails.set({ applicationType: ApplicationType.Deletion });
      fakeAuthorizationService.isAuthorizedAsEmployee.mockReturnValue(of(false));
      fakeAuthorizationService.getAuthorizedBusinessPartnerId.mockReturnValue(of('12345'));
    });

    it.each([
      {
        state: StateEnum.PreconditionsNotMet,
        status: ApplicationStatus.Draft,
        expectedBannerType: 'warning',
        expectedDescription: 'i18n.detail.info-banner.business-partner.description.DELETION.PRECONDITIONS_NOT_MET.DRAFT',
        expectedTitle: 'i18n.detail.info-banner.business-partner.title.DELETION.PRECONDITIONS_NOT_MET.DRAFT',
      },
      {
        state: StateEnum.ReadyForUserAction,
        status: ApplicationStatus.Draft,
        expectedBannerType: 'warning',
        expectedDescription: 'i18n.detail.info-banner.business-partner.description.DELETION.READY_FOR_USER_ACTION.DRAFT',
        expectedTitle: 'i18n.detail.info-banner.business-partner.title.DELETION.READY_FOR_USER_ACTION.DRAFT',
      },
      {
        state: StateEnum.AwaitingCounterpartAction,
        status: ApplicationStatus.ReadyForApproval,
        expectedBannerType: 'info',
        expectedDescription: 'i18n.detail.info-banner.business-partner.description.DELETION.AWAITING_COUNTERPART_ACTION.READY_FOR_APPROVAL',
        expectedTitle: 'i18n.detail.info-banner.business-partner.title.DELETION.AWAITING_COUNTERPART_ACTION.READY_FOR_APPROVAL',
      },
      {
        state: StateEnum.Approved,
        status: ApplicationStatus.Approved,
        expectedBannerType: 'positive',
        expectedDescription: 'i18n.detail.info-banner.business-partner.description.DELETION.APPROVED.APPROVED',
        expectedTitle: 'i18n.detail.info-banner.business-partner.title.DELETION.APPROVED.APPROVED',
      },
    ])(
      'should return correct DELETION info banner ($expectedBannerType) when state is $state and status $status',
      fakeAsync(({ state, status, expectedBannerType, expectedDescription, expectedTitle }: any) => {
        const mockProgressBanner: ProgressBannerDto = {
          state: state,
          applicationStatus: status,
        };
        fakeDetailStore.progressBanner.set(mockProgressBanner);

        bannerConfigService = TestBed.inject(ProgressBannerConfigService);
        const result = bannerConfigService.getInfoBannerConfig();

        tick();
        const bannerConfig = result()!;
        expect(bannerConfig).toBeDefined();
        expect(bannerConfig.state).toBe(expectedBannerType);
        expect(bannerConfig.i18n).toBe(expectedDescription);
        expect(bannerConfig.title?.i18n).toBe(expectedTitle);
      }),
    );

    it('should return critical banner with comment when DELETION CANCELLED', fakeAsync((): void => {
      const mockTranslatedDescription = 'Deletion was cancelled';
      const comment = 'Cancelled by employee';
      const mockProgressBanner: ProgressBannerDto = {
        state: StateEnum.Canceled,
        applicationStatus: ApplicationStatus.Cancelled,
        comment: comment,
      };
      fakeDetailStore.progressBanner.set(mockProgressBanner);
      jest.spyOn(translateService, 'stream').mockReturnValue(of(mockTranslatedDescription));

      bannerConfigService = TestBed.inject(ProgressBannerConfigService);
      const result = bannerConfigService.getInfoBannerConfig();

      tick();
      const bannerConfig = result()!;
      expect(bannerConfig).toBeDefined();
      expect(bannerConfig.state).toBe('critical');
      expect(bannerConfig.i18n).toBe(mockTranslatedDescription);
      expect(bannerConfig.title?.i18n).toBe('i18n.detail.info-banner.business-partner.title.DELETION.CANCELED.CANCELLED');
      expect(translateService.stream).toHaveBeenCalledWith('i18n.detail.info-banner.business-partner.description.DELETION.CANCELED.CANCELLED', {
        comments: comment,
      });
    }));
  });

  describe('info banner config for authorized employee', (): void => {
    it.each([
      {
        state: StateEnum.ReadyForUserAction,
        status: ApplicationStatus.Submitted,
        expectedBannerType: 'warning',
        expectedDescription: 'i18n.detail.info-banner.employee.description.NEW_REGISTRATION.READY_FOR_USER_ACTION.SUBMITTED',
        expectedTitle: 'i18n.detail.info-banner.employee.title.NEW_REGISTRATION.READY_FOR_USER_ACTION.SUBMITTED',
      },
      {
        state: StateEnum.AwaitingCounterpartAction,
        status: ApplicationStatus.CustomerReviewRequested,
        expectedBannerType: 'info',
        expectedDescription: 'i18n.detail.info-banner.employee.description.NEW_REGISTRATION.AWAITING_COUNTERPART_ACTION.CUSTOMER_REVIEW_REQUESTED',
        expectedTitle: 'i18n.detail.info-banner.employee.title.NEW_REGISTRATION.AWAITING_COUNTERPART_ACTION.CUSTOMER_REVIEW_REQUESTED',
      },
      {
        state: StateEnum.AwaitingCounterpartAction,
        status: ApplicationStatus.AwaitingCustomerAction,
        expectedBannerType: 'info',
        expectedDescription: 'i18n.detail.info-banner.employee.description.NEW_REGISTRATION.AWAITING_COUNTERPART_ACTION.AWAITING_CUSTOMER_ACTION',
        expectedTitle: 'i18n.detail.info-banner.employee.title.NEW_REGISTRATION.AWAITING_COUNTERPART_ACTION.AWAITING_CUSTOMER_ACTION',
      },
      {
        state: StateEnum.AwaitingCounterpartAction,
        status: ApplicationStatus.AwaitingPayment,
        expectedBannerType: 'info',
        expectedDescription: 'i18n.detail.info-banner.employee.description.NEW_REGISTRATION.AWAITING_COUNTERPART_ACTION.AWAITING_PAYMENT',
        expectedTitle: 'i18n.detail.info-banner.employee.title.NEW_REGISTRATION.AWAITING_COUNTERPART_ACTION.AWAITING_PAYMENT',
      },
      {
        state: StateEnum.ReadyForUserAction,
        status: ApplicationStatus.ReadyForApproval,
        expectedBannerType: 'warning',
        expectedDescription: 'i18n.detail.info-banner.employee.description.NEW_REGISTRATION.READY_FOR_USER_ACTION.READY_FOR_APPROVAL',
        expectedTitle: 'i18n.detail.info-banner.employee.title.NEW_REGISTRATION.READY_FOR_USER_ACTION.READY_FOR_APPROVAL',
      },
      {
        state: StateEnum.AwaitingCounterpartAction,
        status: ApplicationStatus.FinalReworkRequested,
        expectedBannerType: 'info',
        expectedDescription: 'i18n.detail.info-banner.employee.description.NEW_REGISTRATION.AWAITING_COUNTERPART_ACTION.FINAL_REWORK_REQUESTED',
        expectedTitle: 'i18n.detail.info-banner.employee.title.NEW_REGISTRATION.AWAITING_COUNTERPART_ACTION.FINAL_REWORK_REQUESTED',
      },
      {
        state: StateEnum.Approved,
        status: ApplicationStatus.Approved,
        expectedBannerType: 'positive',
        expectedDescription: 'i18n.detail.info-banner.employee.description.NEW_REGISTRATION.APPROVED.APPROVED',
        expectedTitle: 'i18n.detail.info-banner.employee.title.NEW_REGISTRATION.APPROVED.APPROVED',
      },
    ])(
      'should return correct info banner ($expectedBannerType) when state is $state and status $status and authorized as employee',
      fakeAsync(({ state, status, expectedBannerType, expectedDescription, expectedTitle }: any) => {
        const mockProgressBanner: ProgressBannerDto = {
          state: state,
          applicationStatus: status,
        };
        fakeDetailStore.progressBanner.set(mockProgressBanner);
        fakeAuthorizationService.isAuthorizedAsEmployee.mockReturnValue(of(true));
        fakeAuthorizationService.getAuthorizedBusinessPartnerId.mockReturnValue(of(null));

        bannerConfigService = TestBed.inject(ProgressBannerConfigService);
        const result = bannerConfigService.getInfoBannerConfig();

        // Wait for the async subscription to complete
        tick();
        const bannerConfig = result()!;
        expect(bannerConfig).toBeDefined();
        expect(bannerConfig.state).toBe(expectedBannerType);
        expect(bannerConfig.i18n).toBe(expectedDescription);
        expect(bannerConfig.title?.i18n).toBe(expectedTitle);
      }),
    );

    it('should return for renewal the audit pending info banner for an employee', fakeAsync((): void => {
      fakeDetailStore.applicationDetails.set({ applicationType: ApplicationType.Renewal });
      const mockProgressBanner: ProgressBannerDto = {
        state: StateEnum.PreconditionsNotMet,
        applicationStatus: ApplicationStatus.AwaitingPayment,
        requirementsNotMetReason: ProgressBannerDto.RequirementsNotMetReasonEnum.AuditPending,
      };
      fakeDetailStore.progressBanner.set(mockProgressBanner);
      fakeAuthorizationService.isAuthorizedAsEmployee.mockReturnValue(of(true));
      fakeAuthorizationService.getAuthorizedBusinessPartnerId.mockReturnValue(of(null));

      bannerConfigService = TestBed.inject(ProgressBannerConfigService);
      const result = bannerConfigService.getInfoBannerConfig();

      tick();
      const bannerConfig = result()!;
      expect(bannerConfig.state).toBe('warning');
      expect(bannerConfig.i18n).toBe('i18n.detail.info-banner.employee.description.RENEWAL.PRECONDITIONS_NOT_MET.AWAITING_PAYMENT.AUDIT_PENDING');
      expect(bannerConfig.title?.i18n).toBe('i18n.detail.info-banner.employee.title.RENEWAL.PRECONDITIONS_NOT_MET.AWAITING_PAYMENT.AUDIT_PENDING');
    }));

    it('should return for new registration the audit pending info banner for an employee', fakeAsync((): void => {
      const mockProgressBanner: ProgressBannerDto = {
        state: StateEnum.PreconditionsNotMet,
        applicationStatus: ApplicationStatus.AwaitingPayment,
        requirementsNotMetReason: ProgressBannerDto.RequirementsNotMetReasonEnum.AuditPending,
      };
      fakeDetailStore.progressBanner.set(mockProgressBanner);
      fakeAuthorizationService.isAuthorizedAsEmployee.mockReturnValue(of(true));
      fakeAuthorizationService.getAuthorizedBusinessPartnerId.mockReturnValue(of(null));

      bannerConfigService = TestBed.inject(ProgressBannerConfigService);
      const result = bannerConfigService.getInfoBannerConfig();

      tick();
      const bannerConfig = result()!;
      expect(bannerConfig.state).toBe('warning');
      expect(bannerConfig.i18n).toBe('i18n.detail.info-banner.employee.description.NEW_REGISTRATION.PRECONDITIONS_NOT_MET.AWAITING_PAYMENT.AUDIT_PENDING');
      expect(bannerConfig.title?.i18n).toBe('i18n.detail.info-banner.employee.title.NEW_REGISTRATION.PRECONDITIONS_NOT_MET.AWAITING_PAYMENT.AUDIT_PENDING');
    }));

    it('should return banner (critical) with comment placeholder when Cancelled status and authorized as employee', fakeAsync((): void => {
      const mockTranslatedDescription = 'Cancelled: Application was cancelled due to incomplete information';
      const comment = 'Application was cancelled due to incomplete information';
      const mockProgressBanner: ProgressBannerDto = {
        state: StateEnum.Canceled,
        applicationStatus: ApplicationStatus.Cancelled,
        comment: comment,
      };
      fakeDetailStore.progressBanner.set(mockProgressBanner);
      fakeAuthorizationService.isAuthorizedAsEmployee.mockReturnValue(of(true));
      fakeAuthorizationService.getAuthorizedBusinessPartnerId.mockReturnValue(of(null));
      jest.spyOn(translateService, 'stream').mockReturnValue(of(mockTranslatedDescription));

      bannerConfigService = TestBed.inject(ProgressBannerConfigService);
      const result = bannerConfigService.getInfoBannerConfig();

      // Wait for the async subscription to complete
      tick();
      const bannerConfig = result()!;
      expect(bannerConfig).toBeDefined();
      expect(bannerConfig.state).toBe('critical');
      expect(bannerConfig.i18n).toBe(mockTranslatedDescription);
      expect(bannerConfig.title?.i18n).toBe('i18n.detail.info-banner.employee.title.NEW_REGISTRATION.CANCELED.CANCELLED');
      expect(translateService.stream).toHaveBeenCalledWith('i18n.detail.info-banner.employee.description.NEW_REGISTRATION.CANCELED.CANCELLED', {
        comments: comment,
      });
    }));
  });

  describe('info banner config for RENEWAL as employee', (): void => {
    beforeEach((): void => {
      fakeDetailStore.applicationDetails.set({ applicationType: ApplicationType.Renewal });
      fakeAuthorizationService.isAuthorizedAsEmployee.mockReturnValue(of(true));
      fakeAuthorizationService.getAuthorizedBusinessPartnerId.mockReturnValue(of(null));
    });

    it.each([
      {
        state: StateEnum.AwaitingCounterpartAction,
        status: ApplicationStatus.Draft,
        expectedBannerType: 'info',
        expectedDescription: 'i18n.detail.info-banner.employee.description.RENEWAL.AWAITING_COUNTERPART_ACTION.DRAFT',
        expectedTitle: 'i18n.detail.info-banner.employee.title.RENEWAL.AWAITING_COUNTERPART_ACTION.DRAFT',
      },
      {
        state: StateEnum.ReadyForUserAction,
        status: ApplicationStatus.Submitted,
        expectedBannerType: 'warning',
        expectedDescription: 'i18n.detail.info-banner.employee.description.RENEWAL.READY_FOR_USER_ACTION.SUBMITTED',
        expectedTitle: 'i18n.detail.info-banner.employee.title.RENEWAL.READY_FOR_USER_ACTION.SUBMITTED',
      },
      {
        state: StateEnum.AwaitingCounterpartAction,
        status: ApplicationStatus.CustomerReviewRequested,
        expectedBannerType: 'info',
        expectedDescription: 'i18n.detail.info-banner.employee.description.RENEWAL.AWAITING_COUNTERPART_ACTION.CUSTOMER_REVIEW_REQUESTED',
        expectedTitle: 'i18n.detail.info-banner.employee.title.RENEWAL.AWAITING_COUNTERPART_ACTION.CUSTOMER_REVIEW_REQUESTED',
      },
      {
        state: StateEnum.AwaitingCounterpartAction,
        status: ApplicationStatus.AwaitingPayment,
        expectedBannerType: 'info',
        expectedDescription: 'i18n.detail.info-banner.employee.description.RENEWAL.AWAITING_COUNTERPART_ACTION.AWAITING_PAYMENT',
        expectedTitle: 'i18n.detail.info-banner.employee.title.RENEWAL.AWAITING_COUNTERPART_ACTION.AWAITING_PAYMENT',
      },
      {
        state: StateEnum.Approved,
        status: ApplicationStatus.Approved,
        expectedBannerType: 'positive',
        expectedDescription: 'i18n.detail.info-banner.employee.description.RENEWAL.APPROVED.APPROVED',
        expectedTitle: 'i18n.detail.info-banner.employee.title.RENEWAL.APPROVED.APPROVED',
      },
    ])(
      'should return correct RENEWAL employee info banner ($expectedBannerType) when state is $state and status $status',
      fakeAsync(({ state, status, expectedBannerType, expectedDescription, expectedTitle }: any) => {
        const mockProgressBanner: ProgressBannerDto = {
          state: state,
          applicationStatus: status,
        };
        fakeDetailStore.progressBanner.set(mockProgressBanner);

        bannerConfigService = TestBed.inject(ProgressBannerConfigService);
        const result = bannerConfigService.getInfoBannerConfig();

        tick();
        const bannerConfig = result()!;
        expect(bannerConfig).toBeDefined();
        expect(bannerConfig.state).toBe(expectedBannerType);
        expect(bannerConfig.i18n).toBe(expectedDescription);
        expect(bannerConfig.title?.i18n).toBe(expectedTitle);
      }),
    );

    it('should return critical banner with comment when RENEWAL CANCELLED as employee', fakeAsync((): void => {
      const mockTranslatedDescription = 'Renewal was cancelled';
      const comment = 'Cancelled';
      const mockProgressBanner: ProgressBannerDto = {
        state: StateEnum.Canceled,
        applicationStatus: ApplicationStatus.Cancelled,
        comment: comment,
      };
      fakeDetailStore.progressBanner.set(mockProgressBanner);
      jest.spyOn(translateService, 'stream').mockReturnValue(of(mockTranslatedDescription));

      bannerConfigService = TestBed.inject(ProgressBannerConfigService);
      const result = bannerConfigService.getInfoBannerConfig();

      tick();
      const bannerConfig = result()!;
      expect(bannerConfig).toBeDefined();
      expect(bannerConfig.state).toBe('critical');
      expect(bannerConfig.title?.i18n).toBe('i18n.detail.info-banner.employee.title.RENEWAL.CANCELED.CANCELLED');
      expect(translateService.stream).toHaveBeenCalledWith('i18n.detail.info-banner.employee.description.RENEWAL.CANCELED.CANCELLED', {
        comments: comment,
      });
    }));
  });

  describe('info banner config for DELETION as employee', (): void => {
    beforeEach((): void => {
      fakeDetailStore.applicationDetails.set({ applicationType: ApplicationType.Deletion });
      fakeAuthorizationService.isAuthorizedAsEmployee.mockReturnValue(of(true));
      fakeAuthorizationService.getAuthorizedBusinessPartnerId.mockReturnValue(of(null));
    });

    it.each([
      {
        state: StateEnum.AwaitingCounterpartAction,
        status: ApplicationStatus.Draft,
        expectedBannerType: 'info',
        expectedDescription: 'i18n.detail.info-banner.employee.description.DELETION.AWAITING_COUNTERPART_ACTION.DRAFT',
        expectedTitle: 'i18n.detail.info-banner.employee.title.DELETION.AWAITING_COUNTERPART_ACTION.DRAFT',
      },
      {
        state: StateEnum.ReadyForUserAction,
        status: ApplicationStatus.ReadyForApproval,
        expectedBannerType: 'warning',
        expectedDescription: 'i18n.detail.info-banner.employee.description.DELETION.READY_FOR_USER_ACTION.READY_FOR_APPROVAL',
        expectedTitle: 'i18n.detail.info-banner.employee.title.DELETION.READY_FOR_USER_ACTION.READY_FOR_APPROVAL',
      },
      {
        state: StateEnum.Approved,
        status: ApplicationStatus.Approved,
        expectedBannerType: 'positive',
        expectedDescription: 'i18n.detail.info-banner.employee.description.DELETION.APPROVED.APPROVED',
        expectedTitle: 'i18n.detail.info-banner.employee.title.DELETION.APPROVED.APPROVED',
      },
    ])(
      'should return correct DELETION employee info banner ($expectedBannerType) when state is $state and status $status',
      fakeAsync(({ state, status, expectedBannerType, expectedDescription, expectedTitle }: any) => {
        const mockProgressBanner: ProgressBannerDto = {
          state: state,
          applicationStatus: status,
        };
        fakeDetailStore.progressBanner.set(mockProgressBanner);

        bannerConfigService = TestBed.inject(ProgressBannerConfigService);
        const result = bannerConfigService.getInfoBannerConfig();

        tick();
        const bannerConfig = result()!;
        expect(bannerConfig).toBeDefined();
        expect(bannerConfig.state).toBe(expectedBannerType);
        expect(bannerConfig.i18n).toBe(expectedDescription);
        expect(bannerConfig.title?.i18n).toBe(expectedTitle);
      }),
    );

    it('should return critical banner with comment when DELETION CANCELLED as employee', fakeAsync((): void => {
      const mockTranslatedDescription = 'Deletion was cancelled';
      const comment = 'Cancelled by employee';
      const mockProgressBanner: ProgressBannerDto = {
        state: StateEnum.Canceled,
        applicationStatus: ApplicationStatus.Cancelled,
        comment: comment,
      };
      fakeDetailStore.progressBanner.set(mockProgressBanner);
      jest.spyOn(translateService, 'stream').mockReturnValue(of(mockTranslatedDescription));

      bannerConfigService = TestBed.inject(ProgressBannerConfigService);
      const result = bannerConfigService.getInfoBannerConfig();

      tick();
      const bannerConfig = result()!;
      expect(bannerConfig).toBeDefined();
      expect(bannerConfig.state).toBe('critical');
      expect(bannerConfig.title?.i18n).toBe('i18n.detail.info-banner.employee.title.DELETION.CANCELED.CANCELLED');
      expect(translateService.stream).toHaveBeenCalledWith('i18n.detail.info-banner.employee.description.DELETION.CANCELED.CANCELLED', {
        comments: comment,
      });
    }));
  });

  describe('getInfoBannerContent', (): void => {
    it('should compute info banner content correctly', fakeAsync((): void => {
      const mockProgressBanner: ProgressBannerDto = {
        state: StateEnum.ReadyForUserAction,
        applicationStatus: ApplicationStatus.ReadyForApproval,
      };
      fakeDetailStore.progressBanner.set(mockProgressBanner);
      fakeDetailStore.applicationDetails.set({
        applicationType: ApplicationType.NewRegistration,
        invoiceDocumentLink: 'https://example.com/invoice/123',
      });
      fakeAuthorizationService.getAuthorizedBusinessPartnerId.mockReturnValue(of('bp-123'));
      fakeAuthorizationService.isAuthorizedAsEmployee.mockReturnValue(of(false));

      jest.spyOn(translateService, 'stream').mockImplementation((key: string | string[]) => {
        if (key === 'i18n.detail.info-banner.business-partner.title.NEW_REGISTRATION.READY_FOR_USER_ACTION.READY_FOR_APPROVAL') {
          return of('Title Text');
        }
        if (key === 'i18n.detail.info-banner.business-partner.description.NEW_REGISTRATION.READY_FOR_USER_ACTION.READY_FOR_APPROVAL') {
          return of('Description Text');
        }
        return of('');
      });

      bannerConfigService = TestBed.inject(ProgressBannerConfigService);
      const content = bannerConfigService.getInfoBannerContent();

      tick(100);
      const result = content()!;
      expect(result.title).toBe('Title Text');
      expect(result.text).toBe('Description Text');
    }));

    it('should replace newlines with br tags in title and text', fakeAsync((): void => {
      const mockProgressBanner: ProgressBannerDto = {
        state: StateEnum.ReadyForUserAction,
        applicationStatus: ApplicationStatus.ReadyForApproval,
      };
      fakeDetailStore.progressBanner.set(mockProgressBanner);
      fakeDetailStore.applicationDetails.set({ applicationType: ApplicationType.NewRegistration });
      fakeAuthorizationService.getAuthorizedBusinessPartnerId.mockReturnValue(of('bp-123'));
      fakeAuthorizationService.isAuthorizedAsEmployee.mockReturnValue(of(false));

      jest.spyOn(translateService, 'stream').mockImplementation((key: string | string[]) => {
        if (key === 'i18n.detail.info-banner.business-partner.title.NEW_REGISTRATION.READY_FOR_USER_ACTION.READY_FOR_APPROVAL') {
          return of('Title\nWith\nNewlines');
        }
        if (key === 'i18n.detail.info-banner.business-partner.description.NEW_REGISTRATION.READY_FOR_USER_ACTION.READY_FOR_APPROVAL') {
          return of('Description\nWith\nNewlines');
        }
        return of('');
      });

      bannerConfigService = TestBed.inject(ProgressBannerConfigService);
      const content = bannerConfigService.getInfoBannerContent();

      tick(100);
      const result = content()!;
      expect(result.title).toBe('Title<br>With<br>Newlines');
      expect(result.text).toBe('Description<br>With<br>Newlines');
    }));

    it('should replace $LINK$ placeholder with input UI redirect URL', fakeAsync((): void => {
      const mockProgressBanner: ProgressBannerDto = {
        state: StateEnum.ReadyForUserAction,
        applicationStatus: ApplicationStatus.ReadyForApproval,
      };
      fakeDetailStore.progressBanner.set(mockProgressBanner);
      fakeDetailStore.applicationDetails.set({
        applicationType: ApplicationType.NewRegistration,
        registrationDetailType: 'PURCHASE_LICENCE',
      });
      fakeAuthorizationService.getAuthorizedBusinessPartnerId.mockReturnValue(of('bp-123'));
      fakeAuthorizationService.isAuthorizedAsEmployee.mockReturnValue(of(false));

      jest.spyOn(translateService, 'stream').mockImplementation((key: string | string[]) => {
        if (key === 'i18n.detail.info-banner.business-partner.title.NEW_REGISTRATION.READY_FOR_USER_ACTION.READY_FOR_APPROVAL') {
          return of('Title');
        }
        if (key === 'i18n.detail.info-banner.business-partner.description.NEW_REGISTRATION.READY_FOR_USER_ACTION.READY_FOR_APPROVAL') {
          return of('Click here: $LINK$ to view');
        }
        return of('');
      });

      bannerConfigService = TestBed.inject(ProgressBannerConfigService);
      const content = bannerConfigService.getInfoBannerContent();

      tick(100);
      const result = content()!;
      expect(result.text).toContain('Click here: https://input-service.example.com/views/application-inputs?correlationId=test-app-id-123');
      expect(result.text).toContain('registrationDetailType=PURCHASE_LICENCE');
    }));

    it('should set linkText from translation', fakeAsync((): void => {
      const mockProgressBanner: ProgressBannerDto = {
        state: StateEnum.PreconditionsNotMet,
        applicationStatus: ApplicationStatus.AwaitingCustomerAction,
      };
      fakeDetailStore.progressBanner.set(mockProgressBanner);
      fakeDetailStore.applicationDetails.set({ applicationType: ApplicationType.NewRegistration });
      fakeAuthorizationService.getAuthorizedBusinessPartnerId.mockReturnValue(of('bp-123'));
      fakeAuthorizationService.isAuthorizedAsEmployee.mockReturnValue(of(false));

      jest.spyOn(translateService, 'stream').mockImplementation((key: string | string[]) => {
        if (key === 'i18n.detail.info-banner.business-partner.title.NEW_REGISTRATION.PRECONDITIONS_NOT_MET.AWAITING_CUSTOMER_ACTION') {
          return of('Title');
        }
        if (key === 'i18n.detail.info-banner.business-partner.description.NEW_REGISTRATION.PRECONDITIONS_NOT_MET.AWAITING_CUSTOMER_ACTION') {
          return of('Description');
        }
        if (key === 'i18n.detail.info-banner.business-partner.description.NEW_REGISTRATION.PRECONDITIONS_NOT_MET.AWAITING_CUSTOMER_ACTION.link') {
          return of('Show more information');
        }
        return of('');
      });

      bannerConfigService = TestBed.inject(ProgressBannerConfigService);
      const content = bannerConfigService.getInfoBannerContent();

      tick(100);
      const result = content()!;
      expect(result.linkText).toBe('Show more information');
      expect(result.linkHandler).toBeDefined();
    }));

    it('should handle text value that is not an i18n key', fakeAsync((): void => {
      const mockProgressBanner: ProgressBannerDto = {
        state: StateEnum.Canceled,
        applicationStatus: ApplicationStatus.Cancelled,
        comment: 'Test comment',
      };
      fakeDetailStore.progressBanner.set(mockProgressBanner);
      fakeDetailStore.applicationDetails.set({ applicationType: ApplicationType.NewRegistration });
      fakeAuthorizationService.getAuthorizedBusinessPartnerId.mockReturnValue(of('bp-123'));
      fakeAuthorizationService.isAuthorizedAsEmployee.mockReturnValue(of(false));

      const translatedText = 'Already translated text';
      jest.spyOn(translateService, 'stream').mockImplementation((key: string | string[]) => {
        if (key === 'i18n.detail.info-banner.business-partner.title.NEW_REGISTRATION.CANCELED.CANCELLED') {
          return of('Title');
        }
        if (key === 'i18n.detail.info-banner.business-partner.description.NEW_REGISTRATION.CANCELED.CANCELLED') {
          return of(translatedText);
        }
        return of('');
      });

      bannerConfigService = TestBed.inject(ProgressBannerConfigService);

      tick(100);
      const content = bannerConfigService.getInfoBannerContent();
      const result = content()!;
      expect(result.text).toBe(translatedText);
    }));

    it('should handle empty or missing config values', fakeAsync((): void => {
      fakeDetailStore.progressBanner.set(null);
      fakeDetailStore.applicationDetails.set(null);
      fakeAuthorizationService.getAuthorizedBusinessPartnerId.mockReturnValue(of(null));
      fakeAuthorizationService.isAuthorizedAsEmployee.mockReturnValue(of(false));

      bannerConfigService = TestBed.inject(ProgressBannerConfigService);
      const content = bannerConfigService.getInfoBannerContent();

      tick(100);
      expect(content()).toBeNull();
    }));
  });

  describe('resolveI18nKey for INDIVIDUAL_MELTERS types', (): void => {
    beforeEach((): void => {
      fakeAuthorizationService.isAuthorizedAsEmployee.mockReturnValue(of(false));
      fakeAuthorizationService.getAuthorizedBusinessPartnerId.mockReturnValue(of('12345'));
      jest.spyOn(translateService, 'instant').mockImplementation((key: string | string[]) => {
        if (typeof key === 'string' && (key.endsWith('.INDIVIDUAL_MELTERS_LICENCE_MARK') || key.endsWith('.INDIVIDUAL_MELTERS_MARK'))) {
          return 'translated';
        }
        return key as string;
      });
    });

    it.each([
      {
        registrationDetailType: 'INDIVIDUAL_MELTERS_LICENCE',
        expectedSuffix: 'INDIVIDUAL_MELTERS_LICENCE_MARK',
      },
      {
        registrationDetailType: 'INDIVIDUAL_MELTERS_MARK',
        expectedSuffix: 'INDIVIDUAL_MELTERS_MARK',
      },
    ])(
      'should append $expectedSuffix suffix to i18n keys for $registrationDetailType type',
      fakeAsync(({ registrationDetailType, expectedSuffix }: { registrationDetailType: string; expectedSuffix: string }): void => {
        const mockProgressBanner: ProgressBannerDto = {
          state: StateEnum.ReadyForUserAction,
          applicationStatus: ApplicationStatus.Draft,
        };
        fakeDetailStore.progressBanner.set(mockProgressBanner);
        fakeDetailStore.applicationDetails.set({ applicationType: ApplicationType.NewRegistration, registrationDetailType });

        bannerConfigService = TestBed.inject(ProgressBannerConfigService);
        const result = bannerConfigService.getInfoBannerConfig();

        tick();
        const bannerConfig = result()!;
        const baseSuffix = 'NEW_REGISTRATION.READY_FOR_USER_ACTION.DRAFT';
        expect(bannerConfig.i18n).toBe(`i18n.detail.info-banner.business-partner.description.${baseSuffix}.${expectedSuffix}`);
        expect(bannerConfig.title?.i18n).toBe(`i18n.detail.info-banner.business-partner.title.${baseSuffix}.${expectedSuffix}`);
      }),
    );

    it('should not append suffix for non-individual type (AssayersMark)', fakeAsync((): void => {
      const mockProgressBanner: ProgressBannerDto = {
        state: StateEnum.ReadyForUserAction,
        applicationStatus: ApplicationStatus.Draft,
      };
      fakeDetailStore.progressBanner.set(mockProgressBanner);
      fakeDetailStore.applicationDetails.set({ applicationType: ApplicationType.NewRegistration, registrationDetailType: 'ASSAYERS_MARK' });

      bannerConfigService = TestBed.inject(ProgressBannerConfigService);
      const result = bannerConfigService.getInfoBannerConfig();

      tick();
      const bannerConfig = result()!;
      expect(bannerConfig.i18n).toBe('i18n.detail.info-banner.business-partner.description.NEW_REGISTRATION.READY_FOR_USER_ACTION.DRAFT');
      expect(bannerConfig.title?.i18n).toBe('i18n.detail.info-banner.business-partner.title.NEW_REGISTRATION.READY_FOR_USER_ACTION.DRAFT');
    }));

    it('should append INDIVIDUAL_MELTERS_LICENCE_MARK suffix for AwaitingCustomerAction link key', fakeAsync((): void => {
      const mockProgressBanner: ProgressBannerDto = {
        state: StateEnum.PreconditionsNotMet,
        applicationStatus: ApplicationStatus.AwaitingCustomerAction,
      };
      fakeDetailStore.progressBanner.set(mockProgressBanner);
      fakeDetailStore.applicationDetails.set({ applicationType: ApplicationType.NewRegistration, registrationDetailType: 'INDIVIDUAL_MELTERS_LICENCE' });

      bannerConfigService = TestBed.inject(ProgressBannerConfigService);
      const result = bannerConfigService.getInfoBannerConfig();

      tick();
      const bannerConfig = result()!;
      expect(bannerConfig.i18n).toBe(
        'i18n.detail.info-banner.business-partner.description.NEW_REGISTRATION.PRECONDITIONS_NOT_MET.AWAITING_CUSTOMER_ACTION.INDIVIDUAL_MELTERS_LICENCE_MARK',
      );
      expect(bannerConfig.link?.i18n).toBe(
        'i18n.detail.info-banner.business-partner.description.NEW_REGISTRATION.PRECONDITIONS_NOT_MET.AWAITING_CUSTOMER_ACTION.INDIVIDUAL_MELTERS_LICENCE_MARK.link',
      );
    }));

    it('should append INDIVIDUAL_MELTERS_MARK suffix for AwaitingCustomerAction link key', fakeAsync((): void => {
      const mockProgressBanner: ProgressBannerDto = {
        state: StateEnum.PreconditionsNotMet,
        applicationStatus: ApplicationStatus.AwaitingCustomerAction,
      };
      fakeDetailStore.progressBanner.set(mockProgressBanner);
      fakeDetailStore.applicationDetails.set({ applicationType: ApplicationType.NewRegistration, registrationDetailType: 'INDIVIDUAL_MELTERS_MARK' });

      bannerConfigService = TestBed.inject(ProgressBannerConfigService);
      const result = bannerConfigService.getInfoBannerConfig();

      tick();
      const bannerConfig = result()!;
      expect(bannerConfig.i18n).toBe(
        'i18n.detail.info-banner.business-partner.description.NEW_REGISTRATION.PRECONDITIONS_NOT_MET.AWAITING_CUSTOMER_ACTION.INDIVIDUAL_MELTERS_MARK',
      );
      expect(bannerConfig.link?.i18n).toBe(
        'i18n.detail.info-banner.business-partner.description.NEW_REGISTRATION.PRECONDITIONS_NOT_MET.AWAITING_CUSTOMER_ACTION.INDIVIDUAL_MELTERS_MARK.link',
      );
    }));
  });

  describe('resolveI18nKey for PURCHASE_REGISTRATION type', (): void => {
    beforeEach((): void => {
      fakeAuthorizationService.isAuthorizedAsEmployee.mockReturnValue(of(false));
      fakeAuthorizationService.getAuthorizedBusinessPartnerId.mockReturnValue(of('12345'));
      jest.spyOn(translateService, 'instant').mockImplementation((key: string | string[]) => {
        if (typeof key === 'string' && key.endsWith('.PURCHASE_REGISTRATION')) {
          return 'translated';
        }
        return key as string;
      });
    });

    it.each([
      { state: StateEnum.PreconditionsNotMet, status: ApplicationStatus.Draft },
      { state: StateEnum.PreconditionsNotMet, status: ApplicationStatus.AwaitingPayment },
      { state: StateEnum.Approved, status: ApplicationStatus.Approved },
    ])(
      'should append PURCHASE_REGISTRATION suffix to the NEW_REGISTRATION description key when state is $state and status $status',
      fakeAsync(({ state, status }: { state: typeof StateEnum.PreconditionsNotMet; status: ApplicationStatus }): void => {
        const mockProgressBanner: ProgressBannerDto = { state, applicationStatus: status };
        fakeDetailStore.progressBanner.set(mockProgressBanner);
        fakeDetailStore.applicationDetails.set({ applicationType: ApplicationType.NewRegistration, registrationDetailType: 'PURCHASE_REGISTRATION' });

        bannerConfigService = TestBed.inject(ProgressBannerConfigService);
        const result = bannerConfigService.getInfoBannerConfig();

        tick();
        const bannerConfig = result()!;
        expect(bannerConfig.i18n).toBe(`i18n.detail.info-banner.business-partner.description.NEW_REGISTRATION.${state}.${status}.PURCHASE_REGISTRATION`);
      }),
    );

    it.each([
      { state: StateEnum.PreconditionsNotMet, status: ApplicationStatus.Draft },
      { state: StateEnum.ReadyForUserAction, status: ApplicationStatus.Draft },
    ])(
      'should append PURCHASE_REGISTRATION suffix to the DELETION title and description keys when state is $state and status $status',
      fakeAsync(({ state, status }: { state: typeof StateEnum.PreconditionsNotMet; status: ApplicationStatus }): void => {
        const mockProgressBanner: ProgressBannerDto = { state, applicationStatus: status };
        fakeDetailStore.progressBanner.set(mockProgressBanner);
        fakeDetailStore.applicationDetails.set({ applicationType: ApplicationType.Deletion, registrationDetailType: 'PURCHASE_REGISTRATION' });

        bannerConfigService = TestBed.inject(ProgressBannerConfigService);
        const result = bannerConfigService.getInfoBannerConfig();

        tick();
        const bannerConfig = result()!;
        expect(bannerConfig.title?.i18n).toBe(`i18n.detail.info-banner.business-partner.title.DELETION.${state}.${status}.PURCHASE_REGISTRATION`);
        expect(bannerConfig.i18n).toBe(`i18n.detail.info-banner.business-partner.description.DELETION.${state}.${status}.PURCHASE_REGISTRATION`);
      }),
    );

    it('should append PURCHASE_REGISTRATION suffix to the DELETION APPROVED description key', fakeAsync((): void => {
      const mockProgressBanner: ProgressBannerDto = { state: StateEnum.Approved, applicationStatus: ApplicationStatus.Approved };
      fakeDetailStore.progressBanner.set(mockProgressBanner);
      fakeDetailStore.applicationDetails.set({ applicationType: ApplicationType.Deletion, registrationDetailType: 'PURCHASE_REGISTRATION' });

      bannerConfigService = TestBed.inject(ProgressBannerConfigService);
      const result = bannerConfigService.getInfoBannerConfig();

      tick();
      const bannerConfig = result()!;
      expect(bannerConfig.i18n).toBe('i18n.detail.info-banner.business-partner.description.DELETION.APPROVED.APPROVED.PURCHASE_REGISTRATION');
    }));

    it('should not add an input-scs link for NEW_REGISTRATION DRAFT and PURCHASE_REGISTRATION', fakeAsync((): void => {
      const mockProgressBanner: ProgressBannerDto = { state: StateEnum.PreconditionsNotMet, applicationStatus: ApplicationStatus.Draft };
      fakeDetailStore.progressBanner.set(mockProgressBanner);
      fakeDetailStore.applicationDetails.set({ applicationType: ApplicationType.NewRegistration, registrationDetailType: 'PURCHASE_REGISTRATION' });

      bannerConfigService = TestBed.inject(ProgressBannerConfigService);
      const result = bannerConfigService.getInfoBannerConfig();

      tick();
      const bannerConfig = result()!;
      expect(bannerConfig.link).toBeUndefined();
    }));
  });
});
