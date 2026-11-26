import { patchState, signalStore, withMethods, withState } from '@ngrx/signals';
import { inject } from '@angular/core';
import { Observable } from 'rxjs';
import { map } from 'rxjs/operators';
import { tapResponse } from '@ngrx/operators';
import { ApplicationStatus, GetApplicationsPageResponseDto, SearchApplicationsService } from '../../modules/openapi';
import { QdFilterPostBodyData, QdTableStateSort, qdSortParameterize } from '@quadrel-enterprise-ui/framework';

interface ApplicationsTabState {
  totalElements: number;
}

const initialState: ApplicationsTabState = {
  totalElements: 0,
};

interface FilterCategory {
  category: string;
  items?: string[];
}

function mergeSupportedStatuses(filter: QdFilterPostBodyData, supportedStatuses?: ApplicationStatus[]): QdFilterPostBodyData {
  if (!supportedStatuses || supportedStatuses.length === 0) {
    return filter;
  }
  const filterWithCategories = filter as { categories?: FilterCategory[] };
  const categories = filterWithCategories.categories ? [...filterWithCategories.categories] : [];
  const statusCategoryIndex = categories.findIndex((c) => c.category === 'status');

  if (statusCategoryIndex > -1) {
    return filter;
  }

  categories.push({ category: 'status', items: supportedStatuses });
  return { ...filter, categories } as QdFilterPostBodyData;
}

export function createApplicationsTabStore(supportedStatuses?: ApplicationStatus[]) {
  return signalStore(
    withState(initialState),
    withMethods((store) => {
      const searchApplicationsService = inject(SearchApplicationsService);

      const searchApplications = (params: {
        filter: QdFilterPostBodyData;
        page: number;
        size: number;
        sort: QdTableStateSort<any>[];
      }): Observable<GetApplicationsPageResponseDto> => {
        const mergedFilter = mergeSupportedStatuses(params.filter, supportedStatuses);
        const sortParam = qdSortParameterize(params.sort).toQueryString();

        return searchApplicationsService.searchApplications(JSON.stringify(mergedFilter), sortParam, params.page, params.size).pipe(
          tapResponse({
            next: (res: GetApplicationsPageResponseDto) => {
              patchState(store, { totalElements: res.totalElements ?? 0 });
            },
            error: (err) => {
              patchState(store, { totalElements: 0 });
              console.error(err);
            },
          }),
          map((res) => res),
        );
      };

      return { searchApplications };
    }),
  );
}
