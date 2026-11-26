import { createSelector, DefaultProjectorFn, MemoizedSelector } from '@ngrx/store';
import { AppState } from '../reducers/app.reducer';
import { FeatureFlags } from '../../model/feature-flags.model';

export const featureFlags = (state: AppState) => state.featureFlags;

export const featureFlagsSelector: MemoizedSelector<AppState, FeatureFlags, DefaultProjectorFn<FeatureFlags>> = createSelector(
  featureFlags,
  (featureFlags: FeatureFlags) => featureFlags,
);

export const FF_TEST = createSelector(featureFlags, (featureFlagsState: FeatureFlags) => featureFlagsState.PREZIUS_TEST_FEATURE_FLAG);

export const FF_DFEA_4162_INBOX_AND_PRESET_FILTER = createSelector(featureFlags, (featureFlagsState: FeatureFlags) => featureFlagsState.DFEA_4162_INBOX_AND_PRESET_FILTER);

export const FF_PREZIUS_3_0 = createSelector(featureFlags, (featureFlagsState: FeatureFlags) => featureFlagsState.PREZIUS_3_0);
