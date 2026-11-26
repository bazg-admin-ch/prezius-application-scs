import { inject, Injectable, Injector } from '@angular/core';
import { QdPageObjectResolver } from '@quadrel-enterprise-ui/framework';
import { ApplicationDetailsDto } from '../../../modules/openapi';
import { ActivatedRoute } from '@angular/router';
import { filter, map, Observable } from 'rxjs';
import { DetailStore } from '../detail-store';
import { toObservable } from '@angular/core/rxjs-interop';
import { formatDate } from '@angular/common';

@Injectable()
export class ApplicationDetailsResolver implements QdPageObjectResolver<ApplicationDetailsDto> {
  private readonly activeRoute: ActivatedRoute = inject(ActivatedRoute);
  private readonly detailStore = inject(DetailStore);
  private readonly injector: Injector = inject(Injector);

  resolve(): Observable<ApplicationDetailsDto> {
    const applicationId: string = this.activeRoute.snapshot.paramMap.get('applicationId') ?? '';
    this.detailStore.updateApplicationId(applicationId);
    this.detailStore.loadApplicationDetails();
    this.detailStore.loadApplicationProgress();
    this.detailStore.loadApplicationActions();
    this.detailStore.loadServiceEndpoints();
    return toObservable(this.detailStore.applicationDetails, { injector: this.injector }).pipe(
      filter(() => this.detailStore.loadedApplicationDetails()),
      map((details: ApplicationDetailsDto) => ({
        ...details,
        submittedAt: details.submittedAt ? formatDate(details.submittedAt, 'dd.MM.yyyy', 'en') : '-',
      })),
    );
  }
}
