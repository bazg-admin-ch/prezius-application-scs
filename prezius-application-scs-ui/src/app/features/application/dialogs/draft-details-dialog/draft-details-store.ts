import { inject } from '@angular/core';
import { patchState, signalStore, withMethods, withState } from '@ngrx/signals';
import { rxMethod } from '@ngrx/signals/rxjs-interop';
import { pipe, tap } from 'rxjs';
import { switchMap } from 'rxjs/operators';
import { tapResponse } from '@ngrx/operators';
import {
  AvailableMarkImageSourceRegistrationsService,
  GetAvailableMarkImageSourceRegistrations200ResponseRegistrationsInner,
  RegistrationDetailType,
  UpdateApplicationDraftDetailsRequest,
  UpdateApplicationService,
} from '../../../../modules/openapi';
import { DetailStore } from '../../detail-store';

export enum LoadingStatus {
  INITIAL = 'INITIAL',
  LOADING = 'LOADING',
  SUCCESS = 'SUCCESS',
  ERROR = 'ERROR',
}

interface DraftDetailsState {
  updateDraftDetailsStatus: 'idle' | 'loading' | 'success' | 'error';
  availableRegistrations: GetAvailableMarkImageSourceRegistrations200ResponseRegistrationsInner[];
  loadingStatus: LoadingStatus;
}

const initialState: DraftDetailsState = {
  updateDraftDetailsStatus: 'idle',
  availableRegistrations: [],
  loadingStatus: LoadingStatus.INITIAL,
};

export const DraftDetailsStore = signalStore(
  withState(initialState),
  withMethods((store) => {
    const updateApplicationService: UpdateApplicationService = inject(UpdateApplicationService);
    const availableMarkImageSourceRegistrationsService = inject(AvailableMarkImageSourceRegistrationsService);
    const detailStore = inject(DetailStore);

    const resetUpdateDraftDetailsStatus = () => patchState(store, { updateDraftDetailsStatus: 'idle' });

    const setReady = () => patchState(store, { loadingStatus: LoadingStatus.SUCCESS });

    const loadAvailableRegistrations = rxMethod<RegistrationDetailType>(
      pipe(
        tap(() => patchState(store, { loadingStatus: LoadingStatus.LOADING })),
        switchMap((registrationDetailType) =>
          availableMarkImageSourceRegistrationsService.getAvailableMarkImageSourceRegistrations(registrationDetailType).pipe(
            tapResponse({
              next: (response) => {
                patchState(store, {
                  availableRegistrations: response.registrations || [],
                  loadingStatus: LoadingStatus.SUCCESS,
                });
              },
              error: (err) => {
                console.error(err);
                patchState(store, {
                  availableRegistrations: [],
                  loadingStatus: LoadingStatus.ERROR,
                });
              },
            }),
          ),
        ),
      ),
    );

    const updateDraftDetails = rxMethod<UpdateApplicationDraftDetailsRequest>(
      pipe(
        switchMap((request: UpdateApplicationDraftDetailsRequest) => {
          patchState(store, { updateDraftDetailsStatus: 'loading' });
          return updateApplicationService.updateApplicationDraftDetails(detailStore.applicationId(), request).pipe(
            tapResponse({
              next: () => {
                detailStore.loadApplicationDetails();
                patchState(store, { updateDraftDetailsStatus: 'success' });
              },
              error: (err) => {
                console.error(err);
                patchState(store, { updateDraftDetailsStatus: 'error' });
              },
            }),
          );
        }),
      ),
    );

    return { updateDraftDetails, resetUpdateDraftDetailsStatus, loadAvailableRegistrations, setReady };
  }),
);
