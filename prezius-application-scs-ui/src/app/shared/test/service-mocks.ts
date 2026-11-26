import { Router } from '@angular/router';
import { QdAuthConfigState, QdAuthenticationService, QdAuthorizationService, QdClaims, QdConfigService, QdRoleFilter } from '@quadrel-enterprise-ui/auth';
import { Observable, of, Subject } from 'rxjs';
import { QdDialogAuthSessionEndService, QdDialogService } from '@quadrel-enterprise-ui/framework';
import { DialogRef } from '@angular/cdk/dialog';
import { ServiceURLsService } from '../../modules/openapi';

export const mockRouter: Partial<Router> = {
  navigate: jest.fn(),
  events: of() as any,
  routerState: { root: { snapshot: {} } } as any,
};

export const fakeAuthenticationService: Partial<QdAuthenticationService> = {
  registerBeforeSessionLogoutHandler: (): void => {},
  getClaims(): Observable<QdClaims> {
    return of();
  },
};

export const fakeLogoutHandler = () => of();

export const fakeAuthSupportService: Partial<QdDialogAuthSessionEndService> = {
  getLogoutHandler: () => fakeLogoutHandler,
};

export const fakeConfigService: Partial<QdConfigService> = {
  get config$(): Observable<QdAuthConfigState> {
    return of({} as QdAuthConfigState);
  },
};

export const fakeServiceUrlsService = {
  getServiceUrls: () =>
    of({
      preziusInputServiceBaseUrl: 'http://localhost:4205/prezius-input',
      preziusRegisterServiceBaseUrl: 'http://localhost:4290/prezius-register/',
      preziusMatchmakingServiceBaseUrl: 'http://localhost:4221/prezius-matchmaking/',
      preziusBillingServiceBaseUrl: 'http://localhost:4203/prezius-billing/',
      preziusOrderServiceBaseUrl: 'http://localhost:4200/prezius-order/',
      preziusAnalysisServiceBaseUrl: 'http://localhost:4269/prezius-analysis/',
      preziusReportingServiceBaseUrl: 'http://localhost:4206/prezius-reporting/',
      preziusAuditServiceBaseUrl: 'http://localhost:4265/prezius-audit/',
    }),
} as unknown as ServiceURLsService;

export const createFakeDialogService = (): Partial<QdDialogService> => ({
  open: jest.fn().mockReturnValue({} as DialogRef),
  clearPageDialogCanClose: jest.fn(),
  pageDialogCanClose$: of(null) as any,
});

export const fakeDialogService: Partial<QdDialogService> = createFakeDialogService();

export const createFakeDialogRef = (data: Record<string, unknown> = {}): Partial<DialogRef<any>> => ({
  close: jest.fn(),
  keydownEvents: new Subject<KeyboardEvent>() as any,
  config: { data } as any,
});

export const fakeDialogRefCloseFunctions: Partial<DialogRef<any>> = {
  close(_?: any): void {},
};

export const fakeAuthorizationService: Partial<QdAuthorizationService> = {
  hasRole: (roleFilterOrSystem: string | QdRoleFilter, resource?: string, operation?: string): Observable<boolean> => {
    return new Observable<boolean>();
  },
  getPartnersMatchingRole: (filter: QdRoleFilter): Observable<string[]> => {
    return new Observable<string[]>();
  },
  hasRoleForAllPartners: (filter: any): Observable<boolean> => {
    return of(false);
  },
};
