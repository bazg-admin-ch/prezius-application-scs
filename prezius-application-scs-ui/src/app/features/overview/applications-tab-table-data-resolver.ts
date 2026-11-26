import { map, Observable } from 'rxjs';
import { QdTableDataResolver, QdTableResolvedData, QdTableDataRow, QdFilterPostBodyData, QdTableStateSort } from '@quadrel-enterprise-ui/framework';
import { ApplicationsTableColumnDefinition } from './applications-overview';
import { ApplicationListItemDto, GetApplicationsPageResponseDto } from '../../modules/openapi';

export interface ApplicationsTabStoreInterface {
  searchApplications: (params: { filter: QdFilterPostBodyData; page: number; size: number; sort: QdTableStateSort<any>[] }) => Observable<GetApplicationsPageResponseDto>;
}

export class ApplicationsTabTableDataResolver implements QdTableDataResolver<ApplicationsTableColumnDefinition> {
  constructor(private tabStore: ApplicationsTabStoreInterface) {}

  resolve({ filter, page, size, sort }: { filter: any; page: number; size: number; sort: any }): Observable<QdTableResolvedData<ApplicationsTableColumnDefinition>> {
    if (!size) {
      return new Observable((observer) => {
        observer.next({
          data: [],
          page: 0,
          size: 0,
          totalElements: 0,
        });
        observer.complete();
      });
    }

    return this.tabStore.searchApplications({ filter, page, size, sort }).pipe(
      map((responseDto: GetApplicationsPageResponseDto) => {
        return {
          data: this.mapResponseDtoListToTableData(responseDto.content!),
          page: responseDto.pageNumber,
          size: responseDto.pageSize,
          totalElements: responseDto.totalElements,
        };
      }),
    );
  }

  private mapResponseDtoListToTableData(responseDtoList: Array<ApplicationListItemDto>): QdTableDataRow<ApplicationsTableColumnDefinition>[] {
    return responseDtoList.map((item) => this.mapSingleItemToRow(item));
  }

  private mapSingleItemToRow(responseItem: ApplicationListItemDto): QdTableDataRow<ApplicationsTableColumnDefinition> {
    return {
      id: responseItem.id,
      applicationType: responseItem.applicationType,
      registrationDetailType: responseItem.registrationDetailType,
      businessPartnerId: responseItem.businessPartnerId,
      businessPartnerName: responseItem.businessPartnerName,
      createdAt: responseItem.submittedAt,
      businessId: responseItem.businessId,
      status: responseItem.status,
    };
  }
}
