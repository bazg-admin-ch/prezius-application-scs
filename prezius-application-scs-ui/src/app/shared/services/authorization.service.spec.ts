import { TestBed } from '@angular/core/testing';
import { AuthorizationService } from './authorization.service';
import { QdAuthorizationService, QdRoleFilter } from '@quadrel-enterprise-ui/auth';
import { of } from 'rxjs';

describe('AuthorizationService', () => {
  let authorizationService: AuthorizationService;
  let qdAuthorizationService: Partial<jest.Mocked<QdAuthorizationService>>;

  beforeEach(() => {
    qdAuthorizationService = {
      getPartnersMatchingRole: jest.fn(),
      hasRoleForAllPartners: jest.fn(),
    };
    TestBed.configureTestingModule({
      providers: [
        AuthorizationService,
        {
          provide: QdAuthorizationService,
          useValue: qdAuthorizationService,
        },
      ],
    });
    authorizationService = TestBed.inject(AuthorizationService);
  });

  describe('getAuthorizedBusinessPartner', () => {
    it('should return BP id when application read role is present for exactly one BP', (done) => {
      // @ts-ignore
      qdAuthorizationService.getPartnersMatchingRole.mockReturnValue(of(['1193543']));
      authorizationService.getAuthorizedBusinessPartnerId().subscribe((authorizedBpIds) => {
        expect(qdAuthorizationService.getPartnersMatchingRole).toHaveBeenCalledWith({
          system: 'prezius',
          resource: 'application',
          operation: 'read',
        });
        expect(authorizedBpIds).toStrictEqual('1193543');
        done();
      });
    });

    it('should return null when application read role is present for multiple BPs', (done) => {
      // @ts-ignore
      qdAuthorizationService.getPartnersMatchingRole.mockReturnValue(of(['2135', '89745']));
      authorizationService.getAuthorizedBusinessPartnerId().subscribe((authorizedBpIds) => {
        expect(qdAuthorizationService.getPartnersMatchingRole).toHaveBeenCalledWith({
          system: 'prezius',
          resource: 'application',
          operation: 'read',
        });
        expect(authorizedBpIds).toBeNull();
        done();
      });
    });

    it('should return null when application read role is missing', (done) => {
      // @ts-ignore
      qdAuthorizationService.getPartnersMatchingRole.mockReturnValue(of([]));
      authorizationService.getAuthorizedBusinessPartnerId().subscribe((authorizedBpIds) => {
        expect(qdAuthorizationService.getPartnersMatchingRole).toHaveBeenCalledWith({
          system: 'prezius',
          resource: 'application',
          operation: 'read',
        });
        expect(authorizedBpIds).toBeNull();
        done();
      });
    });
  });

  describe('isAuthorizedAsEmployee', () => {
    const expectedAgreementApplicationFilter = {
      condition: 'all',
      operation: 'read',
      resource: 'agreement-application',
      system: 'prezius',
      tenant: '{any}',
    } as QdRoleFilter;
    const expectedMarkLicenceApplicationFilter = {
      condition: 'all',
      operation: 'read',
      resource: 'marklicence-application',
      system: 'prezius',
      tenant: '{any}',
    } as QdRoleFilter;
    it('should return true when authorized to read agreement-application or marklicence-application', (done) => {
      // @ts-ignore
      qdAuthorizationService.hasRoleForAllPartners.mockReturnValue(of(true));
      authorizationService.isAuthorizedAsEmployee().subscribe((isAuthorizedAsEmployee) => {
        expect(isAuthorizedAsEmployee).toBe(true);

        expect(qdAuthorizationService.hasRoleForAllPartners).toHaveBeenNthCalledWith(1, expectedAgreementApplicationFilter);
        expect(qdAuthorizationService.hasRoleForAllPartners).toHaveBeenNthCalledWith(2, expectedMarkLicenceApplicationFilter);
        expect(qdAuthorizationService.hasRoleForAllPartners).toHaveBeenCalledTimes(2);
        done();
      });
    });

    it('should return false when not authorized to read agreement-application or marklicence-application', (done) => {
      // @ts-ignore
      qdAuthorizationService.hasRoleForAllPartners.mockReturnValue(of(true));
      authorizationService.isAuthorizedAsEmployee().subscribe((isAuthorizedAsEmployee) => {
        expect(isAuthorizedAsEmployee).toBe(true);

        expect(qdAuthorizationService.hasRoleForAllPartners).toHaveBeenNthCalledWith(1, expectedAgreementApplicationFilter);
        expect(qdAuthorizationService.hasRoleForAllPartners).toHaveBeenNthCalledWith(2, expectedMarkLicenceApplicationFilter);
        expect(qdAuthorizationService.hasRoleForAllPartners).toHaveBeenCalledTimes(2);
        done();
      });
    });

    it('should return true when authorized to read agreement-application only', (done) => {
      // @ts-ignore
      qdAuthorizationService.hasRoleForAllPartners.mockImplementation((roleFilterOrSystem: QdRoleFilter) => {
        return of(roleFilterOrSystem.resource === 'agreement-application');
      });
      authorizationService.isAuthorizedAsEmployee().subscribe((isAuthorizedAsEmployee) => {
        expect(isAuthorizedAsEmployee).toBe(true);
        done();
      });
    });

    it('should return true when authorized to read marklicence-application only', (done) => {
      // @ts-ignore
      qdAuthorizationService.hasRoleForAllPartners.mockImplementation((roleFilterOrSystem: QdRoleFilter) => {
        return of(roleFilterOrSystem.resource === 'marklicence-application');
      });
      authorizationService.isAuthorizedAsEmployee().subscribe((isAuthorizedAsEmployee) => {
        expect(isAuthorizedAsEmployee).toBe(true);
        done();
      });
    });
  });

  describe('isAuthorized', () => {
    const expectedAgreementApplicationFilter = {
      condition: 'all',
      operation: 'read',
      resource: 'agreement-application',
      system: 'prezius',
      tenant: '{any}',
    } as QdRoleFilter;
    const expectedMarkLicenceApplicationFilter = {
      condition: 'all',
      operation: 'read',
      resource: 'marklicence-application',
      system: 'prezius',
      tenant: '{any}',
    } as QdRoleFilter;
    const expectQdAuthServiceCalledCorrectly = () => {
      expect(qdAuthorizationService.getPartnersMatchingRole).toHaveBeenCalledWith({
        system: 'prezius',
        resource: 'application',
        operation: 'read',
      });
      expect(qdAuthorizationService.hasRoleForAllPartners).toHaveBeenNthCalledWith(1, expectedAgreementApplicationFilter);
      expect(qdAuthorizationService.hasRoleForAllPartners).toHaveBeenNthCalledWith(2, expectedMarkLicenceApplicationFilter);
      expect(qdAuthorizationService.hasRoleForAllPartners).toHaveBeenCalledTimes(2);
    };
    it('should return true if BP role is present but employee role is missing', (done) => {
      // @ts-ignore
      qdAuthorizationService.getPartnersMatchingRole.mockReturnValue(of(['1193543']));
      // @ts-ignore
      qdAuthorizationService.hasRoleForAllPartners.mockReturnValue(of(false));
      authorizationService.isAuthorized().subscribe((authorized) => {
        expect(authorized).toBe(true);
        done();
      });
    });

    it('should return true if BP role is missing but employee role is present', (done) => {
      // @ts-ignore
      qdAuthorizationService.getPartnersMatchingRole.mockReturnValue(of([]));
      // @ts-ignore
      qdAuthorizationService.hasRoleForAllPartners.mockReturnValue(of(true));
      authorizationService.isAuthorized().subscribe((authorized) => {
        expectQdAuthServiceCalledCorrectly();
        expect(authorized).toBe(true);
        done();
      });
    });

    it('should return true if BP role is present and employee role is present', (done) => {
      // @ts-ignore
      qdAuthorizationService.getPartnersMatchingRole.mockReturnValue(of(['1193543']));
      // @ts-ignore
      qdAuthorizationService.hasRoleForAllPartners.mockReturnValue(of(true));
      authorizationService.isAuthorized().subscribe((authorized) => {
        expectQdAuthServiceCalledCorrectly();
        expect(authorized).toBe(true);
        done();
      });
    });

    it('should return false if BP role is missing and employee role is missing', (done) => {
      // @ts-ignore
      qdAuthorizationService.getPartnersMatchingRole.mockReturnValue(of([]));
      // @ts-ignore
      qdAuthorizationService.hasRoleForAllPartners.mockReturnValue(of(false));
      authorizationService.isAuthorized().subscribe((authorized) => {
        expectQdAuthServiceCalledCorrectly();
        expect(authorized).toBe(false);
        done();
      });
    });

    it('should return false if BP role is present for multiple BPs and employee role is missing', (done) => {
      // @ts-ignore
      qdAuthorizationService.getPartnersMatchingRole.mockReturnValue(of(['1', '2']));
      // @ts-ignore
      qdAuthorizationService.hasRoleForAllPartners.mockReturnValue(of(false));
      authorizationService.isAuthorized().subscribe((authorized) => {
        expectQdAuthServiceCalledCorrectly();
        expect(authorized).toBe(false);
        done();
      });
    });
  });
});
