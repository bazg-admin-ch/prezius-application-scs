import { inject } from '@angular/core';
import { patchState, signalStore, withMethods, withState } from '@ngrx/signals';
import { rxMethod } from '@ngrx/signals/rxjs-interop';
import { tapResponse } from '@ngrx/operators';
import { pipe, tap } from 'rxjs';
import { switchMap } from 'rxjs/operators';
import {
  AvailableMarkImageSourceRegistrationsService,
  GetAvailableMarkImageSourceRegistrations200ResponseRegistrationsInner,
  RegistrationDetailType,
} from '../../../modules/openapi';

export enum LoadingStatus {
  INITIAL = 'INITIAL',
  LOADING = 'LOADING',
  SUCCESS = 'SUCCESS',
  ERROR = 'ERROR',
}

interface ApplicationStartFormDialogState {
  availableRegistrations: GetAvailableMarkImageSourceRegistrations200ResponseRegistrationsInner[];
  status: LoadingStatus;
  showMarkImageSourceSection: boolean;
}

const initialState: ApplicationStartFormDialogState = {
  availableRegistrations: [],
  status: LoadingStatus.INITIAL,
  showMarkImageSourceSection: false,
};

export const ApplicationStartFormDialogStore = signalStore(
  withState(initialState),
  withMethods((store) => {
    const availableMarkImageSourceRegistrationsService = inject(AvailableMarkImageSourceRegistrationsService);

    const loadAvailableRegistrations = rxMethod<RegistrationDetailType>(
      pipe(
        tap(() => patchState(store, { status: LoadingStatus.LOADING })),
        switchMap((registrationDetailType) =>
          availableMarkImageSourceRegistrationsService.getAvailableMarkImageSourceRegistrations(registrationDetailType).pipe(
            tapResponse({
              next: (response) => {
                const registrations = response.registrations || [];
                patchState(store, {
                  availableRegistrations: registrations,
                  showMarkImageSourceSection: registrations.length > 0,
                  status: LoadingStatus.SUCCESS,
                });
              },
              error: (err) => {
                console.error('Failed to load available registrations', err);
                patchState(store, {
                  availableRegistrations: [],
                  showMarkImageSourceSection: false,
                  status: LoadingStatus.ERROR,
                });
              },
            }),
          ),
        ),
      ),
    );

    const setReady = () => {
      patchState(store, { status: LoadingStatus.SUCCESS, showMarkImageSourceSection: false });
    };

    return { loadAvailableRegistrations, setReady };
  }),
);
