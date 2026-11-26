import { Component, inject, InjectionToken, OnInit } from '@angular/core';
import {
  QdDialogAuthSessionEndService,
  QdNotificationsModule,
  QdShellConfig,
  QdShellModule,
  QdShellNavigationConfig,
  QdShellServiceNavigationEnvironment,
} from '@quadrel-enterprise-ui/framework';
import { QdAuthConfigFull, QdAuthenticationService, QdClaims, QdConfigService } from '@quadrel-enterprise-ui/auth';
import { combineLatestWith, map, Observable, startWith } from 'rxjs';
import { Store } from '@ngrx/store';
import { Router } from '@angular/router';
import { ServiceURLsService } from './modules/openapi';
import { GetServiceUrls200Response } from './modules/openapi';
import { featureFlagsSelector } from './shared/store/selectors/feature-flags.selector';
import { FeatureFlags } from './shared/model/feature-flags.model';
import { AsyncPipe } from '@angular/common';

export const EXTERNAL_NAVIGATOR = new InjectionToken<(url: string) => void>('EXTERNAL_NAVIGATOR', {
  providedIn: 'root',
  factory:
    () =>
    (url: string): void => {
      window.location.href = url;
    },
});

@Component({
  selector: 'app-root',
  templateUrl: './app.html',
  styleUrls: ['./app.scss'],
  standalone: true,
  imports: [QdShellModule, QdNotificationsModule, AsyncPipe],
})
export class App implements OnInit {
  private readonly qdAuthenticationService = inject(QdAuthenticationService);
  private readonly authSupport = inject(QdDialogAuthSessionEndService);
  private readonly qdConfigService = inject(QdConfigService);
  private readonly store = inject(Store);
  private readonly router = inject(Router);
  private readonly serviceUrlsService = inject(ServiceURLsService);
  private readonly externalNavigator = inject(EXTERNAL_NAVIGATOR);

  shellConfig$!: Observable<QdShellConfig>;

  ngOnInit(): void {
    this.qdAuthenticationService.registerBeforeSessionLogoutHandler(this.authSupport.getLogoutHandler());
    this.setShellConfig();
  }

  private setShellConfig(): void {
    this.shellConfig$ = this.qdAuthenticationService.getClaims().pipe(
      startWith(null),
      combineLatestWith(this.qdConfigService.config$, this.store.select(featureFlagsSelector)),
      map(([claims, config, featureFlags]: [QdClaims | null, QdAuthConfigFull, FeatureFlags]): QdShellConfig => {
        return {
          title: { i18n: 'i18n.application.title' },
          hasSearch: false,
          isInternal: true,
          serviceNavigation: {
            languageList: ['de', 'fr', 'it', 'en'],
            showLanguages: true,
            showNotifications: true,
            showEportalServices: true,
            showProfile: true,
            pamsAppId: 'APP05778',
            pamsEnvironment: config.pamsEnvironment as QdShellServiceNavigationEnvironment,
          },
          isFooterSticky: true,
          copyrightInfo: {
            i18n: 'i18n.application.copyrightInfo',
            showYear: true,
          },
          navigation: featureFlags.PREZIUS_3_0 ? this.createNavigation(claims?.bproles ?? {}, claims?.userroles ?? []) : undefined,
        };
      }),
    );
  }

  private createNavigation(bpRoles: { [bpId: string]: string[] }, userroles: string[]): QdShellNavigationConfig[] {
    const isGP = Object.keys(bpRoles).length > 0;
    const isEMK = userroles.length > 0;
    const allRoles = [...userroles, ...Object.values(bpRoles).flat()];
    const hasRole = (role: string): boolean => allRoles.some((r) => r.includes(role));
    const entries: Array<[boolean, QdShellNavigationConfig]> = [
      [true, { i18n: 'i18n.navigation.preziusInfo', icon: 'circleInfo', handler: this.serviceUrlHandler('preziusRegisterServiceBaseUrl') }],
      [
        hasRole('marklicence-application') || hasRole('agreement-application') || hasRole('application'),
        {
          i18n: 'i18n.navigation.application',
          icon: 'licenseDraft',
          handler: () => {
            this.router.navigate(['/']);
          },
          isCurrent: true,
        },
      ],
      [isEMK && hasRole('bpmatching'), { i18n: 'i18n.navigation.matchmaking', icon: 'circleArrow', handler: this.serviceUrlHandler('preziusMatchmakingServiceBaseUrl') }],
      [(isGP || isEMK) && hasRole('billing'), { i18n: 'i18n.navigation.invoices', icon: 'fileText', handler: this.serviceUrlHandler('preziusBillingServiceBaseUrl') }],
      [isEMK && hasRole('reporting'), { i18n: 'i18n.navigation.reporting', icon: 'analytics', handler: this.serviceUrlHandler('preziusReportingServiceBaseUrl') }],
      [(isGP || isEMK) && hasRole('order'), { i18n: 'i18n.navigation.orders', icon: 'cube', handler: this.serviceUrlHandler('preziusOrderServiceBaseUrl') }],
      [isEMK && hasRole('analysis'), { i18n: 'i18n.navigation.protocols', icon: 'task', handler: this.serviceUrlHandler('preziusAnalysisServiceBaseUrl') }],
      [hasRole('auditcase'), { i18n: 'i18n.navigation.audit', icon: 'eye', handler: this.serviceUrlHandler('preziusAuditServiceBaseUrl') }],
    ];

    return entries.filter(([visible]) => visible).map(([, item]) => item);
  }

  private serviceUrlHandler(urlKey: keyof GetServiceUrls200Response): () => void {
    return (): void => {
      this.serviceUrlsService.getServiceUrls().subscribe((urls) => {
        this.externalNavigator(urls[urlKey]!);
      });
    };
  }
}
