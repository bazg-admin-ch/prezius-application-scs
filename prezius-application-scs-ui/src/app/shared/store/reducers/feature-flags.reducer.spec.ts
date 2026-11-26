import { featureFlagsReceived } from '../actions/feature-flag.action';
import { featureFlagsReducer, initialFeatureFlagsState } from './feature-flags.reducer';
import { FeatureFlags } from '../../model/feature-flags.model';

describe('FeatureFlag Reducer Test', (): void => {
  it('should set the initial state of the feature flags', () => {
    const action = {} as any;
    const state = featureFlagsReducer(initialFeatureFlagsState, action);

    expect(state).toBe(initialFeatureFlagsState);
  });

  it('should update the state of the feature flags', () => {
    const action = featureFlagsReceived({
      featureFlags: {
        PREZIUS_TEST_FEATURE_FLAG: true,
      } as FeatureFlags,
    });
    const state = featureFlagsReducer(initialFeatureFlagsState, action);
    expect(state).toStrictEqual({
      PREZIUS_TEST_FEATURE_FLAG: true,
    });
  });
});
