import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { appEnvironment } from '../../../environments/environment';
import { FeatureFlagService } from './feature-flag.service';
import { FeatureFlags } from '../model/feature-flags.model';
import { provideHttpClient } from '@angular/common/http';

describe('FeatureFlagService', () => {
  let featureFlagService: FeatureFlagService;
  let httpTestingController: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting(), FeatureFlagService],
    });
    httpTestingController = TestBed.inject(HttpTestingController);
    featureFlagService = TestBed.inject(FeatureFlagService);
  });

  it('should call correct endpoint and return response', (done) => {
    const mockResponse: FeatureFlags = {
      PREZIUS_TEST_FEATURE_FLAG: true,
    } as FeatureFlags;

    featureFlagService.loadFeatureFlags().subscribe((data) => {
      expect(data.PREZIUS_TEST_FEATURE_FLAG).toEqual(true);
      done();
    });

    const request = httpTestingController.expectOne(`${appEnvironment.BACKEND_SERVICE_API}ui-api/features`);
    expect(request.request.method).toBe('GET');
    request.flush(mockResponse);
    httpTestingController.verify();
  });
});
