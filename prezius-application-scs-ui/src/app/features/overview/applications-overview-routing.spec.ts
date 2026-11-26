import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { Component, NO_ERRORS_SCHEMA, signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { By } from '@angular/platform-browser';
import { NavigationEnd, Router, RouterOutlet, Routes, provideRouter } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { Store, StoreModule } from '@ngrx/store';
import { TranslateModule } from '@ngx-translate/core';
import { QdAuthenticationService, QdAuthorizationService, QdConfigService } from '@quadrel-enterprise-ui/auth';
import {
  QdDialogAuthSessionEndService,
  QdFilterComponent,
  QdFilterService,
  QdFrameworkModule,
  QdPageTabsComponent,
  QdShellConfig,
  QdShellModule,
  qdBackToOverview,
} from '@quadrel-enterprise-ui/framework';
import { filter, firstValueFrom, of, take } from 'rxjs';
import {
  ApplicationListItemDto,
  ApplicationStatus,
  ApplicationType,
  GetApplicationsPageResponseDto,
  RegistrationDetailType,
  SearchApplicationsService,
} from '../../modules/openapi';
import { appEnvironment } from '../../../environments/environment';
import { featureFlagsReceived } from '../../shared/store/actions/feature-flag.action';
import { featureFlagsReducer } from '../../shared/store/reducers/feature-flags.reducer';
import { fakeAuthenticationService, fakeAuthorizationService, fakeAuthSupportService, fakeConfigService } from '../../shared/test/service-mocks';
import { ApplicationsOverview } from './applications-overview';
import { OverviewStore } from './overview-store';

const overviewPath = '/views/overview';
const backToOverview = qdBackToOverview(overviewPath);
// These integration tests render the full framework shell across several navigations.
const routingTestTimeoutMs: number = 15000;

@Component({
  standalone: true,
  template: '',
})
class ApplicationDetailRouteStub {}

@Component({
  standalone: true,
  imports: [QdShellModule],
  template: '<qd-shell [config]="shellConfig"></qd-shell>',
})
class ShellRouteHost {
  protected readonly shellConfig: QdShellConfig = {
    title: { i18n: 'test.title' },
    hasSearch: false,
    isInternal: true,
  };
}

@Component({
  standalone: true,
  imports: [RouterOutlet],
  template: '<router-outlet></router-outlet>',
})
class LayoutRouteHost {}

const routes: Routes = [
  {
    path: '',
    component: ShellRouteHost,
    children: [
      {
        path: '',
        component: LayoutRouteHost,
        children: [
          { path: 'views/overview', component: ApplicationsOverview },
          {
            path: 'views/application/:applicationId',
            component: ApplicationDetailRouteStub,
            data: { previousHref: backToOverview },
          },
        ],
      },
    ],
  },
];

const application: ApplicationListItemDto = {
  id: 'application-1',
  applicationType: ApplicationType.NewRegistration,
  registrationDetailType: RegistrationDetailType.ResponsibilityMark,
  submittedAt: '2025-01-01T00:00:00Z',
  status: ApplicationStatus.Submitted,
  businessPartnerId: '1000131412',
  businessPartnerName: 'Test partner',
  businessId: '250101-ABCD-00-000001',
};

async function stabilize(harness: RouterTestingHarness): Promise<void> {
  await harness.fixture.whenStable();
  harness.fixture.detectChanges();
  await harness.fixture.whenStable();
  harness.fixture.detectChanges();
}

function activeRoute(harness: RouterTestingHarness) {
  const route = harness.routeDebugElement;
  if (!route) {
    throw new Error('No active route component');
  }
  return route;
}

function expectSecondPageVisible(harness: RouterTestingHarness, tableSelector: string): void {
  const pageIndicator = activeRoute(harness).query(By.css(`${tableSelector} qd-table-paginator .paginator-current-page`));
  if (!pageIndicator) {
    throw new Error('Applications page indicator is not rendered');
  }
  expect(pageIndicator.nativeElement.textContent).toContain('11');
  expect(pageIndicator.nativeElement.textContent).toContain('20');
}

async function applyFilterAndAdvancePage(harness: RouterTestingHarness): Promise<void> {
  const filterElement = activeRoute(harness).query(By.directive(QdFilterComponent));
  if (!filterElement) {
    throw new Error('Applications filter is not rendered');
  }
  const filter = filterElement.componentInstance as QdFilterComponent;
  const filterService = TestBed.inject(QdFilterService);
  filterService.setFilterSelection(filter.filterId, { status: [ApplicationStatus.Submitted] });
  filter.clickFilter();
  await stabilize(harness);

  const nextPageButton = activeRoute(harness).query(By.css('qd-table-paginator button.forward'));
  if (!nextPageButton) {
    throw new Error('Applications paginator is not rendered');
  }
  nextPageButton.nativeElement.click();
  await stabilize(harness);
}

async function returnToOverview(harness: RouterTestingHarness, router: Router): Promise<void> {
  const backButton = activeRoute(harness).query(By.css('button.back-link'));
  if (!backButton) {
    throw new Error('Overview back button is not rendered');
  }
  const overviewNavigation = firstValueFrom(
    router.events.pipe(
      filter((event): event is NavigationEnd => event instanceof NavigationEnd && event.urlAfterRedirects.startsWith(overviewPath)),
      take(1),
    ),
  );
  backButton.nativeElement.click();
  await overviewNavigation;
  await stabilize(harness);
}

describe('ApplicationsOverview router state', (): void => {
  let store: Store;
  let router: Router;
  let harness: RouterTestingHarness;

  beforeAll((): void => {
    if (typeof globalThis.structuredClone !== 'function') {
      globalThis.structuredClone = <T>(value: T): T => JSON.parse(JSON.stringify(value)) as T;
    }
  });

  beforeEach(async (): Promise<void> => {
    const searchApplicationsService = {
      searchApplications: jest.fn((_filter: string, _sort: string, page: number, size: number) =>
        of({
          content: [application],
          pageNumber: page,
          pageSize: size,
          totalElements: 30,
          totalPages: 3,
        } satisfies GetApplicationsPageResponseDto),
      ),
    };

    await TestBed.configureTestingModule({
      imports: [TranslateModule.forRoot(), StoreModule.forRoot({ featureFlags: featureFlagsReducer }), QdFrameworkModule.forRoot(appEnvironment)],
      providers: [
        provideRouter(routes),
        { provide: OverviewStore, useValue: { businessPartners: signal([]), isEmployee: signal(true) } },
        { provide: QdDialogAuthSessionEndService, useValue: fakeAuthSupportService },
        { provide: QdAuthorizationService, useValue: fakeAuthorizationService },
        { provide: QdAuthenticationService, useValue: fakeAuthenticationService },
        { provide: QdConfigService, useValue: fakeConfigService },
        { provide: SearchApplicationsService, useValue: searchApplicationsService },
        provideHttpClient(),
        provideHttpClientTesting(),
      ],
      schemas: [NO_ERRORS_SCHEMA],
    }).compileComponents();

    store = TestBed.inject(Store);
    router = TestBed.inject(Router);
    harness = await RouterTestingHarness.create();
  });

  it(
    'synchronizes and restores the selected tab, filter, and page when tabs are enabled',
    async (): Promise<void> => {
      store.dispatch(
        featureFlagsReceived({
          featureFlags: { PREZIUS_TEST_FEATURE_FLAG: false, DFEA_4162_INBOX_AND_PRESET_FILTER: true, PREZIUS_3_0: false },
        }),
      );
      await harness.navigateByUrl(`${overviewPath}?tab=inbox`, ShellRouteHost);
      await stabilize(harness);

      const allApplicationsTab = activeRoute(harness).query(By.css('[data-test-id="e2e-applications-overview-tabs-header-2"]'));
      if (!allApplicationsTab) {
        throw new Error('Applications tabs are not rendered');
      }
      allApplicationsTab.nativeElement.click();
      await stabilize(harness);

      expect(activeRoute(harness).query(By.css('[data-test-id="e2e-all-applications-table"]'))).toBeTruthy();
      await applyFilterAndAdvancePage(harness);
      const paramsBeforeLeaving = router.parseUrl(router.url).queryParams;
      expect(paramsBeforeLeaving['tab']).toBe('all-applications');
      expect(paramsBeforeLeaving['all-applications.filter']).toContain('SUBMITTED');
      expect(paramsBeforeLeaving['all-applications.page']).toBe('2');

      await router.navigateByUrl('/views/application/1');
      await stabilize(harness);
      await returnToOverview(harness, router);

      expect(router.parseUrl(router.url).queryParams).toMatchObject({
        tab: 'all-applications',
        'all-applications.filter': paramsBeforeLeaving['all-applications.filter'],
        'all-applications.page': '2',
      });
      const restoredTabsElement = activeRoute(harness).query(By.directive(QdPageTabsComponent));
      if (!restoredTabsElement) {
        throw new Error('Applications tabs are not rendered after returning');
      }
      expect((restoredTabsElement.componentInstance as QdPageTabsComponent).selected?.config.name).toBe('all-applications');
      expectSecondPageVisible(harness, '[data-test-id="e2e-all-applications-table"]');
      const restoredFilter = activeRoute(harness).query(By.directive(QdFilterComponent)).componentInstance as QdFilterComponent;
      expect(await firstValueFrom(restoredFilter.getCurrentFilterUrlParameterString())).toContain('SUBMITTED');
    },
    routingTestTimeoutMs,
  );

  it(
    'synchronizes and restores the filter and page without tabs',
    async (): Promise<void> => {
      store.dispatch(
        featureFlagsReceived({
          featureFlags: { PREZIUS_TEST_FEATURE_FLAG: false, DFEA_4162_INBOX_AND_PRESET_FILTER: false, PREZIUS_3_0: false },
        }),
      );
      await harness.navigateByUrl(overviewPath, ShellRouteHost);
      await stabilize(harness);

      await applyFilterAndAdvancePage(harness);
      const paramsBeforeLeaving = router.parseUrl(router.url).queryParams;
      expect(paramsBeforeLeaving['tab']).toBeUndefined();
      expect(paramsBeforeLeaving['all-applications.filter']).toContain('SUBMITTED');
      expect(paramsBeforeLeaving['all-applications.page']).toBe('2');

      await router.navigateByUrl('/views/application/1');
      await stabilize(harness);
      await returnToOverview(harness, router);

      expect(router.parseUrl(router.url).queryParams).toMatchObject({
        'all-applications.filter': paramsBeforeLeaving['all-applications.filter'],
        'all-applications.page': '2',
      });
      expectSecondPageVisible(harness, '[data-test-id="e2e-applications-table"]');
      const restoredFilter = activeRoute(harness).query(By.directive(QdFilterComponent)).componentInstance as QdFilterComponent;
      expect(await firstValueFrom(restoredFilter.getCurrentFilterUrlParameterString())).toContain('SUBMITTED');
    },
    routingTestTimeoutMs,
  );
});
