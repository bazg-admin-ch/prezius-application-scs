import { ComponentFixture, TestBed } from '@angular/core/testing';

import { RequireUserInfoDialogComponent } from './require-user-info-dialog.component';
import { QdDialogService } from '@quadrel-enterprise-ui/framework';
import { TranslateModule, TranslateService } from '@ngx-translate/core';
import { NO_ERRORS_SCHEMA } from '@angular/core';
import { createFakeDialogRef, fakeDialogService } from '../../../shared/test/service-mocks';
import { DialogRef } from '@angular/cdk/dialog';
import { UserInputOptionApplicationStartDto, UserInputOptionInfoDto, UserInputOptionQuestionDto } from '../../../modules/openapi';

describe('AdditionalInfoDialogComponent', (): void => {
  let component: RequireUserInfoDialogComponent;
  let fixture: ComponentFixture<RequireUserInfoDialogComponent>;
  let dialogService: QdDialogService;
  let translateService: TranslateService;
  let dialogRef: DialogRef<any>;

  beforeEach(async (): Promise<void> => {
    await TestBed.configureTestingModule({
      imports: [TranslateModule.forRoot(), RequireUserInfoDialogComponent],
      providers: [
        { provide: QdDialogService, useValue: fakeDialogService },
        { provide: DialogRef, useValue: createFakeDialogRef({ blocker: { questionKey: 'why ?', yes: {}, no: {} } }) },
      ],
      schemas: [NO_ERRORS_SCHEMA],
    }).compileComponents();
  });

  beforeEach((): void => {
    translateService = TestBed.inject(TranslateService);
    translateService.use('de');
    fixture = TestBed.createComponent(RequireUserInfoDialogComponent);
    component = fixture.componentInstance;
    dialogService = TestBed.inject(QdDialogService);
    dialogRef = TestBed.inject(DialogRef);
    fixture.detectChanges();
  });

  it('should create', (): void => {
    expect(component).toBeTruthy();
  });
  describe('confirm()', () => {
    it('should close dialog with option if type is APPLICATION_START', () => {
      const option: UserInputOptionApplicationStartDto = { type: 'APPLICATION_START', registrationDetailType: 'MELTERS_LICENCE' };
      component.confirm(option);
      expect(dialogRef.close).toHaveBeenCalledWith(option);
    });
  });

  describe('close()', () => {
    it('should close dialog with null if no option provided', () => {
      component.close();
      expect(dialogRef.close).toHaveBeenCalledWith(null);
    });

    it('should close dialog with option if type is APPLICATION_START', () => {
      const option: UserInputOptionApplicationStartDto = { type: 'APPLICATION_START', registrationDetailType: 'MELTERS_LICENCE' };
      component.close(option);
      expect(dialogRef.close).toHaveBeenCalledWith(option);
    });

    it('should set blockerQuestion if type is QUESTION', () => {
      const option: UserInputOptionQuestionDto = { type: 'QUESTION', questionKey: 'Some question' };
      component.close(option);
      expect(component['blockerQuestion']).toEqual(option);
      expect(component['blockerInfo']).toBeUndefined();
      expect(dialogRef.close).not.toHaveBeenCalled();
    });

    it('should set blockerInfo if type is INFO', () => {
      const option: UserInputOptionInfoDto = { type: 'INFO', infoKey: 'Some info' };
      component.close(option);
      expect(component['blockerInfo']).toEqual(option);
      expect(component['blockerQuestion']).toBeUndefined();
      expect(dialogRef.close).not.toHaveBeenCalled();
    });
  });
});
