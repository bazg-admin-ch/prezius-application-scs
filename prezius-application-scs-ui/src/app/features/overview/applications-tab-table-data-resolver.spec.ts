import { ApplicationsTabTableDataResolver, ApplicationsTabStoreInterface } from './applications-tab-table-data-resolver';
import { ApplicationStatus, ApplicationType, GetApplicationsPageResponseDto } from '../../modules/openapi';
import { of } from 'rxjs';

describe('ApplicationsTabTableDataResolver', () => {
  let mockStore: jest.Mocked<ApplicationsTabStoreInterface>;
  let resolver: ApplicationsTabTableDataResolver;

  beforeEach(() => {
    mockStore = {
      searchApplications: jest.fn(),
    };
    resolver = new ApplicationsTabTableDataResolver(mockStore);
  });

  it('should return empty data when size is 0', (done) => {
    resolver
      .resolve({
        filter: { uid: 'test-uid', categories: [] } as any,
        page: 0,
        size: 0,
        sort: [],
      })
      .subscribe((result) => {
        expect(result).toEqual({
          data: [],
          page: 0,
          size: 0,
          totalElements: 0,
        });
        expect(mockStore.searchApplications).not.toHaveBeenCalled();
        done();
      });
  });

  it('should call store searchApplications and map response correctly', (done) => {
    const mockResponse: GetApplicationsPageResponseDto = {
      content: [
        {
          id: '123',
          applicationType: ApplicationType.NewRegistration,
          registrationDetailType: 'MELTERS_LICENCE',
          businessPartnerId: 'BP001',
          businessPartnerName: 'Test Partner',
          submittedAt: '2025-01-01',
          businessId: 'BUS001',
          status: ApplicationStatus.Submitted,
        },
      ],
      pageNumber: 1,
      pageSize: 10,
      totalElements: 1,
      totalPages: 1,
    };

    mockStore.searchApplications.mockReturnValue(of(mockResponse));

    resolver
      .resolve({
        filter: { uid: 'test-uid', categories: [], status: [ApplicationStatus.Submitted] } as any,
        page: 1,
        size: 10,
        sort: [],
      })
      .subscribe((result) => {
        expect(mockStore.searchApplications).toHaveBeenCalledWith({
          filter: { uid: 'test-uid', categories: [], status: [ApplicationStatus.Submitted] },
          page: 1,
          size: 10,
          sort: [],
        });
        expect(result.data).toHaveLength(1);
        expect(result.data[0]).toEqual({
          id: '123',
          applicationType: ApplicationType.NewRegistration,
          registrationDetailType: 'MELTERS_LICENCE',
          businessPartnerId: 'BP001',
          businessPartnerName: 'Test Partner',
          createdAt: '2025-01-01',
          businessId: 'BUS001',
          status: ApplicationStatus.Submitted,
        });
        expect(result.page).toBe(1);
        expect(result.size).toBe(10);
        expect(result.totalElements).toBe(1);
        done();
      });
  });

  it('should handle sort parameter correctly', (done) => {
    const mockResponse: GetApplicationsPageResponseDto = {
      content: [],
      pageNumber: 0,
      pageSize: 10,
      totalElements: 0,
      totalPages: 0,
    };

    mockStore.searchApplications.mockReturnValue(of(mockResponse));

    resolver
      .resolve({
        filter: { uid: 'test-uid', categories: [] } as any,
        page: 0,
        size: 10,
        sort: [{ column: 'createdAt', direction: 'desc' }] as any,
      })
      .subscribe(() => {
        expect(mockStore.searchApplications).toHaveBeenCalledWith({
          filter: { uid: 'test-uid', categories: [] },
          page: 0,
          size: 10,
          sort: [{ column: 'createdAt', direction: 'desc' }],
        });
        done();
      });
  });
});
