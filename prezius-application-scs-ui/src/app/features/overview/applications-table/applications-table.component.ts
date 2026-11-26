import { Component, computed, inject, input, Signal } from '@angular/core';
import {
  QD_TABLE_DATA_RESOLVER_TOKEN,
  QdChipState,
  QdFilterConfigData,
  QdSectionConfig,
  QdSectionModule,
  QdTableConfig,
  QdTableDataResolver,
  QdTableModule,
  QdTableResolvedData,
} from '@quadrel-enterprise-ui/framework';
import { TranslateModule } from '@ngx-translate/core';
import { ApplicationStatus, ApplicationType, BusinessPartnerDto, RegistrationDetailType } from '../../../modules/openapi';
import { Router } from '@angular/router';
import { AppPaths } from '../../../app-routing-paths';
import { ApplicationsTableColumnDefinition } from '../applications-overview';
import { Observable } from 'rxjs';

export interface ApplicationsTableConfig {
  tableUid: string;
  isEmployee: boolean;
  businessPartners: BusinessPartnerDto[];
  presetStatusFilter?: ApplicationStatus[];
  tableDataResolver: QdTableDataResolver<ApplicationsTableColumnDefinition>;
}

@Component({
  selector: 'app-applications-table',
  templateUrl: './applications-table.component.html',
  standalone: true,
  imports: [TranslateModule, QdSectionModule, QdTableModule],
  providers: [
    {
      provide: QD_TABLE_DATA_RESOLVER_TOKEN,
      useExisting: ApplicationsTableComponent,
    },
  ],
})
export class ApplicationsTableComponent implements QdTableDataResolver<ApplicationsTableColumnDefinition> {
  private readonly router = inject(Router);

  config = input.required<ApplicationsTableConfig>();

  resolve(params: any): Observable<QdTableResolvedData<ApplicationsTableColumnDefinition>> {
    return this.config().tableDataResolver.resolve(params);
  }

  protected sectionConfig: QdSectionConfig = {
    title: {
      i18n: 'i18n.overview.subtitle',
    },
  };

  protected tableFiltersConfig: Signal<QdFilterConfigData> = computed((): QdFilterConfigData => {
    const cfg = this.config();
    const statusItems = cfg.presetStatusFilter
      ? cfg.presetStatusFilter.map((status: ApplicationStatus) => ({
          item: status,
          i18n: `i18n.applications.status.${status}`,
        }))
      : Object.values(ApplicationStatus).map((status: ApplicationStatus) => ({
          item: status,
          i18n: `i18n.applications.status.${status}`,
        }));

    const filterConfig: QdFilterConfigData = {
      uid: cfg.tableUid,
      connectWithRouter: true,
      categories: [
        {
          category: 'registrationDetailType',
          i18n: 'i18n.applications.filters.type',
          type: 'singleSelect',
          items: Object.values(RegistrationDetailType).map((type: RegistrationDetailType) => ({
            item: type,
            i18n: `i18n.applications.registrationDetailType.${type}`,
          })),
        },
        {
          category: 'applicationType',
          i18n: 'i18n.applications.filters.applicationType',
          type: 'singleSelect',
          items: Object.values(ApplicationType).map((type: ApplicationType) => ({
            item: type,
            i18n: `i18n.applications.applicationType.${type}`,
          })),
        },
        ...(cfg.isEmployee
          ? [
              {
                category: 'businessPartnerId',
                i18n: 'i18n.applications.filters.businessPartnerId',
                type: 'singleSelect',
                filter: true,
                items: cfg.businessPartners.map((businessPartner: BusinessPartnerDto) => ({
                  item: businessPartner.id,
                  i18n: businessPartner.name,
                })),
              },
            ]
          : ([] as any)),
        {
          category: 'createdAt',
          i18n: 'i18n.applications.filters.createdAt',
          type: 'dateRange',
          items: [],
        },
        {
          category: 'businessId',
          i18n: 'i18n.applications.filters.businessId',
          type: 'freeText',
          items: [],
        },
        {
          category: 'status',
          i18n: 'i18n.applications.filters.status',
          type: 'singleSelect',
          items: statusItems,
        },
      ],
    };

    // Add default filter values if preset status filter is provided
    if (cfg.presetStatusFilter && (filterConfig as any).defaultValues === undefined) {
      (filterConfig as any).defaultValues = {
        status: cfg.presetStatusFilter,
      };
    }

    return filterConfig;
  });

  protected tableConfig: Signal<QdTableConfig<ApplicationsTableColumnDefinition>> = computed((): QdTableConfig<ApplicationsTableColumnDefinition> => {
    const cfg = this.config();
    return {
      uid: cfg.tableUid,
      columns: [
        {
          column: 'applicationType',
          type: 'text',
          options: {
            isTranslated: true,
          },
        },
        {
          column: 'registrationDetailType',
          type: 'text',
          options: {
            isTranslated: true,
          },
        },
        ...(cfg.isEmployee
          ? [
              {
                column: 'businessPartnerName',
                type: 'text',
              },
            ]
          : ([] as any)),
        {
          column: 'createdAt',
          type: 'date',
          options: {
            format: 'short',
            hasTime: false,
          },
        },
        {
          column: 'businessId',
          type: 'text',
          options: {},
        },
        {
          column: 'status',
          type: 'chip',
          options: {
            isTranslated: true,
            i18nPrefix: 'i18n.applications.status',
            state: {
              DRAFT: 'warning',
              SUBMITTED: 'info',
              CUSTOMER_REVIEW_REQUESTED: 'warning',
              AWAITING_CUSTOMER_ACTION: 'warning',
              AWAITING_PAYMENT: 'warning',
              READY_FOR_APPROVAL: 'info',
              FINAL_REWORK_REQUESTED: 'warning',
              APPROVED: 'positive',
              CANCELLED: 'critical',
            } as {
              [key in ApplicationStatus]: QdChipState;
            },
          },
        },
      ],
      pagination: {
        pageSizeDefault: 10,
        hasFirstLastPageNavigation: true,
        pageSizes: [5, 10, 20, 50],
        connectWithRouter: true,
      },
      i18ns: 'i18n.applications',
      whichColumnFillsWidth: 'harmonized',
      primaryAction: {
        handler: (data) => this.navigateToApplication(data.rowData.id as string),
      },
    };
  });

  navigateToApplication(id: string) {
    this.router.navigate([AppPaths.ApplicationDetail.replace(':applicationId', id)]);
  }
}
