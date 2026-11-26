import {
  ApplicationStartOptionDto,
  ApplicationStartOptionsResponseDto,
  ApplicationStartOptionsService,
  BusinessPartnerDto,
  CreateApplicationRequestDto,
  CreateApplicationService,
  GetBusinessPartnersService,
  UiApiApplicationsPost201Response,
} from '../../modules/openapi';
import { patchState, signalStore, withComputed, withHooks, withMethods, withState } from '@ngrx/signals';
import { pipe, tap } from 'rxjs';
import { rxMethod } from '@ngrx/signals/rxjs-interop';
import { switchMap } from 'rxjs/operators';
import { tapResponse } from '@ngrx/operators';
import { computed, inject } from '@angular/core';
import { Router } from '@angular/router';
import { QdDialogService } from '@quadrel-enterprise-ui/framework';
import { AuthorizationService } from '../../shared/services/authorization.service';

interface OverviewState {
  startOptions: ApplicationStartOptionsResponseDto;
  createdApplication: UiApiApplicationsPost201Response;
  businessPartners: BusinessPartnerDto[];
  isEmployee: boolean;
  loading: boolean;
}

const initialState: OverviewState = {
  startOptions: {} as ApplicationStartOptionsResponseDto,
  createdApplication: {} as UiApiApplicationsPost201Response,
  businessPartners: [] as BusinessPartnerDto[],
  isEmployee: false,
  loading: false,
};

export const OverviewStore = signalStore(
  { providedIn: 'root', protectedState: false },
  withState(initialState),
  withMethods((store) => {
    const getApplicationStartOptions = inject(ApplicationStartOptionsService);
    const getBusinessPartners = inject(GetBusinessPartnersService);
    const authorizationService = inject(AuthorizationService);
    const dialogService = inject(QdDialogService);
    const createApplicationService = inject(CreateApplicationService);
    const router = inject(Router);

    const loadAll = rxMethod<void>(
      pipe(
        tap(() => patchState(store, { loading: true })),
        switchMap(() =>
          authorizationService.isAuthorizedAsEmployee().pipe(
            tapResponse({
              next: (res) => {
                patchState(store, { isEmployee: res });
              },
              error: (err) => {
                patchState(store, { isEmployee: false, businessPartners: initialState.businessPartners });
                console.error(err);
              },
            }),
          ),
        ),
        switchMap((isAuthorizedAsEmployee) => {
          if (isAuthorizedAsEmployee) {
            return getBusinessPartners.getAllBusinessPartners().pipe(
              tapResponse({
                next: (res) => {
                  patchState(store, { businessPartners: res, loading: false });
                },
                error: (err) => {
                  patchState(store, { businessPartners: initialState.businessPartners, loading: false });
                  console.error(err);
                },
              }),
            );
          } else {
            return getApplicationStartOptions.uiApiApplicationStartOptionsGet().pipe(
              tapResponse({
                next: (res) => {
                  patchState(store, { startOptions: res, loading: false });
                },
                error: (err) => {
                  patchState(store, { loading: false });
                  console.error(err);
                },
              }),
            );
          }
        }),
      ),
    );
    const createApplication = rxMethod<CreateApplicationRequestDto>(
      pipe(
        tap(() => patchState(store, { loading: true })),
        switchMap((request) =>
          createApplicationService.uiApiApplicationsPost(request).pipe(
            tapResponse({
              next: (response) => {
                patchState(store, { createdApplication: response, loading: false });
                dialogService.closeAll();
                router.navigate([`views/application/${response.id}`]);
              },
              error: (err) => {
                patchState(store, { loading: false });
                console.error(err);
              },
            }),
          ),
        ),
      ),
    );
    return { loadAll, createApplication };
  }),
  withComputed((store) => ({
    getContentData: computed(() => groupDataByRegistrationType(store.startOptions().startOptions)),
  })),
  withHooks((store) => ({
    onInit() {
      store.loadAll();
    },
  })),
);

const groupDataByRegistrationType = (data: ApplicationStartOptionDto[]) => {
  if (!data) {
    return;
  }

  return data.reduce((type: any, item: any) => {
    const key = item.registrationType;
    if (!type[key]) {
      type[key] = [];
    }

    if (!type['OTHERS']) {
      type['OTHERS'] = [];
    }

    if (item.startOption === ApplicationStartOptionDto.StartOptionEnum.CollectiveResponsibilityMark) {
      type['OTHERS'].push(item);
      return type;
    }

    type[key].push(item);
    return type;
  }, {});
};
