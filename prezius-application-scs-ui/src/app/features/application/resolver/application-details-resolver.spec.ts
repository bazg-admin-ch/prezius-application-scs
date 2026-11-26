import { TestBed } from '@angular/core/testing';
import { ApplicationDetailsResolver } from './application-details-resolver';
import { ActivatedRoute } from '@angular/router';
import { DetailStore } from '../detail-store';
import { ApplicationDetailsDto, ApplicationStatus, ApplicationType, RegistrationDetailType } from '../../../modules/openapi';
import { signal } from '@angular/core';
import { firstValueFrom } from 'rxjs';

describe('ApplicationDetailsResolver', () => {
  let resolver: ApplicationDetailsResolver;
  let detailStoreMock: any;
  let activatedRouteMock: any;

  const applicationDetails: ApplicationDetailsDto = {
    applicationType: ApplicationType.NewRegistration,
    status: ApplicationStatus.Draft,
    submittedAt: '2025-11-27',
    registrationDetailType: RegistrationDetailType.AssayersMark,
    requiredDocuments: [],
    businessPartner: {
      id: '123',
      name: 'fritz',
      email: 'fritz@mail.ch',
      phoneNumber: '123456789',
      addressStreet: '12',
      addressCountry: 'CH',
      zipCode: '3000',
      city: 'Bern',
    },
    businessId: '251127-PMAP-00-123456',
  };

  beforeEach(() => {
    detailStoreMock = {
      applicationDetails: signal(applicationDetails),
      loadedApplicationDetails: signal(false),
      loadedApplicationProgress: signal(false),
      updateApplicationId: jest.fn(),
      loadApplicationDetails: jest.fn(),
      loadApplicationProgress: jest.fn(),
      loadApplicationActions: jest.fn(),
      loadServiceEndpoints: jest.fn(),
    };

    activatedRouteMock = {
      snapshot: {
        paramMap: {
          get: jest.fn().mockReturnValue('4312'),
        },
      },
    };

    TestBed.configureTestingModule({
      providers: [ApplicationDetailsResolver, { provide: DetailStore, useValue: detailStoreMock }, { provide: ActivatedRoute, useValue: activatedRouteMock }],
    });

    resolver = TestBed.inject(ApplicationDetailsResolver);
  });

  it('should call updateApplicationId with applicationId from route', () => {
    detailStoreMock.loadedApplicationDetails.set(true);

    resolver.resolve().subscribe();

    expect(detailStoreMock.updateApplicationId).toHaveBeenCalledWith('4312');
  });

  it('should call loadApplicationDetails without parameters', () => {
    detailStoreMock.loadedApplicationDetails.set(true);

    resolver.resolve().subscribe();

    expect(detailStoreMock.loadApplicationDetails).toHaveBeenCalledWith();
  });

  it('should call loadApplicationProgress without parameters', () => {
    detailStoreMock.loadedApplicationProgress.set(true);

    resolver.resolve().subscribe();

    expect(detailStoreMock.loadApplicationProgress).toHaveBeenCalledWith();
  });

  it('should call loadApplicationActions without parameters', () => {
    resolver.resolve().subscribe();

    expect(detailStoreMock.loadApplicationActions).toHaveBeenCalledWith();
  });

  it('should call loadServiceEndpoints without parameters', () => {
    resolver.resolve().subscribe();

    expect(detailStoreMock.loadServiceEndpoints).toHaveBeenCalledWith();
  });

  it('should emit formatted applicationDetails when loaded is true', async () => {
    const resolve$ = resolver.resolve();

    detailStoreMock.loadedApplicationDetails.set(true);

    const result = await firstValueFrom(resolve$);

    expect(result).toBeTruthy();
    expect(result.submittedAt).toBe('27.11.2025');
  });

  it('should emit empty submittedAt when submittedAt is null', async () => {
    detailStoreMock.applicationDetails.set({ ...applicationDetails, submittedAt: null });

    const resolve$ = resolver.resolve();

    detailStoreMock.loadedApplicationDetails.set(true);

    const result = await firstValueFrom(resolve$);

    expect(result.submittedAt).toBe('-');
  });
});
