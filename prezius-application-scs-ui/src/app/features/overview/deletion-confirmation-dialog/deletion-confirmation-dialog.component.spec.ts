import { ComponentFixture, TestBed } from '@angular/core/testing';
import { DeletionConfirmationDialogComponent } from './deletion-confirmation-dialog.component';
import { DialogRef } from '@angular/cdk/dialog';
import { TranslateModule } from '@ngx-translate/core';
import { OverviewStore } from '../overview-store';
import { ApplicationType } from '../../../modules/openapi';
import { createFakeDialogRef } from '../../../shared/test/service-mocks';

describe('DeletionConfirmationDialogComponent', () => {
  let component: DeletionConfirmationDialogComponent;
  let fixture: ComponentFixture<DeletionConfirmationDialogComponent>;
  let mockOverviewStore: any;
  let mockDialogRef: Partial<DialogRef>;

  beforeEach(async () => {
    mockOverviewStore = {
      createApplication: jest.fn(),
      loading: jest.fn().mockReturnValue(false),
    };

    mockDialogRef = createFakeDialogRef({
      subjectRegistrationId: 'test-reg-uuid',
      descriptionParams: { registrationType: 'Verantwortlichkeitsmarke', businessId: '260101-PMAP-00-123456' },
    });

    await TestBed.configureTestingModule({
      imports: [DeletionConfirmationDialogComponent, TranslateModule.forRoot()],
      providers: [
        { provide: DialogRef, useValue: mockDialogRef },
        { provide: OverviewStore, useValue: mockOverviewStore },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(DeletionConfirmationDialogComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('should call createApplication with deletion request on submit', () => {
    component['onSubmit']();

    expect(mockOverviewStore.createApplication).toHaveBeenCalledWith({
      applicationType: ApplicationType.Deletion,
      subjectRegistrationId: 'test-reg-uuid',
    });
  });

  it('should close dialog without creating application on cancel', () => {
    component['onCancel']();

    expect(mockDialogRef.close).toHaveBeenCalledWith(null);
    expect(mockOverviewStore.createApplication).not.toHaveBeenCalled();
  });

  it('should default descriptionParams to empty object when not provided in dialog data', async () => {
    (mockDialogRef as any).config = {
      data: {
        subjectRegistrationId: 'other-uuid',
      },
    };

    const anotherFixture = TestBed.createComponent(DeletionConfirmationDialogComponent);
    const anotherComponent = anotherFixture.componentInstance;
    anotherFixture.detectChanges();
    await anotherFixture.whenStable();

    expect(anotherComponent['descriptionParams']).toEqual({});
  });
});
