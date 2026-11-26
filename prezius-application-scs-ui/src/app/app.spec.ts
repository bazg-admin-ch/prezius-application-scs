import { TranslateModule } from '@ngx-translate/core';
import { QdAuthenticationService, QdClaims, QdConfigService } from '@quadrel-enterprise-ui/auth';
import { App, EXTERNAL_NAVIGATOR } from './app';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { QdDialogAuthSessionEndService, QdShellConfig, QdShellNavigationConfig } from '@quadrel-enterprise-ui/framework';
import { NO_ERRORS_SCHEMA } from '@angular/core';
import { fakeAuthenticationService, fakeAuthSupportService, fakeConfigService, fakeServiceUrlsService, mockRouter } from './shared/test/service-mocks';
import { RouterLink, RouterOutlet } from '@angular/router';
import { provideHttpClient } from '@angular/common/http';
import { AppRoutingModule } from './app-routing.module';
import { EffectsModule } from '@ngrx/effects';
import { Store, StoreModule } from '@ngrx/store';
import { featureFlagsReducer } from './shared/store/reducers/feature-flags.reducer';
import { featureFlagsReceived } from './shared/store/actions/feature-flag.action';
import { FeatureFlags } from './shared/model/feature-flags.model';
import { ServiceURLsService } from './modules/openapi';
import { Router } from '@angular/router';
import { of } from 'rxjs';

const buildCommonImports = () => [
  TranslateModule.forRoot(),
  App,
  StoreModule.forRoot({ featureFlags: featureFlagsReducer }),
  EffectsModule.forRoot({}),
  AppRoutingModule,
  RouterLink,
  RouterOutlet,
];

const buildCommonProviders = () => [
  provideHttpClient(),
  provideHttpClientTesting(),
  { provide: QdDialogAuthSessionEndService, useValue: fakeAuthSupportService },
  { provide: QdAuthenticationService, useValue: fakeAuthenticationService },
  { provide: QdConfigService, useValue: fakeConfigService },
  { provide: ServiceURLsService, useValue: fakeServiceUrlsService },
  { provide: EXTERNAL_NAVIGATOR, useValue: jest.fn() },
  { provide: Router, useValue: mockRouter },
];

describe('App', (): void => {
  let component: App;
  let fixture: ComponentFixture<App>;
  let authenticationService: QdAuthenticationService;
  let store: Store;

  beforeEach(async (): Promise<void> => {
    await TestBed.configureTestingModule({
      imports: buildCommonImports(),
      providers: buildCommonProviders(),
      schemas: [NO_ERRORS_SCHEMA],
    }).compileComponents();
    store = TestBed.inject(Store);
    store.dispatch(featureFlagsReceived({ featureFlags: { PREZIUS_3_0: true } as FeatureFlags }));
  });

  beforeEach((): void => {
    fixture = TestBed.createComponent(App);
    component = fixture.componentInstance;
    authenticationService = TestBed.inject(QdAuthenticationService);
    fixture.detectChanges();
  });

  it('should create', (): void => {
    expect(component).toBeTruthy();
  });

  it('should register logout handler', (): void => {
    const registerLogoutHandler = jest.spyOn(authenticationService, 'registerBeforeSessionLogoutHandler');
    component.ngOnInit();
    expect(registerLogoutHandler).toHaveBeenCalled();
  });

  it('should generate the shellConfig$ when ngOnInit is called', (done: jest.DoneCallback): void => {
    component.ngOnInit();
    component.shellConfig$.subscribe((config: QdShellConfig): void => {
      expect(config).toBeTruthy();
      expect(config.title).toEqual({ i18n: 'i18n.application.title' });
      expect(config.serviceNavigation?.showLanguages).toBeTruthy();
      expect(config.serviceNavigation?.showNotifications).toBeTruthy();
      expect(config.serviceNavigation?.showEportalServices).toBeTruthy();
      expect(config.serviceNavigation?.showProfile).toBeTruthy();
      expect(config.serviceNavigation?.languageList).toEqual(['de', 'fr', 'it', 'en']);
      expect(config.isInternal).toBeTruthy();
      expect(config.isFooterSticky).toBeTruthy();
      done();
    });
  });

  it('should show always preziusInfo', (done: jest.DoneCallback): void => {
    jest.spyOn(authenticationService, 'getClaims').mockReturnValue(of({ userroles: [], bproles: {} } as unknown as QdClaims));
    component.ngOnInit();
    component.shellConfig$.subscribe((config: QdShellConfig): void => {
      expect(config.navigation).toHaveLength(1);
      expect(config.navigation![0].i18n).toBe('i18n.navigation.preziusInfo');
      expect(config.navigation![0].icon).toBe('circleInfo');
      done();
    });
  });

  it('should show Reporting for EMK with prezius_@reporting_#read role', (done: jest.DoneCallback): void => {
    jest.spyOn(authenticationService, 'getClaims').mockReturnValue(of({ userroles: ['prezius_@reporting_#read'], bproles: {} } as unknown as QdClaims));
    component.ngOnInit();
    component.shellConfig$.subscribe((config: QdShellConfig): void => {
      const reportingItem = config.navigation?.find((n) => n.i18n === 'i18n.navigation.reporting');
      expect(reportingItem).toBeTruthy();
      expect(reportingItem?.icon).toBe('analytics');
      done();
    });
  });

  it('should show Order for GP with prezius_@order_#read role in bproles', (done: jest.DoneCallback): void => {
    jest.spyOn(authenticationService, 'getClaims').mockReturnValue(of({ userroles: [], bproles: { bp1: ['prezius_@order_#read'] } } as unknown as QdClaims));
    component.ngOnInit();
    component.shellConfig$.subscribe((config: QdShellConfig): void => {
      const orderItem = config.navigation?.find((n) => n.i18n === 'i18n.navigation.orders');
      expect(orderItem).toBeTruthy();
      expect(orderItem?.icon).toBe('cube');
      done();
    });
  });

  it('should show Order for EMK with prezius_@order_#read role', (done: jest.DoneCallback): void => {
    jest.spyOn(authenticationService, 'getClaims').mockReturnValue(of({ userroles: ['prezius_@order_#read'], bproles: {} } as unknown as QdClaims));
    component.ngOnInit();
    component.shellConfig$.subscribe((config: QdShellConfig): void => {
      const orderItem = config.navigation?.find((n) => n.i18n === 'i18n.navigation.orders');
      expect(orderItem).toBeTruthy();
      expect(orderItem?.icon).toBe('cube');
      done();
    });
  });

  it('should show Application for EMK with prezius_@marklicence-application_#read role', (done: jest.DoneCallback): void => {
    jest.spyOn(authenticationService, 'getClaims').mockReturnValue(of({ userroles: ['prezius_@marklicence-application_#read'], bproles: {} } as unknown as QdClaims));
    component.ngOnInit();
    component.shellConfig$.subscribe((config: QdShellConfig): void => {
      const appItem = config.navigation?.find((n) => n.i18n === 'i18n.navigation.application');
      expect(appItem).toBeTruthy();
      expect(appItem?.icon).toBe('licenseDraft');
      done();
    });
  });

  it('should show Application for EMK with prezius_@agreement-application_#read role (OR condition)', (done: jest.DoneCallback): void => {
    jest.spyOn(authenticationService, 'getClaims').mockReturnValue(of({ userroles: ['prezius_@agreement-application_#read'], bproles: {} } as unknown as QdClaims));
    component.ngOnInit();
    component.shellConfig$.subscribe((config: QdShellConfig): void => {
      expect(config.navigation?.some((n) => n.i18n === 'i18n.navigation.application')).toBeTruthy();
      done();
    });
  });

  it('should show Application for GP with prezius_@application_#read role', (done: jest.DoneCallback): void => {
    jest.spyOn(authenticationService, 'getClaims').mockReturnValue(of({ userroles: [], bproles: { bp1: ['prezius_@application_#read'] } } as unknown as QdClaims));
    component.ngOnInit();
    component.shellConfig$.subscribe((config: QdShellConfig): void => {
      const appItem = config.navigation?.find((n) => n.i18n === 'i18n.navigation.application');
      expect(appItem).toBeTruthy();
      expect(appItem?.icon).toBe('licenseDraft');
      done();
    });
  });

  it('should show Billing for GP with prezius_@billing_#read role', (done: jest.DoneCallback): void => {
    jest.spyOn(authenticationService, 'getClaims').mockReturnValue(of({ userroles: [], bproles: { bp1: ['prezius_@billing_#read'] } } as unknown as QdClaims));
    component.ngOnInit();
    component.shellConfig$.subscribe((config: QdShellConfig): void => {
      const appItem = config.navigation?.find((n) => n.i18n === 'i18n.navigation.invoices');
      expect(appItem).toBeTruthy();
      expect(appItem?.icon).toBe('fileText');
      done();
    });
  });

  it('should show Billing for EMK with prezius_@billing_#read role', (done: jest.DoneCallback): void => {
    jest.spyOn(authenticationService, 'getClaims').mockReturnValue(of({ userroles: ['prezius_@billing_#read'], bproles: {} } as unknown as QdClaims));
    component.ngOnInit();
    component.shellConfig$.subscribe((config: QdShellConfig): void => {
      const appItem = config.navigation?.find((n) => n.i18n === 'i18n.navigation.invoices');
      expect(appItem).toBeTruthy();
      expect(appItem?.icon).toBe('fileText');
      done();
    });
  });

  it('should show Matchmaking only for EMK with prezius_@bpmatching_#read role', (done: jest.DoneCallback): void => {
    jest.spyOn(authenticationService, 'getClaims').mockReturnValue(of({ userroles: ['prezius_@bpmatching_#read'], bproles: {} } as unknown as QdClaims));
    component.ngOnInit();
    component.shellConfig$.subscribe((config: QdShellConfig): void => {
      const matchItem = config.navigation?.find((n) => n.i18n === 'i18n.navigation.matchmaking');
      expect(matchItem).toBeTruthy();
      expect(matchItem?.icon).toBe('circleArrow');
      done();
    });
  });

  it('should not show Matchmaking for GP-only (prezius_@bpmatching_#read only in bproles)', (done: jest.DoneCallback): void => {
    jest.spyOn(authenticationService, 'getClaims').mockReturnValue(of({ userroles: [], bproles: { bp1: ['prezius_@bpmatching_#read'] } } as unknown as QdClaims));
    component.ngOnInit();
    component.shellConfig$.subscribe((config: QdShellConfig): void => {
      expect(config.navigation?.some((n) => n.i18n === 'i18n.navigation.matchmaking')).toBeFalsy();
      done();
    });
  });

  it('should show Analysis only for EMK with prezius_@analysis_#read role', (done: jest.DoneCallback): void => {
    jest.spyOn(authenticationService, 'getClaims').mockReturnValue(of({ userroles: ['prezius_@analysis_#read'], bproles: {} } as unknown as QdClaims));
    component.ngOnInit();
    component.shellConfig$.subscribe((config: QdShellConfig): void => {
      const analysisItem = config.navigation?.find((n) => n.i18n === 'i18n.navigation.protocols');
      expect(analysisItem).toBeTruthy();
      expect(analysisItem?.icon).toBe('task');
      done();
    });
  });

  it('should show Audit for EMK with prezius_@auditcase_#read role', (done: jest.DoneCallback): void => {
    jest.spyOn(authenticationService, 'getClaims').mockReturnValue(of({ userroles: ['prezius_@auditcase_#read'], bproles: {} } as unknown as QdClaims));
    component.ngOnInit();
    component.shellConfig$.subscribe((config: QdShellConfig): void => {
      const auditItem: QdShellNavigationConfig | undefined = config.navigation?.find((n: QdShellNavigationConfig): boolean => n.i18n === 'i18n.navigation.audit');
      expect(auditItem).toBeTruthy();
      expect(auditItem?.icon).toBe('eye');
      done();
    });
  });

  it('should show Audit for GP with prezius_@auditcase_#read role in bproles', (done: jest.DoneCallback): void => {
    jest.spyOn(authenticationService, 'getClaims').mockReturnValue(of({ userroles: [], bproles: { bp1: ['prezius_@auditcase_#read'] } } as unknown as QdClaims));
    component.ngOnInit();
    component.shellConfig$.subscribe((config: QdShellConfig): void => {
      const auditItem: QdShellNavigationConfig | undefined = config.navigation?.find((n: QdShellNavigationConfig): boolean => n.i18n === 'i18n.navigation.audit');
      expect(auditItem).toBeTruthy();
      expect(auditItem?.icon).toBe('eye');
      done();
    });
  });

  it('should not show Audit without prezius_@auditcase_#read role', (done: jest.DoneCallback): void => {
    jest.spyOn(authenticationService, 'getClaims').mockReturnValue(of({ userroles: [], bproles: {} } as unknown as QdClaims));
    component.ngOnInit();
    component.shellConfig$.subscribe((config: QdShellConfig): void => {
      expect(config.navigation?.some((n: QdShellNavigationConfig): boolean => n.i18n === 'i18n.navigation.audit')).toBeFalsy();
      done();
    });
  });

  it('should call serviceUrlsService when audit entry handler is called', (done: jest.DoneCallback): void => {
    jest.spyOn(authenticationService, 'getClaims').mockReturnValue(of({ userroles: ['prezius_@auditcase_#read'], bproles: {} } as unknown as QdClaims));
    const serviceUrlsService: ServiceURLsService = TestBed.inject(ServiceURLsService);
    const getServiceUrlsSpy = jest.spyOn(serviceUrlsService, 'getServiceUrls');
    component.ngOnInit();
    component.shellConfig$.subscribe((config: QdShellConfig): void => {
      const auditItem: QdShellNavigationConfig | undefined = config.navigation!.find((n: QdShellNavigationConfig): boolean => n.i18n === 'i18n.navigation.audit');
      auditItem!.handler();
      expect(getServiceUrlsSpy).toHaveBeenCalled();
      expect(TestBed.inject(EXTERNAL_NAVIGATOR)).toHaveBeenCalledWith('http://localhost:4265/prezius-audit/');
      done();
    });
  });

  it('should not show Reporting and Analysis for GP-only', (done: jest.DoneCallback): void => {
    jest
      .spyOn(authenticationService, 'getClaims')
      .mockReturnValue(of({ userroles: [], bproles: { bp1: ['prezius_@reporting_#read', 'prezius_@analysis_#read'] } } as unknown as QdClaims));
    component.ngOnInit();
    component.shellConfig$.subscribe((config: QdShellConfig): void => {
      expect(config.navigation?.some((n) => n.i18n === 'i18n.navigation.reporting')).toBeFalsy();
      expect(config.navigation?.some((n) => n.i18n === 'i18n.navigation.protocols')).toBeFalsy();
      done();
    });
  });

  it('should show all 7 items for EMK with all roles present', (done: jest.DoneCallback): void => {
    jest.spyOn(authenticationService, 'getClaims').mockReturnValue(
      of({
        userroles: [
          'prezius_@marklicence-application_#read',
          'prezius_@bpmatching_#read',
          'prezius_@billing_#read',
          'prezius_@reporting_#read',
          'prezius_@order_#read',
          'prezius_@analysis_#read',
        ],
        bproles: {},
      } as unknown as QdClaims),
    );

    component.ngOnInit();
    component.shellConfig$.subscribe((config: QdShellConfig): void => {
      expect(config.navigation).toHaveLength(7);

      const serviceUrlsService = TestBed.inject(ServiceURLsService);
      const getServiceUrlsSpy = jest.spyOn(serviceUrlsService, 'getServiceUrls');
      getServiceUrlsSpy.mockClear();
      const externalNavigator = TestBed.inject(EXTERNAL_NAVIGATOR);
      const expectedNavigation: Array<{ i18n: string; icon: string; url?: string; isCurrent?: boolean }> = [
        { i18n: 'i18n.navigation.preziusInfo', icon: 'circleInfo', url: 'http://localhost:4290/prezius-register/' },
        { i18n: 'i18n.navigation.application', icon: 'licenseDraft', isCurrent: true },
        { i18n: 'i18n.navigation.matchmaking', icon: 'circleArrow', url: 'http://localhost:4221/prezius-matchmaking/' },
        { i18n: 'i18n.navigation.invoices', icon: 'fileText', url: 'http://localhost:4203/prezius-billing/' },
        { i18n: 'i18n.navigation.reporting', icon: 'analytics', url: 'http://localhost:4206/prezius-reporting/' },
        { i18n: 'i18n.navigation.orders', icon: 'cube', url: 'http://localhost:4200/prezius-order/' },
        { i18n: 'i18n.navigation.protocols', icon: 'task', url: 'http://localhost:4269/prezius-analysis/' },
      ];

      expectedNavigation.forEach((expected, index): void => {
        const actual = config.navigation![index];
        expect(actual.i18n).toBe(expected.i18n);
        expect(actual.icon).toBe(expected.icon);
        expect(actual.isCurrent).toBe(expected.isCurrent);
        actual.handler();
        if (expected.url) {
          expect(externalNavigator).toHaveBeenCalledWith(expected.url);
        } else {
          expect(mockRouter.navigate).toHaveBeenCalledWith(['/']);
        }
      });
      expect(getServiceUrlsSpy).toHaveBeenCalledTimes(6);
      expect(externalNavigator).toHaveBeenCalledTimes(6);

      done();
    });
  });

  it('should navigate to / when application entry handler is called', (done: jest.DoneCallback): void => {
    jest.spyOn(authenticationService, 'getClaims').mockReturnValue(of({ userroles: ['prezius_@marklicence-application_#read'], bproles: {} } as unknown as QdClaims));
    component.ngOnInit();
    component.shellConfig$.subscribe((config: QdShellConfig): void => {
      const appItem = config.navigation!.find((n) => n.i18n === 'i18n.navigation.application');
      appItem!.handler();
      expect(mockRouter.navigate).toHaveBeenCalledWith(['/']);
      done();
    });
  });

  it('should call serviceUrlsService when orders entry handler is called', (done: jest.DoneCallback): void => {
    jest.spyOn(authenticationService, 'getClaims').mockReturnValue(of({ userroles: ['prezius_@order_#read'], bproles: {} } as unknown as QdClaims));
    const serviceUrlsService = TestBed.inject(ServiceURLsService);
    const getServiceUrlsSpy = jest.spyOn(serviceUrlsService, 'getServiceUrls');
    component.ngOnInit();
    component.shellConfig$.subscribe((config: QdShellConfig): void => {
      const ordersItem = config.navigation!.find((n) => n.i18n === 'i18n.navigation.orders');
      ordersItem!.handler();
      expect(getServiceUrlsSpy).toHaveBeenCalled();
      expect(TestBed.inject(EXTERNAL_NAVIGATOR)).toHaveBeenCalledWith('http://localhost:4200/prezius-order/');
      done();
    });
  });
});

describe('App – feature flag PREZIUS_3_0=false (no role-based navigation)', (): void => {
  let component: App;
  let fixture: ComponentFixture<App>;
  let authenticationService: QdAuthenticationService;
  let store: Store;

  beforeEach(async (): Promise<void> => {
    await TestBed.configureTestingModule({
      imports: buildCommonImports(),
      providers: buildCommonProviders(),
      schemas: [NO_ERRORS_SCHEMA],
    }).compileComponents();
    store = TestBed.inject(Store);
    store.dispatch(featureFlagsReceived({ featureFlags: { PREZIUS_3_0: false } as FeatureFlags }));
  });

  beforeEach((): void => {
    fixture = TestBed.createComponent(App);
    component = fixture.componentInstance;
    authenticationService = TestBed.inject(QdAuthenticationService);
    fixture.detectChanges();
  });

  it('should not set navigation when PREZIUS_3_0 is disabled', (done: jest.DoneCallback): void => {
    jest.spyOn(authenticationService, 'getClaims').mockReturnValue(
      of({
        userroles: ['prezius_@marklicence-application_#read'],
        bproles: {},
      } as unknown as QdClaims),
    );
    component.ngOnInit();
    component.shellConfig$.subscribe((config: QdShellConfig): void => {
      expect(config.navigation).toBeUndefined();
      done();
    });
  });
});
