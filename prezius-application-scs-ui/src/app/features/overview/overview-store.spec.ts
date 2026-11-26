import { TestBed } from '@angular/core/testing';
import { OverviewStore } from './overview-store';
import { HttpTestingController, provideHttpClientTesting, TestRequest } from '@angular/common/http/testing';
import { provideHttpClient } from '@angular/common/http';
import { NO_ERRORS_SCHEMA } from '@angular/core';
import {
  ApplicationStartOptionDto,
  ApplicationStartOptionsService,
  ApplicationType,
  CreateApplicationService,
  CreateNewRegistrationApplicationRequestDto,
  RegistrationDetailType,
  RegistrationType,
} from '../../modules/openapi';
import { QdDialogService } from '@quadrel-enterprise-ui/framework';
import { Router } from '@angular/router';
import { of, throwError } from 'rxjs';
import { AuthorizationService } from '../../shared/services/authorization.service';

describe('OverviewStore', (): void => {
  let store: InstanceType<typeof OverviewStore>;
  let httpMock: HttpTestingController;
  let service: ApplicationStartOptionsService;
  let dialogService: QdDialogService;
  let router: Router;
  let createApplicationService: CreateApplicationService;

  const fakeRouter = { navigate: jest.fn() };
  const fakeDialogService = { closeAll: jest.fn() };
  const fakeCreateApplicationService = {
    uiApiApplicationsPost: jest.fn(),
  };
  const fakeAuthorizationService: Partial<AuthorizationService> = {
    isAuthorizedAsEmployee: () => of(false),
  };

  beforeEach((): void => {
    TestBed.configureTestingModule({
      imports: [],
      providers: [
        { provide: CreateApplicationService, useValue: fakeCreateApplicationService },
        { provide: QdDialogService, useValue: fakeDialogService },
        { provide: Router, useValue: fakeRouter },
        { provide: AuthorizationService, useValue: fakeAuthorizationService },
        provideHttpClient(),
        provideHttpClientTesting(),
        ApplicationStartOptionsService,
      ],
      schemas: [NO_ERRORS_SCHEMA],
    });

    store = TestBed.inject(OverviewStore);
    httpMock = TestBed.inject(HttpTestingController);
    service = TestBed.inject(ApplicationStartOptionsService);
    dialogService = TestBed.inject(QdDialogService);
    router = TestBed.inject(Router);
    createApplicationService = TestBed.inject(CreateApplicationService);
  });

  it('should create the store and use the default value', (): void => {
    expect(store.startOptions()).not.toBeNull();
    expect(store.startOptions()).toStrictEqual({});
    expect(store.loading()).toBeTruthy();
    expect(store.businessPartners()).toStrictEqual([]);
    expect(store.isEmployee()).toBeFalsy();
  });

  describe('Get Requests', () => {
    beforeEach(() => {
      const requests: TestRequest[] = httpMock.match('http://localhost:8097/prezius-application/ui-api/application-start-options');

      expect(requests[0].request.method).toBe('GET');

      requests[0].flush({
        startOptions: [
          {
            optionType: ApplicationStartOptionDto.StartOptionEnum.CollectiveResponsibilityMark,
            isStartable: true,
            reason: undefined,
            registrationDetailType: RegistrationDetailType.MeltersMark,
            existingRegistrations: [],
            registrationType: RegistrationType.Mark,
          },
          {
            optionType: ApplicationStartOptionDto.StartOptionEnum.MeltersLicenceAndMark,
            isStartable: true,
            reason: undefined,
            registrationDetailType: RegistrationDetailType.AssayersMark,
            existingRegistrations: [],
            registrationType: RegistrationType.Mark,
          },
          {
            optionType: ApplicationStartOptionDto.StartOptionEnum.MeltersLicenceAndMark,
            isStartable: true,
            reason: undefined,
            registrationDetailType: RegistrationDetailType.AssayerLicence,
            existingRegistrations: [],
            registrationType: RegistrationType.Licence,
          },
          {
            optionType: ApplicationStartOptionDto.StartOptionEnum.MeltersLicenceAndMark,
            isStartable: true,
            reason: undefined,
            registrationDetailType: RegistrationDetailType.MeltersLicence,
            existingRegistrations: [],
            registrationType: RegistrationType.Licence,
          },
        ],
      });
    });

    it('should store the data loaded from the api into the startoption object', (): void => {
      expect(store.loading()).toBeFalsy();
      expect(store.startOptions()).toStrictEqual({
        startOptions: [
          {
            existingRegistrations: [],
            isStartable: true,
            optionType: 'COLLECTIVE_RESPONSIBILITY_MARK',
            reason: undefined,
            registrationDetailType: 'MELTERS_MARK',
            registrationType: 'MARK',
          },
          {
            existingRegistrations: [],
            isStartable: true,
            optionType: 'MELTERS_LICENCE_AND_MARK',
            reason: undefined,
            registrationDetailType: 'ASSAYERS_MARK',
            registrationType: 'MARK',
          },
          {
            existingRegistrations: [],
            isStartable: true,
            optionType: 'MELTERS_LICENCE_AND_MARK',
            reason: undefined,
            registrationDetailType: 'ASSAYER_LICENCE',
            registrationType: 'LICENCE',
          },
          {
            existingRegistrations: [],
            isStartable: true,
            optionType: 'MELTERS_LICENCE_AND_MARK',
            reason: undefined,
            registrationDetailType: 'MELTERS_LICENCE',
            registrationType: 'LICENCE',
          },
        ],
      });
    });

    it('should', (): void => {
      expect(store.getContentData()['LICENCE']).toBeTruthy();
      expect(store.getContentData()['LICENCE'].length).toBe(2);
      expect(store.getContentData()['LICENCE']).toStrictEqual([
        {
          existingRegistrations: [],
          isStartable: true,
          optionType: 'MELTERS_LICENCE_AND_MARK',
          reason: undefined,
          registrationDetailType: 'ASSAYER_LICENCE',
          registrationType: 'LICENCE',
        },
        {
          existingRegistrations: [],
          isStartable: true,
          optionType: 'MELTERS_LICENCE_AND_MARK',
          reason: undefined,
          registrationDetailType: 'MELTERS_LICENCE',
          registrationType: 'LICENCE',
        },
      ]);
      expect(store.getContentData()['OTHERS']).toBeTruthy();
      expect(store.getContentData()['OTHERS']).toStrictEqual([]);
      expect(store.getContentData()['OTHERS'].length).toBe(0);
      expect(store.getContentData()['MARK']).toBeTruthy();
      expect(store.getContentData()['MARK'].length).toBe(2);
      expect(store.getContentData()['MARK']).toStrictEqual([
        {
          existingRegistrations: [],
          isStartable: true,
          optionType: 'COLLECTIVE_RESPONSIBILITY_MARK',
          reason: undefined,
          registrationDetailType: 'MELTERS_MARK',
          registrationType: 'MARK',
        },
        {
          existingRegistrations: [],
          isStartable: true,
          optionType: 'MELTERS_LICENCE_AND_MARK',
          reason: undefined,
          registrationDetailType: 'ASSAYERS_MARK',
          registrationType: 'MARK',
        },
      ]);
      expect(store.getContentData()['AGREEMENTS']).toBeFalsy();
    });
  });

  it('should load the business partners when the user is authorized as employee', () => {
    const expectedBusinessPartners = [
      {
        id: '1000131412',
        name: 'Altersheim Mels',
        addressStreet: 'Teststrasse',
        zipCode: '3027',
        city: 'Zollywood',
        phoneNumber: '+41 7891234567',
        email: 'metallo.prezioso@bazg.admin.ch',
      },
      {
        id: '1000131417',
        name: 'BAUMET AG',
        addressStreet: 'Preziosostrasse',
        zipCode: '3072',
        city: 'Testcity',
        phoneNumber: '+41 7891234567',
        email: 'metallo.prezioso@bazg.admin.ch',
      },
    ];
    jest.spyOn(fakeAuthorizationService, 'isAuthorizedAsEmployee').mockReturnValue(of(true));

    store.loadAll();

    const businessPartnerRequest: TestRequest = httpMock.expectOne({
      method: 'GET',
      url: 'http://localhost:8097/prezius-application/ui-api/businesspartners',
    });
    businessPartnerRequest.flush(expectedBusinessPartners);

    expect(store.loading()).toBeFalsy();
    expect(store.isEmployee()).toBeTruthy();
    expect(store.businessPartners()).toStrictEqual([
      {
        id: '1000131412',
        name: 'Altersheim Mels',
        addressStreet: 'Teststrasse',
        zipCode: '3027',
        city: 'Zollywood',
        phoneNumber: '+41 7891234567',
        email: 'metallo.prezioso@bazg.admin.ch',
      },
      {
        id: '1000131417',
        name: 'BAUMET AG',
        addressStreet: 'Preziosostrasse',
        zipCode: '3072',
        city: 'Testcity',
        phoneNumber: '+41 7891234567',
        email: 'metallo.prezioso@bazg.admin.ch',
      },
    ]);
  });

  it('should not load the business partners when the user is not authorized as employee', () => {
    jest.spyOn(fakeAuthorizationService, 'isAuthorizedAsEmployee').mockReturnValue(of(false));

    store.loadAll();

    expect(store.isEmployee()).toBeFalsy();
    expect(store.businessPartners()).toStrictEqual([]);
  });

  describe('sendCreateApplicationRequest()', () => {
    it('should close dialog and navigate on success', () => {
      const mockResponse = { id: '123' };
      fakeCreateApplicationService.uiApiApplicationsPost.mockReturnValue(of(mockResponse));

      const request: CreateNewRegistrationApplicationRequestDto = {
        applicationType: ApplicationType.NewRegistration,
        registrationDetailType: 'MELTERS_LICENCE',
        businessActivity: 'UNKNOWN',
      };
      store.createApplication(request);

      expect(fakeCreateApplicationService.uiApiApplicationsPost).toHaveBeenCalledWith(request);
      expect(dialogService.closeAll).toHaveBeenCalled();
      expect(router.navigate).toHaveBeenCalledWith(['views/application/123']);
    });

    it('should log error on failure', () => {
      const consoleSpy = jest.spyOn(console, 'error').mockImplementation(() => {});
      fakeCreateApplicationService.uiApiApplicationsPost.mockReturnValue(throwError(() => new Error('API error')));

      const request: CreateNewRegistrationApplicationRequestDto = {
        applicationType: ApplicationType.NewRegistration,
        registrationDetailType: 'ASSAYER_LICENCE',
        businessActivity: 'UNKNOWN',
      };
      store.createApplication(request);

      expect(fakeCreateApplicationService.uiApiApplicationsPost).toHaveBeenCalledWith(request);
      expect(consoleSpy).toHaveBeenCalledWith(expect.any(Error));

      consoleSpy.mockRestore();
    });
  });
});
