import { inject, NgModule } from '@angular/core';
import { ActivatedRouteSnapshot, CanActivateFn, RedirectCommand, Router, RouterModule, RouterStateSnapshot, Routes } from '@angular/router';
import { ForbiddenPage } from './features/forbidden-page/forbidden-page';
import { Layout } from './features/layout/layout';
import { ApplicationsOverview } from './features/overview/applications-overview';
import { AuthorizationService } from './shared/services/authorization.service';
import { QdAuthorizationGuard } from '@quadrel-enterprise-ui/auth';
import { map } from 'rxjs/operators';
import { ApplicationDetailComponent } from './features/application/application-detail.component';
import { AppPaths } from './app-routing-paths';
import { CreateApplicationComponent } from './features/create-application/create-application.component';
import { qdBackToOverview } from '@quadrel-enterprise-ui/framework';

const canActivateApp: CanActivateFn = (route: ActivatedRouteSnapshot, state: RouterStateSnapshot) => {
  const router = inject(Router);
  return inject(AuthorizationService)
    .isAuthorized()
    .pipe(
      map((authorized: boolean) => {
        if (authorized) {
          return true;
        }
        const forbiddenPath = router.parseUrl('/Forbidden');
        return new RedirectCommand(forbiddenPath);
      }),
    );
};

const routes: Routes = [
  {
    path: AppPaths.Forbidden,
    component: ForbiddenPage,
  },
  {
    path: '',
    pathMatch: 'full',
    redirectTo: AppPaths.Overview,
  },
  {
    path: '',
    component: Layout,
    canActivate: [canActivateApp, QdAuthorizationGuard],
    data: {
      useAutoLogin: true,
    },
    children: [
      {
        path: AppPaths.Overview,
        component: ApplicationsOverview,
        data: {
          isHome: true,
        },
      },
      {
        path: AppPaths.ApplicationDetail,
        component: ApplicationDetailComponent,
        data: {
          isHome: false,
          previousHref: qdBackToOverview(`/${AppPaths.Overview}`),
        },
      },
      {
        path: AppPaths.CreateApplication,
        component: CreateApplicationComponent,
        data: {
          isHome: false,
        },
      },
    ],
  },
  {
    path: '**',
    redirectTo: AppPaths.Overview,
  },
];

@NgModule({
  imports: [RouterModule.forRoot(routes)],
  exports: [RouterModule],
})
export class AppRoutingModule {}
