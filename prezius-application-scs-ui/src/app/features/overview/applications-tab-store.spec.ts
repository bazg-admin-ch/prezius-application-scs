import { TestBed } from '@angular/core/testing';
import { createApplicationsTabStore } from './applications-tab-store';
import { ApplicationStatus, GetApplicationsPageResponseDto, SearchApplicationsService } from '../../modules/openapi';
import { of } from 'rxjs';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { QdSortDirection } from '@quadrel-enterprise-ui/framework';

describe('ApplicationsTabStore', () => {
  let searchApplicationsService: jest.Mocked<SearchApplicationsService>;

  beforeEach(() => {
    searchApplicationsService = {
      searchApplications: jest.fn(),
    } as any;

    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting(), { provide: SearchApplicationsService, useValue: searchApplicationsService }],
    });
  });

  describe('with supported statuses', () => {
    it('should initialize with totalElements 0', () => {
      const Store = TestBed.runInInjectionContext(() => createApplicationsTabStore([ApplicationStatus.Submitted, ApplicationStatus.ReadyForApproval]));
      const store = TestBed.runInInjectionContext(() => new Store());

      expect(store.totalElements()).toBe(0);
    });

    it('should merge supported statuses when no status category is present in filter', (done) => {
      const supportedStatuses = [ApplicationStatus.Submitted, ApplicationStatus.ReadyForApproval];
      const mockResponse: GetApplicationsPageResponseDto = {
        content: [],
        pageNumber: 0,
        pageSize: 10,
        totalElements: 15,
        totalPages: 2,
      };
      searchApplicationsService.searchApplications.mockReturnValue(of(mockResponse) as any);

      const Store = TestBed.runInInjectionContext(() => createApplicationsTabStore(supportedStatuses));
      const store = TestBed.runInInjectionContext(() => new Store());

      store.searchApplications({ filter: { uid: 'test-uid', categories: [] }, page: 0, size: 10, sort: [] }).subscribe(() => {
        expect(store.totalElements()).toBe(15);
        expect(searchApplicationsService.searchApplications).toHaveBeenCalledWith(
          JSON.stringify({
            uid: 'test-uid',
            categories: [{ category: 'status', items: supportedStatuses }],
          }),
          '',
          0,
          10,
        );
        done();
      });
    });

    it('should NOT merge supported statuses when status category is already present in filter', (done) => {
      const supportedStatuses = [ApplicationStatus.Submitted];
      const userSelectedStatus = [ApplicationStatus.CustomerReviewRequested];
      const mockResponse: GetApplicationsPageResponseDto = {
        content: [],
        pageNumber: 0,
        pageSize: 10,
        totalElements: 5,
        totalPages: 1,
      };
      searchApplicationsService.searchApplications.mockReturnValue(of(mockResponse) as any);

      const Store = TestBed.runInInjectionContext(() => createApplicationsTabStore(supportedStatuses));
      const store = TestBed.runInInjectionContext(() => new Store());

      const userFilter = {
        uid: 'test-uid',
        categories: [{ category: 'status', items: userSelectedStatus }],
      };

      store.searchApplications({ filter: userFilter, page: 0, size: 10, sort: [] }).subscribe(() => {
        expect(searchApplicationsService.searchApplications).toHaveBeenCalledWith(JSON.stringify(userFilter), '', 0, 10);
        done();
      });
    });

    it('should update totalElements when searchApplications returns data', (done) => {
      const mockResponse: GetApplicationsPageResponseDto = {
        content: [],
        pageNumber: 0,
        pageSize: 10,
        totalElements: 42,
        totalPages: 5,
      };
      searchApplicationsService.searchApplications.mockReturnValue(of(mockResponse) as any);

      const Store = TestBed.runInInjectionContext(() => createApplicationsTabStore([ApplicationStatus.Submitted]));
      const store = TestBed.runInInjectionContext(() => new Store());

      store.searchApplications({ filter: { uid: 'test-uid', categories: [] }, page: 0, size: 10, sort: [] }).subscribe(() => {
        expect(store.totalElements()).toBe(42);
        done();
      });
    });
  });

  describe('without supported statuses', () => {
    it('should not merge any filter when searchApplications is called', (done) => {
      const mockResponse: GetApplicationsPageResponseDto = {
        content: [],
        pageNumber: 0,
        pageSize: 10,
        totalElements: 20,
        totalPages: 2,
      };
      searchApplicationsService.searchApplications.mockReturnValue(of(mockResponse) as any);

      const Store = TestBed.runInInjectionContext(() => createApplicationsTabStore());
      const store = TestBed.runInInjectionContext(() => new Store());

      store.searchApplications({ filter: { uid: 'test-uid', categories: [] }, page: 0, size: 10, sort: [] }).subscribe(() => {
        expect(searchApplicationsService.searchApplications).toHaveBeenCalledWith(JSON.stringify({ uid: 'test-uid', categories: [] }), '', 0, 10);
        expect(store.totalElements()).toBe(20);
        done();
      });
    });

    it('should convert sort parameters correctly', (done) => {
      const mockResponse: GetApplicationsPageResponseDto = {
        content: [],
        pageNumber: 0,
        pageSize: 10,
        totalElements: 20,
        totalPages: 2,
      };
      searchApplicationsService.searchApplications.mockReturnValue(of(mockResponse) as any);

      const Store = TestBed.runInInjectionContext(() => createApplicationsTabStore());
      const store = TestBed.runInInjectionContext(() => new Store());

      const sortParam = [{ column: 'createdAt', direction: QdSortDirection.DESC }];
      store.searchApplications({ filter: { uid: 'test-uid', categories: [] }, page: 0, size: 10, sort: sortParam }).subscribe(() => {
        expect(searchApplicationsService.searchApplications).toHaveBeenCalledWith(JSON.stringify({ uid: 'test-uid', categories: [] }), 'sort=createdAt,desc', 0, 10);
        done();
      });
    });
  });
});
