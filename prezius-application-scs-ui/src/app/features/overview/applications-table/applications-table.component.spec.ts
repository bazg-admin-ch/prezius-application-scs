import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ApplicationsTableComponent, ApplicationsTableConfig } from './applications-table.component';
import { TranslateModule } from '@ngx-translate/core';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { provideHttpClient } from '@angular/common/http';
import { Router } from '@angular/router';
import { NO_ERRORS_SCHEMA } from '@angular/core';
import { ApplicationStatus, BusinessPartnerDto } from '../../../modules/openapi';
import { ApplicationsTabTableDataResolver } from '../applications-tab-table-data-resolver';
import { StoreModule } from '@ngrx/store';

describe('ApplicationsTableComponent', () => {
  let component: ApplicationsTableComponent;
  let fixture: ComponentFixture<ApplicationsTableComponent>;
  let router: Router;
  let mockResolver: ApplicationsTabTableDataResolver;

  const mockBusinessPartners: BusinessPartnerDto[] = [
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

  const setTableConfig = (overrides: Partial<ApplicationsTableConfig> = {}) => {
    fixture.componentRef.setInput('config', {
      tableUid: 'test-applications',
      isEmployee: false,
      businessPartners: [],
      tableDataResolver: mockResolver,
      ...overrides,
    });
    fixture.detectChanges();
  };

  beforeEach(async () => {
    mockResolver = {
      resolve: jest.fn(),
    } as any;

    await TestBed.configureTestingModule({
      imports: [TranslateModule.forRoot(), ApplicationsTableComponent, StoreModule.forRoot({})],
      providers: [provideHttpClient(), provideHttpClientTesting(), { provide: Router, useValue: { navigate: jest.fn() } }],
      schemas: [NO_ERRORS_SCHEMA],
    }).compileComponents();

    fixture = TestBed.createComponent(ApplicationsTableComponent);
    component = fixture.componentInstance;
    router = TestBed.inject(Router);
  });

  it('should create', () => {
    setTableConfig();
    expect(component).toBeTruthy();
  });

  describe('tableConfig', () => {
    it('should use the stable table uid and sync pagination with the URL', () => {
      setTableConfig({ tableUid: 'inbox' });

      expect(component['tableConfig']()).toMatchObject({
        uid: 'inbox',
        pagination: {
          connectWithRouter: true,
        },
      });
    });

    it('should include businessPartnerName column for employees', () => {
      setTableConfig({ isEmployee: true, businessPartners: mockBusinessPartners });

      const columns = component['tableConfig']().columns;
      expect(columns.some((col: any) => col.column === 'businessPartnerName')).toBe(true);
    });

    it('should not include businessPartnerName column for business partners', () => {
      setTableConfig();

      const columns = component['tableConfig']().columns;
      expect(columns.some((col: any) => col.column === 'businessPartnerName')).toBe(false);
    });

    it('should include all common columns', () => {
      setTableConfig({ isEmployee: true, businessPartners: mockBusinessPartners });

      const columns = component['tableConfig']().columns;
      const columnNames = columns.map((col: any) => col.column);

      expect(columnNames).toContain('registrationDetailType');
      expect(columnNames).toContain('createdAt');
      expect(columnNames).toContain('businessId');
      expect(columnNames).toContain('status');
    });
  });

  describe('tableFiltersConfig', () => {
    it('should preserve filter state with a stable uid and sync it with the URL', () => {
      setTableConfig({ tableUid: 'inbox' });

      expect(component['tableFiltersConfig']()).toMatchObject({
        uid: 'inbox',
        connectWithRouter: true,
      });
    });

    it('should use registrationDetailType as filter category for type filter', () => {
      setTableConfig();

      const categories = component['tableFiltersConfig']().categories;
      expect(categories.some((cat: any) => cat.category === 'registrationDetailType')).toBe(true);
      expect(categories.some((cat: any) => cat.category === 'type')).toBe(false);
    });

    it('should include businessPartnerId filter for employees', () => {
      setTableConfig({ isEmployee: true, businessPartners: mockBusinessPartners });

      const categories = component['tableFiltersConfig']().categories;
      expect(categories.some((cat: any) => cat.category === 'businessPartnerId')).toBe(true);
    });

    it('should not include businessPartnerId filter for business partners', () => {
      setTableConfig();

      const categories = component['tableFiltersConfig']().categories;
      expect(categories.some((cat: any) => cat.category === 'businessPartnerId')).toBe(false);
    });

    it('should include preset status filter when provided', () => {
      const presetStatusFilter = [ApplicationStatus.Submitted, ApplicationStatus.ReadyForApproval];
      setTableConfig({
        isEmployee: true,
        businessPartners: mockBusinessPartners,
        presetStatusFilter,
      });

      const filterConfig = component['tableFiltersConfig']();
      const statusCategory = filterConfig.categories.find((cat: any) => cat.category === 'status');

      expect(statusCategory).toBeDefined();
      if (statusCategory) {
        expect(statusCategory.items?.length).toBe(presetStatusFilter.length);
        expect(statusCategory.items?.map((item: any) => item.item)).toEqual(presetStatusFilter);
      }
    });

    it('should include all statuses when no preset filter provided', () => {
      setTableConfig({ isEmployee: true, businessPartners: mockBusinessPartners });

      const filterConfig = component['tableFiltersConfig']();
      const statusCategory = filterConfig.categories.find((cat: any) => cat.category === 'status');

      expect(statusCategory).toBeDefined();
      if (statusCategory) {
        expect(statusCategory.items?.length).toBe(Object.values(ApplicationStatus).length);
      }
    });

    it('should include default values when preset status filter is provided', () => {
      const presetStatusFilter = [ApplicationStatus.Submitted, ApplicationStatus.ReadyForApproval];
      setTableConfig({
        isEmployee: true,
        businessPartners: mockBusinessPartners,
        presetStatusFilter,
      });

      const filterConfig = component['tableFiltersConfig']() as any;
      expect(filterConfig.defaultValues).toBeDefined();
      expect(filterConfig.defaultValues.status).toEqual(presetStatusFilter);
    });
  });

  describe('navigateToApplication', () => {
    it('should navigate to application detail page', () => {
      setTableConfig();

      const applicationId = 'test-app-123';
      const navigateSpy = jest.spyOn(router, 'navigate');
      component.navigateToApplication(applicationId);

      expect(navigateSpy).toHaveBeenCalledWith(['views/application/test-app-123']);
    });
  });
});
