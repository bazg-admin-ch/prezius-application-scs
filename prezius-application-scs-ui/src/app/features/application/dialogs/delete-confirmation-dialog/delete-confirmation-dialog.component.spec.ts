import { ComponentFixture, TestBed } from '@angular/core/testing';
import { TranslateModule } from '@ngx-translate/core';
import { NO_ERRORS_SCHEMA } from '@angular/core';
import { DialogRef } from '@angular/cdk/dialog';
import { Router } from '@angular/router';
import { createFakeDialogRef, fakeDialogService } from '../../../../shared/test/service-mocks';
import { QdDialogService } from '@quadrel-enterprise-ui/framework';
import { DeleteConfirmationDialogComponent } from './delete-confirmation-dialog.component';
import { DetailStore } from '../../detail-store';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting, HttpTestingController } from '@angular/common/http/testing';
import { provideMockStore } from '@ngrx/store/testing';
import { provideRouter } from '@angular/router';

describe('DeleteConfirmationDialogComponent', (): void => {
  let component: DeleteConfirmationDialogComponent;
  let fixture: ComponentFixture<DeleteConfirmationDialogComponent>;
  let dialogRef: DialogRef;
  let detailStore: InstanceType<typeof DetailStore>;
  let router: Router;
  let httpMock: HttpTestingController;

  beforeEach(async (): Promise<void> => {
    await TestBed.configureTestingModule({
      imports: [TranslateModule.forRoot(), DeleteConfirmationDialogComponent],
      providers: [
        { provide: QdDialogService, useValue: fakeDialogService },
        { provide: DialogRef, useValue: createFakeDialogRef() },
        provideHttpClient(),
        provideHttpClientTesting(),
        provideMockStore({}),
        provideRouter([]),
      ],
      schemas: [NO_ERRORS_SCHEMA],
    }).compileComponents();
  });

  beforeEach((): void => {
    fixture = TestBed.createComponent(DeleteConfirmationDialogComponent);
    component = fixture.componentInstance;
    dialogRef = TestBed.inject(DialogRef);
    detailStore = TestBed.inject(DetailStore);
    router = TestBed.inject(Router);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach((): void => {
    fixture.destroy();
    httpMock.verify();
  });

  it('should create', (): void => {
    expect(component).toBeTruthy();
  });

  it('should close dialog when close() is called', (): void => {
    fixture.detectChanges();
    const closeSpy = jest.spyOn(dialogRef, 'close');

    component['close']();

    expect(closeSpy).toHaveBeenCalled();
  });

  it('should call deleteDraftApplication when confirm() is called', (): void => {
    fixture.detectChanges();
    detailStore.updateApplicationId('4312');
    const deleteSpy = jest.spyOn(detailStore, 'deleteDraftApplication');

    component['confirm']();

    expect(deleteSpy).toHaveBeenCalled();

    const deleteReq = httpMock.expectOne('http://localhost:8097/prezius-application/ui-api/applications/4312');
    expect(deleteReq.request.method).toBe('DELETE');
    deleteReq.flush({});
  });

  it('should close dialog and navigate to home when deleted becomes true', (): void => {
    fixture.detectChanges();
    const closeSpy = jest.spyOn(dialogRef, 'close');
    const navigateSpy = jest.spyOn(router, 'navigate');

    detailStore.updateApplicationId('4312');
    component['confirm']();

    const deleteReq = httpMock.expectOne('http://localhost:8097/prezius-application/ui-api/applications/4312');
    expect(deleteReq.request.method).toBe('DELETE');

    deleteReq.flush({});

    expect(detailStore.deleted()).toBe(true);

    TestBed.flushEffects();
    fixture.detectChanges();

    expect(closeSpy).toHaveBeenCalled();
    expect(navigateSpy).toHaveBeenCalledWith(['/']);
  });

  it('should not navigate when deleted is false', (): void => {
    fixture.detectChanges();
    const closeSpy = jest.spyOn(dialogRef, 'close');
    const navigateSpy = jest.spyOn(router, 'navigate');

    expect(detailStore.deleted()).toBe(false);

    TestBed.flushEffects();

    expect(closeSpy).not.toHaveBeenCalled();
    expect(navigateSpy).not.toHaveBeenCalled();
  });
});
