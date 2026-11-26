import { ComponentFixture, TestBed } from '@angular/core/testing';

import { ApplicationsOverview } from './applications-overview';
import { Store, StoreModule } from '@ngrx/store';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { TranslateModule } from '@ngx-translate/core';
import { MockStore, provideMockStore } from '@ngrx/store/testing';
import { NO_ERRORS_SCHEMA, signal } from '@angular/core';
import { featureFlagsSelector, FF_DFEA_4162_INBOX_AND_PRESET_FILTER } from '../../shared/store/selectors/feature-flags.selector';
import { FeatureFlags } from '../../shared/model/feature-flags.model';
import { provideHttpClient } from '@angular/common/http';
import { QdAuthenticationService, QdAuthorizationService, QdConfigService } from '@quadrel-enterprise-ui/auth';
import { QdDialogAuthSessionEndService } from '@quadrel-enterprise-ui/framework';
import { fakeAuthenticationService, fakeAuthorizationService, fakeAuthSupportService, fakeConfigService } from '../../shared/test/service-mocks';
import { OverviewStore } from './overview-store';
import { ApplicationStartOptionsResponseDto, ApplicationStatus, BusinessPartnerDto, SearchApplicationsService } from '../../modules/openapi';
import { By } from '@angular/platform-browser';
import { Observable, of } from 'rxjs';

describe('ApplicationsOverview', (): void => {
  let component: ApplicationsOverview;
  let fixture: ComponentFixture<ApplicationsOverview>;
  let store: MockStore;
  let mockFeatureFlags: FeatureFlags;

  const mockBusinessPartners: BusinessPartnerDto[] = [
    {
      id: '1000131412',
      name: 'Altersheim Mels',
      addressStreet: 'Teststrasse',
      zipCode: '3027',
      city: 'Zollywood',
      phoneNumber: '+41 7891234567',
      email: 'metallo.prezioso@bazg.admin.ch',
    },
    {
      id: '1000131417',
      name: 'BAUMET AG',
      addressStreet: 'Preziosostrasse',
      zipCode: '3072',
      city: 'Testcity',
      phoneNumber: '+41 7891234567',
      email: 'metallo.prezioso@bazg.admin.ch',
    },
  ];

  const fakeStoreFunctions = {
    startOptions: signal({} as ApplicationStartOptionsResponseDto),
    getContentData: jest.fn(),
    createApplication: jest.fn(),
    businessPartners: signal(mockBusinessPartners),
    isEmployee: signal(false),
    loading: signal(false),
  };

  const mockSearchApplicationsService = {
    searchApplications: jest.fn().mockReturnValue(of({ content: [], totalElements: 0 }) as any),
  };

  beforeEach((): void => {
    mockFeatureFlags = {
      PREZIUS_TEST_FEATURE_FLAG: false,
      DFEA_4162_INBOX_AND_PRESET_FILTER: false,
      PREZIUS_3_0: false,
    };

    TestBed.configureTestingModule({
      imports: [TranslateModule.forRoot(), ApplicationsOverview, StoreModule.forRoot({})],
      providers: [
        provideMockStore({
          selectors: [
            {
              selector: featureFlagsSelector,
              value: mockFeatureFlags,
            },
          ],
        }),
        { provide: OverviewStore, useValue: fakeStoreFunctions },
        { provide: QdDialogAuthSessionEndService, useValue: fakeAuthSupportService },
        { provide: QdAuthorizationService, useValue: fakeAuthorizationService },
        { provide: QdAuthenticationService, useValue: fakeAuthenticationService },
        { provide: QdConfigService, useValue: fakeConfigService },
        { provide: SearchApplicationsService, useValue: mockSearchApplicationsService },
        provideHttpClientTesting(),
        provideHttpClient(),
      ],
      schemas: [NO_ERRORS_SCHEMA],
    });
    fixture = TestBed.createComponent(ApplicationsOverview);
    store = TestBed.inject(Store) as MockStore;
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', (): void => {
    expect(component).toBeTruthy();
  });

  describe('pageConfig', () => {
    it('should have a pageConfig with an enabled create button if the user is a business partner', () => {
      fakeStoreFunctions.isEmployee.set(false);

      expect(component['pageConfig']()).toMatchObject({
        pageTypeConfig: {
          customActions: [
            {
              isDisabled: false,
            },
          ],
        },
      });
    });

    it('should have a pageConfig with a disabled create button if the user is an employee', () => {
      fakeStoreFunctions.isEmployee.set(true);

      expect(component['pageConfig']()).toMatchObject({
        pageTypeConfig: {
          customActions: [
            {
              isDisabled: true,
            },
          ],
        },
      });
    });
  });

  describe('EMK employee view', () => {
    beforeEach(() => {
      mockFeatureFlags.DFEA_4162_INBOX_AND_PRESET_FILTER = true;
      fakeStoreFunctions.isEmployee.set(true);
      store.overrideSelector(featureFlagsSelector, mockFeatureFlags);
      store.overrideSelector(FF_DFEA_4162_INBOX_AND_PRESET_FILTER, true);
      store.refreshState();
      fixture = TestBed.createComponent(ApplicationsOverview);
      component = fixture.componentInstance;
      fixture.detectChanges();
    });

    it('should display tabs when user is employee', () => {
      const tabs = fixture.debugElement.query(By.css('[data-test-id="e2e-applications-overview-tabs"]'));
      expect(tabs).toBeTruthy();
    });

    it('should display inbox tab', () => {
      const inboxTabConfig = component['inboxTabConfig'];
      expect(inboxTabConfig).toBeDefined();
      expect(inboxTabConfig.label?.i18n).toBe('i18n.overview.tabs.inbox.title');
    });

    it('should display at business partner tab', () => {
      const atBusinessPartnerTabConfig = component['atBusinessPartnerTabConfig'];
      expect(atBusinessPartnerTabConfig).toBeDefined();
      expect(atBusinessPartnerTabConfig.label?.i18n).toBe('i18n.overview.tabs.atBusinessPartner.title');
    });

    it('should display all applications tab', () => {
      const allApplicationsTabConfig = component['allApplicationsTabConfig'];
      expect(allApplicationsTabConfig).toBeDefined();
      expect(allApplicationsTabConfig.label?.i18n).toBe('i18n.overview.tabs.allApplications.title');
    });

    it('should preserve the selected tab and keep each table state separate in the URL', () => {
      expect(component['pageTabsConfig'].connectWithRouter).toBe(true);
      expect([component['inboxTabConfig'].name, component['atBusinessPartnerTabConfig'].name, component['allApplicationsTabConfig'].name]).toEqual([
        'inbox',
        'at-business-partner',
        'all-applications',
      ]);
      expect([component['inboxTableConfig']().tableUid, component['atBusinessPartnerTableConfig']().tableUid, component['allApplicationsTableConfig']().tableUid]).toEqual([
        'inbox',
        'at-business-partner',
        'all-applications',
      ]);
    });

    it('should have inbox tab config with counter', (done) => {
      const inboxTabConfig = component['inboxTabConfig'];
      expect(inboxTabConfig.counters).toBeDefined();
      expect(inboxTabConfig.counters).toBeInstanceOf(Observable);
      (inboxTabConfig.counters as Observable<any>).subscribe((c) => {
        expect(c).toEqual({ positive: 0 });
        done();
      });

      expect(inboxTabConfig.label?.i18n).toBe('i18n.overview.tabs.inbox.title');
    });

    it('should have inbox table config with preset status filter for SUBMITTED and READY_FOR_APPROVAL', () => {
      const inboxTableConfig = component['inboxTableConfig']();
      expect(inboxTableConfig.presetStatusFilter).toEqual([ApplicationStatus.Submitted, ApplicationStatus.ReadyForApproval]);
      expect(inboxTableConfig.isEmployee).toBe(true);
      expect(inboxTableConfig.businessPartners).toEqual(mockBusinessPartners);
      expect(inboxTableConfig.tableDataResolver).toBeDefined();
    });

    it('should have at business partner table config with preset status filter', () => {
      const atBusinessPartnerTableConfig = component['atBusinessPartnerTableConfig']();
      expect(atBusinessPartnerTableConfig.presetStatusFilter).toEqual([
        ApplicationStatus.CustomerReviewRequested,
        ApplicationStatus.AwaitingCustomerAction,
        ApplicationStatus.FinalReworkRequested,
        ApplicationStatus.AwaitingPayment,
      ]);
      expect(atBusinessPartnerTableConfig.isEmployee).toBe(true);
      expect(atBusinessPartnerTableConfig.tableDataResolver).toBeDefined();
    });

    it('should have all applications table config without preset status filter', () => {
      const allApplicationsTableConfig = component['allApplicationsTableConfig']();
      expect(allApplicationsTableConfig.presetStatusFilter).toBeUndefined();
      expect(allApplicationsTableConfig.isEmployee).toBe(true);
      expect(allApplicationsTableConfig.tableDataResolver).toBeDefined();
    });

    it('should not display single applications table', () => {
      const singleTable = fixture.debugElement.query(By.css('[data-test-id="e2e-applications-table"]'));
      expect(singleTable).toBeNull();
    });
  });

  describe('EMK employee view with feature flag disabled', () => {
    beforeEach(() => {
      mockFeatureFlags.DFEA_4162_INBOX_AND_PRESET_FILTER = false;
      fakeStoreFunctions.isEmployee.set(true);
      store.overrideSelector(featureFlagsSelector, mockFeatureFlags);
      store.overrideSelector(FF_DFEA_4162_INBOX_AND_PRESET_FILTER, false);
      store.refreshState();
      fixture = TestBed.createComponent(ApplicationsOverview);
      component = fixture.componentInstance;
      fixture.detectChanges();
    });

    it('should not display tabs', () => {
      const tabs = fixture.debugElement.query(By.css('[data-test-id="e2e-applications-overview-tabs"]'));
      expect(tabs).toBeNull();
    });

    it('should display single applications table', () => {
      const singleTable = fixture.debugElement.query(By.css('[data-test-id="e2e-applications-table"]'));
      expect(singleTable).toBeTruthy();
    });
  });

  describe('Business Partner view', () => {
    beforeEach(() => {
      mockFeatureFlags.DFEA_4162_INBOX_AND_PRESET_FILTER = true;
      fakeStoreFunctions.isEmployee.set(false);
      store.overrideSelector(featureFlagsSelector, mockFeatureFlags);
      store.refreshState();
      fixture = TestBed.createComponent(ApplicationsOverview);
      component = fixture.componentInstance;
      fixture.detectChanges();
    });

    it('should not display tabs when user is not employee', () => {
      const tabs = fixture.debugElement.query(By.css('[data-test-id="e2e-applications-overview-tabs"]'));
      expect(tabs).toBeNull();
    });

    it('should display single applications table', () => {
      const singleTable = fixture.debugElement.query(By.css('[data-test-id="e2e-applications-table"]'));
      expect(singleTable).toBeTruthy();
    });
  });

  describe('openApplicationCreationDialog', () => {
    it('should open dialog when called', () => {
      const dialogService = (component as any)['dialogService'];
      jest.spyOn(dialogService, 'open');

      component.openApplicationCreationDialog();

      expect(dialogService.open).toHaveBeenCalled();
    });
  });
});
