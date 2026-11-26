import { inject, Injectable } from '@angular/core';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { catchError, map, switchMap } from 'rxjs/operators';
import { of } from 'rxjs';
import { featureFlagsReceived, loadFeatureFlags, loadFeatureFlagsFailed } from '../actions/feature-flag.action';
import { FeatureFlags } from '../../model/feature-flags.model';
import { FeatureFlagService } from '../../services/feature-flag.service';

@Injectable()
export class FeatureFlagEffect {
  private readonly actions$ = inject(Actions);
  private readonly featureFlagService = inject(FeatureFlagService);

  loadFeatureFlags$ = createEffect(() =>
    this.actions$.pipe(
      ofType(loadFeatureFlags),
      switchMap(() => {
        return this.featureFlagService.loadFeatureFlags().pipe(
          map((featureFlags: FeatureFlags) => featureFlagsReceived({ featureFlags })),
          catchError((error) => {
            console.error('Could not fetch featureFlags', error);
            return of(loadFeatureFlagsFailed({ error }));
          }),
        );
      }),
    ),
  );
}
