import { inject, Injectable } from '@angular/core';
import { QdApplicationRoleFilter, QdAuthorizationService, QdRoleFilter } from '@quadrel-enterprise-ui/auth';
import { combineLatestWith, Observable, zipWith } from 'rxjs';
import { authConfig } from '../../../environments/environment';
import { map } from 'rxjs/operators';

@Injectable({
  providedIn: 'root',
})
export class AuthorizationService {
  private readonly qdAuthorizationService = inject(QdAuthorizationService);

  isAuthorized(): Observable<boolean> {
    return this.getAuthorizedBusinessPartnerId().pipe(
      zipWith(this.isAuthorizedAsEmployee()),
      map(([authorizedBpId, authorizedAsEmployee]) => {
        return authorizedAsEmployee || !!authorizedBpId;
      }),
    );
  }

  getAuthorizedBusinessPartnerId(): Observable<string | null> {
    return this.qdAuthorizationService
      .getPartnersMatchingRole({
        system: authConfig.systemName,
        resource: 'application',
        operation: 'read',
      } as QdRoleFilter)
      .pipe(map((matchingBps) => (matchingBps.length == 1 ? matchingBps[0] : null)));
  }

  isAuthorizedAsEmployee(): Observable<boolean> {
    const aggrementApplicationFilter = QdApplicationRoleFilter.hasRoleForAllPartners({
      system: authConfig.systemName,
      resource: 'agreement-application',
      operation: 'read',
    });
    const markLicenceApplicationFilter = QdApplicationRoleFilter.hasRoleForAllPartners({
      system: authConfig.systemName,
      resource: 'marklicence-application',
      operation: 'read',
    });
    return this.qdAuthorizationService.hasRoleForAllPartners(aggrementApplicationFilter).pipe(
      combineLatestWith(this.qdAuthorizationService.hasRoleForAllPartners(markLicenceApplicationFilter)),
      map(([agreementRolePresent, markLicenceRolePresent]) => agreementRolePresent || markLicenceRolePresent),
    );
  }
}
