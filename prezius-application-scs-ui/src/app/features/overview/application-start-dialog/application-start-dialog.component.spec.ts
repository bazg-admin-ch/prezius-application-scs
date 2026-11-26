import { ComponentFixture, TestBed } from '@angular/core/testing';

import { ApplicationStartDialogComponent } from './application-start-dialog.component';
import { TranslateModule, TranslateService } from '@ngx-translate/core';
import { NO_ERRORS_SCHEMA, signal } from '@angular/core';
import { StoreModule } from '@ngrx/store';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { provideHttpClient } from '@angular/common/http';
import { DialogRef } from '@angular/cdk/dialog';
import { OverviewStore } from '../overview-store';
import { provideMockStore } from '@ngrx/store/testing';
import { ApplicationStartOptionDto, ApplicationStartOptionsResponseDto, CreateApplicationService, UserInputOptionDto, UserInputRequiredBlockerDto } from '../../../modules/openapi';
import { of, Subject } from 'rxjs';
import { Router } from '@angular/router';
import { createFakeDialogRef, createFakeDialogService } from '../../../shared/test/service-mocks';
import { RequireUserInfoDialogComponent } from '../require-user-input-dialog/require-user-info-dialog.component';
import { QdDialogService } from '@quadrel-enterprise-ui/framework';
import { AuthorizationService } from '../../../shared/services/authorization.service';
import { ApplicationStartFormDialogComponent } from '../application-start-form-dialog/application-start-form-dialog.component';

describe('ApplicationStartDialogComponent', (): void => {
  let component: ApplicationStartDialogComponent;
  let fixture: ComponentFixture<ApplicationStartDialogComponent>;
  let createApplicationService: CreateApplicationService;
  let translateService: TranslateService;
  let store: InstanceType<typeof OverviewStore>;
  let dialogRef: DialogRef<any>;
  let dialogService: QdDialogService;

  const fakeUserInputOption = {} as UserInputOptionDto;
  const fakeStoreFunctions = {
    startOptions: signal({} as ApplicationStartOptionsResponseDto),
    getContentData: jest.fn(),
    createApplication: jest.fn(),
  };

  const fakeRouter = { navigate: jest.fn() };

  const fakeCreateApplicationService = {
    uiApiApplicationsPost: jest.fn(),
  };

  const fakeAuthorizationService: Partial<AuthorizationService> = {
    isAuthorizedAsEmployee: () => of(false),
  };

  beforeEach(async (): Promise<void> => {
    await TestBed.configureTestingModule({
      imports: [TranslateModule.forRoot(), ApplicationStartDialogComponent, RequireUserInfoDialogComponent, ApplicationStartFormDialogComponent, StoreModule.forRoot({})],
      providers: [
        { provide: DialogRef, useValue: createFakeDialogRef({ name: 'test' }) },
        { provide: QdDialogService, useFactory: createFakeDialogService },
        { provide: Router, useValue: fakeRouter },
        { provide: CreateApplicationService, useValue: fakeCreateApplicationService },
        provideMockStore({}),
        { provide: OverviewStore, useValue: fakeStoreFunctions },
        { provide: AuthorizationService, useValue: fakeAuthorizationService },
        provideHttpClientTesting(),
        provideHttpClient(),
      ],
      schemas: [NO_ERRORS_SCHEMA],
    }).compileComponents();
  });

  beforeEach((): void => {
    translateService = TestBed.inject(TranslateService);
    translateService.use('de');
    fixture = TestBed.createComponent(ApplicationStartDialogComponent);
    jest.spyOn(fixture.componentInstance.store, 'getContentData').mockReturnValue({
      LICENCE: [],
      AGREEMENT: [],
      MARK: [],
      OTHERS: [],
    });
    store = TestBed.inject(OverviewStore);
    component = fixture.componentInstance;
    createApplicationService = TestBed.inject(CreateApplicationService);
    dialogRef = TestBed.inject(DialogRef);
    dialogService = TestBed.inject(QdDialogService);
    fixture.detectChanges();
  });

  it('should create', (): void => {
    expect(component).toBeTruthy();
  });

  describe('createApplication()', () => {
    it('should call requestUserInfo() if blocker type is USER_INPUT_REQUIRED', () => {
      const option = { blocker: { type: 'USER_INPUT_REQUIRED' } } as ApplicationStartOptionDto;
      const spy = jest.spyOn(component as any, 'requestUserInfo');
      const dialogSpy = jest.spyOn(component as any, 'openApplicationStartFormDialog');

      component.createApplication(option);

      expect(spy).toHaveBeenCalledWith(option.blocker);
      expect(dialogSpy).not.toHaveBeenCalled();
    });

    it('should open ApplicationStartFormDialog if no blocker', () => {
      const option = {
        uniqueRegistrationDetailType: 'MELTERS_LICENCE',
      } as ApplicationStartOptionDto;
      const spy = jest.spyOn(component['dialogService'], 'open');
      component.createApplication(option);

      expect(spy).toHaveBeenCalled();
      const callArgs = spy.mock.calls[0];
      expect(callArgs[0]).toBe(ApplicationStartFormDialogComponent);
      expect(callArgs[1]?.['data']?.['registrationDetailType']).toBe('MELTERS_LICENCE');
    });
  });

  describe('requestUserInfo()', () => {
    it('should open RequireUserInfoDialogComponent with correct config', () => {
      const blocker: UserInputRequiredBlockerDto = {
        type: 'USER_INPUT_REQUIRED',
        questionKey: 'key',
        yes: fakeUserInputOption,
        no: fakeUserInputOption,
      };
      const methodSpy = jest.spyOn(component['dialogService'], 'open');

      component.requestUserInfo(blocker);

      expect(methodSpy).toHaveBeenCalled();
    });

    it('should open ApplicationStartFormDialog when user input dialog closed with result', () => {
      const blocker: UserInputRequiredBlockerDto = {
        type: 'USER_INPUT_REQUIRED',
        questionKey: 'key',
        yes: fakeUserInputOption,
        no: fakeUserInputOption,
      };
      const result = { registrationDetailType: 'MELTERS_LICENCE' };
      const closed$ = new Subject<any>();
      jest.spyOn(component['dialogService'], 'open').mockReturnValue({ closed: closed$.asObservable() } as DialogRef);
      const spy = jest.spyOn(component as any, 'openApplicationStartFormDialog');

      component.requestUserInfo(blocker);
      closed$.next(result);

      expect(spy).toHaveBeenCalledWith('MELTERS_LICENCE');
    });

    it('should not open ApplicationStartFormDialog if result is null', () => {
      const blocker: UserInputRequiredBlockerDto = {
        type: 'USER_INPUT_REQUIRED',
        questionKey: 'key',
        yes: fakeUserInputOption,
        no: fakeUserInputOption,
      };

      const closed$ = new Subject<any>();
      jest.spyOn(component['dialogService'], 'open').mockReturnValue({ closed: closed$.asObservable() } as DialogRef);
      const spy = jest.spyOn(component as any, 'openApplicationStartFormDialog');

      component.requestUserInfo(blocker);
      closed$.next(null);

      expect(spy).not.toHaveBeenCalled();
    });
  });
});
