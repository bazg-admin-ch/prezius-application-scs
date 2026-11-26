import { Observable, throwError } from 'rxjs';
import { Action } from '@ngrx/store';
import { FeatureFlagService } from '../../services/feature-flag.service';
import { FeatureFlagEffect } from './feature-flag.effect';
import { TestScheduler } from 'rxjs/internal/testing/TestScheduler';
import { TestBed } from '@angular/core/testing';
import { provideMockActions } from '@ngrx/effects/testing';
import { featureFlagsReceived, loadFeatureFlags, loadFeatureFlagsFailed } from '../actions/feature-flag.action';
import { FeatureFlags } from '../../model/feature-flags.model';

describe('Feature Flag Effects', (): void => {
  let actions$: Observable<Action> = new Observable<Action>();
  let mockFeatureFlagService: Partial<jest.Mocked<FeatureFlagService>>;
  let effects: FeatureFlagEffect;
  let testScheduler: TestScheduler;

  beforeEach((): void => {
    mockFeatureFlagService = {
      loadFeatureFlags: jest.fn(),
    };
    TestBed.configureTestingModule({
      imports: [],
      providers: [
        FeatureFlagEffect,
        FeatureFlagService,
        provideMockActions(() => actions$),
        {
          provide: FeatureFlagService,
          useValue: mockFeatureFlagService,
        },
      ],
    });
    effects = TestBed.inject(FeatureFlagEffect);
    testScheduler = new TestScheduler((actual, expected): void => {
      expect(actual).toEqual(expected);
    });
  });

  it('should dispatch the success action when request succeeds', (): void => {
    testScheduler.run(({ cold, hot, expectObservable }): void => {
      actions$ = hot('-a', { a: loadFeatureFlags });
      // @ts-ignore
      mockFeatureFlagService.loadFeatureFlags.mockReturnValue(cold('--a|', { a: {} as FeatureFlags }));

      expectObservable(effects.loadFeatureFlags$).toBe('---c', {
        c: {
          type: featureFlagsReceived.type,
          featureFlags: {},
        },
      });
    });
  });

  it('should dispatch the failed action when request fails', (): void => {
    testScheduler.run(({ cold, hot, expectObservable }): void => {
      actions$ = hot('-a', { a: loadFeatureFlags });
      const mockError = new Error();
      // @ts-ignore
      mockFeatureFlagService.loadFeatureFlags.mockReturnValue(throwError(() => mockError));

      expectObservable(effects.loadFeatureFlags$).toBe('-c', {
        c: {
          type: loadFeatureFlagsFailed.type,
          error: mockError,
        },
      });
    });
  });
});
