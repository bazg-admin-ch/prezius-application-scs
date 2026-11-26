import { ComponentFixture, TestBed } from '@angular/core/testing';
import { TranslateModule } from '@ngx-translate/core';
import { NO_ERRORS_SCHEMA, signal, WritableSignal } from '@angular/core';
import { DialogRef } from '@angular/cdk/dialog';
import { FurtherInfoDialogComponent } from './further-info-dialog.component';
import { createFakeDialogRef, fakeDialogService } from '../../../../shared/test/service-mocks';
import { QdDialogService } from '@quadrel-enterprise-ui/framework';
import { DetailStore } from '../../detail-store';
import { ApplicationType, RegistrationDetailType } from '../../../../modules/openapi';

describe('FurtherInfoDialogComponent', (): void => {
  let component: FurtherInfoDialogComponent;
  let fixture: ComponentFixture<FurtherInfoDialogComponent>;

  beforeEach(async (): Promise<void> => {
    await TestBed.configureTestingModule({
      imports: [TranslateModule.forRoot(), FurtherInfoDialogComponent],
      providers: [
        { provide: QdDialogService, useValue: fakeDialogService },
        {
          provide: DetailStore,
          useValue: {
            applicationDetails: signal({
              applicationType: ApplicationType.NewRegistration,
              registrationDetailType: RegistrationDetailType.ResponsibilityMark,
            }),
          },
        },
        {
          provide: DialogRef,
          useValue: createFakeDialogRef(),
        },
      ],
      schemas: [NO_ERRORS_SCHEMA],
    }).compileComponents();
  });

  beforeEach((): void => {
    fixture = TestBed.createComponent(FurtherInfoDialogComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', (): void => {
    expect(component).toBeTruthy();
  });

  it('should use the new text for the new registration detail types', (): void => {
    const detailStore = TestBed.inject(DetailStore) as unknown as {
      applicationDetails: WritableSignal<{
        applicationType: ApplicationType;
        registrationDetailType: RegistrationDetailType;
      }>;
    };
    detailStore.applicationDetails.set({
      applicationType: ApplicationType.NewRegistration,
      registrationDetailType: RegistrationDetailType.MeltersLicence,
    });

    expect(component['isAssayerOrMelters']()).toBe(true);
  });
});
