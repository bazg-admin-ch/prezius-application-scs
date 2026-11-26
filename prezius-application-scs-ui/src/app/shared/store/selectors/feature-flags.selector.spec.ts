import { FeatureFlags } from '../../model/feature-flags.model';
import { featureFlagsSelector } from './feature-flags.selector';

describe('Feature flag selector', () => {
  it('should select the feature flags', () => {
    const mockState: FeatureFlags = {
      PREZIUS_TEST_FEATURE_FLAG: true,
    } as FeatureFlags;

    expect(featureFlagsSelector.projector(mockState)).toStrictEqual({ PREZIUS_TEST_FEATURE_FLAG: true });
  });
});
