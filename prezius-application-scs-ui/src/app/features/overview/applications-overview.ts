import { Component, computed, inject, Injector, runInInjectionContext, Signal } from '@angular/core';
import { toObservable } from '@angular/core/rxjs-interop';
import {
  QdDialogConfig,
  QdDialogService,
  QdDialogSize,
  QdPageConfig,
  QdPageModule,
  QdPageTabComponent,
  QdPageTabConfig,
  QdPageTabsComponent,
  QdPageTabsConfig,
  QdSectionModule,
  QdTableModule,
} from '@quadrel-enterprise-ui/framework';
import { TranslateModule } from '@ngx-translate/core';
import { ApplicationStartDialogComponent } from './application-start-dialog/application-start-dialog.component';
import { AuthorizationService } from '../../shared/services/authorization.service';
import { ApplicationStatus } from '../../modules/openapi';
import { OverviewStore } from './overview-store';
import { Store } from '@ngrx/store';
import { FF_DFEA_4162_INBOX_AND_PRESET_FILTER } from '../../shared/store/selectors/feature-flags.selector';
import { Observable, map } from 'rxjs';
import { AsyncPipe } from '@angular/common';
import { ApplicationsTableComponent, ApplicationsTableConfig } from './applications-table/applications-table.component';
import { createApplicationsTabStore } from './applications-tab-store';
import { ApplicationsTabTableDataResolver } from './applications-tab-table-data-resolver';

export type ApplicationsTableColumnDefinition =
  'id' | 'applicationType' | 'registrationDetailType' | 'businessPartnerId' | 'businessPartnerName' | 'createdAt' | 'businessId' | 'status';

@Component({
  selector: 'app-applications-overview',
  templateUrl: './applications-overview.html',
  providers: [QdDialogService, AuthorizationService],
  standalone: true,
  imports: [TranslateModule, QdSectionModule, QdTableModule, QdPageModule, AsyncPipe, ApplicationsTableComponent, QdPageTabsComponent, QdPageTabComponent],
})
export class ApplicationsOverview {
  protected readonly overviewStore = inject(OverviewStore);
  private readonly dialogService = inject(QdDialogService);
  private readonly store = inject(Store);
  private readonly injector = inject(Injector);

  // Feature flag
  protected FF_DFEA_4162_INBOX_AND_PRESET_FILTER$: Observable<boolean> = this.store.select(FF_DFEA_4162_INBOX_AND_PRESET_FILTER);

  // Tab stores for counting - created lazily via getters
  private _inboxTabStore?: InstanceType<ReturnType<typeof createApplicationsTabStore>>;
  protected get inboxTabStore() {
    if (!this._inboxTabStore) {
      this._inboxTabStore = runInInjectionContext(this.injector, () => {
        const Store = createApplicationsTabStore([ApplicationStatus.Submitted, ApplicationStatus.ReadyForApproval]);
        return new Store();
      });
    }
    return this._inboxTabStore!;
  }

  private _atBusinessPartnerTabStore?: InstanceType<ReturnType<typeof createApplicationsTabStore>>;
  protected get atBusinessPartnerTabStore() {
    if (!this._atBusinessPartnerTabStore) {
      this._atBusinessPartnerTabStore = runInInjectionContext(this.injector, () => {
        const Store = createApplicationsTabStore([
          ApplicationStatus.CustomerReviewRequested,
          ApplicationStatus.AwaitingCustomerAction,
          ApplicationStatus.FinalReworkRequested,
          ApplicationStatus.AwaitingPayment,
        ]);
        return new Store();
      });
    }
    return this._atBusinessPartnerTabStore!;
  }

  private _allApplicationsTabStore?: InstanceType<ReturnType<typeof createApplicationsTabStore>>;
  protected get allApplicationsTabStore() {
    if (!this._allApplicationsTabStore) {
      this._allApplicationsTabStore = runInInjectionContext(this.injector, () => {
        const Store = createApplicationsTabStore();
        return new Store();
      });
    }
    return this._allApplicationsTabStore!;
  }

  // Create resolvers for each tab
  protected readonly inboxTabResolver = new ApplicationsTabTableDataResolver(this.inboxTabStore);
  protected readonly atBusinessPartnerTabResolver = new ApplicationsTabTableDataResolver(this.atBusinessPartnerTabStore);
  protected readonly allApplicationsTabResolver = new ApplicationsTabTableDataResolver(this.allApplicationsTabStore);

  // Tab configurations
  protected pageTabsConfig: QdPageTabsConfig = {
    connectWithRouter: true,
  };

  protected inboxTabConfig: QdPageTabConfig = {
    name: 'inbox',
    label: {
      i18n: 'i18n.overview.tabs.inbox.title',
    },
    counters: toObservable(this.inboxTabStore.totalElements, { injector: this.injector }).pipe(map((count) => ({ positive: count }))),
  };

  protected atBusinessPartnerTabConfig: QdPageTabConfig = {
    name: 'at-business-partner',
    label: {
      i18n: 'i18n.overview.tabs.atBusinessPartner.title',
    },
  };

  protected allApplicationsTabConfig: QdPageTabConfig = {
    name: 'all-applications',
    label: {
      i18n: 'i18n.overview.tabs.allApplications.title',
    },
  };

  // Table configurations for each tab
  protected inboxTableConfig: Signal<ApplicationsTableConfig> = computed((): ApplicationsTableConfig => ({
    tableUid: 'inbox',
    isEmployee: this.overviewStore.isEmployee(),
    businessPartners: this.overviewStore.businessPartners(),
    presetStatusFilter: [ApplicationStatus.Submitted, ApplicationStatus.ReadyForApproval],
    tableDataResolver: this.inboxTabResolver,
  }));

  protected atBusinessPartnerTableConfig: Signal<ApplicationsTableConfig> = computed((): ApplicationsTableConfig => ({
    tableUid: 'at-business-partner',
    isEmployee: this.overviewStore.isEmployee(),
    businessPartners: this.overviewStore.businessPartners(),
    presetStatusFilter: [
      ApplicationStatus.CustomerReviewRequested,
      ApplicationStatus.AwaitingCustomerAction,
      ApplicationStatus.FinalReworkRequested,
      ApplicationStatus.AwaitingPayment,
    ],
    tableDataResolver: this.atBusinessPartnerTabResolver,
  }));

  protected allApplicationsTableConfig: Signal<ApplicationsTableConfig> = computed((): ApplicationsTableConfig => ({
    tableUid: 'all-applications',
    isEmployee: this.overviewStore.isEmployee(),
    businessPartners: this.overviewStore.businessPartners(),
    tableDataResolver: this.allApplicationsTabResolver,
  }));

  protected pageConfig: Signal<QdPageConfig> = computed((): QdPageConfig => ({
    title: {
      i18n: 'i18n.overview.title',
    },
    pageType: 'overview',
    pageTypeConfig: {
      customActions: [
        {
          label: {
            i18n: 'i18n.overview.create.button',
          },
          handler: () => this.openApplicationCreationDialog(),
          isDisabled: this.overviewStore.isEmployee(),
        },
      ],
    },
  }));

  openApplicationCreationDialog(): void {
    const dialogConfig: QdDialogConfig = {
      title: {
        i18n: 'i18n.startoptions.dialog.title',
      },
      dialogSize: QdDialogSize.FullWidth,
      hideCloseHeaderButton: false,
    };

    this.dialogService.open(ApplicationStartDialogComponent, dialogConfig);
  }
}
