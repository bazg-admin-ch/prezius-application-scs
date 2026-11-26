import { ComponentFixture, TestBed } from '@angular/core/testing';
import { TranslateModule } from '@ngx-translate/core';
import { signal } from '@angular/core';
import { DialogRef } from '@angular/cdk/dialog';
import { StoreModule } from '@ngrx/store';
import { ActionsDialogComponent } from './actions-dialog.component';
import { DetailStore } from '../../detail-store';
import { ApplicationStatus, ApplicationType, AuditStatus, RegistrationDetailType, StatusChangeActionItemDto } from '../../../../modules/openapi';
import { AuthorizationService } from '../../../../shared/services/authorization.service';
import { of } from 'rxjs';
import { QdFormRadioButtonsConfiguration } from '@quadrel-enterprise-ui/framework';
import { createFakeDialogRef } from '../../../../shared/test/service-mocks';
import { MarkAttributeResourcesStore } from './mark-attribute-resources-store';

describe('ActionsDialogComponent', (): void => {
  let component: ActionsDialogComponent;
  let fixture: ComponentFixture<ActionsDialogComponent>;
  let dialogRef: DialogRef;
  let detailStore: any;
  let authorizationService: any;

  const mockApplicationDetails = {
    applicationType: ApplicationType.NewRegistration,
    status: ApplicationStatus.Draft,
    auditStatus: AuditStatus.NotNeeded,
    submittedAt: '2025-11-27',
    registrationDetailType: RegistrationDetailType.AssayersMark,
    requiredDocuments: [
      { id: 'doc1', documentType: 'PROOF_OF_IDENTITY' as any, fileNames: ['identity.pdf'] },
      { id: 'doc2', documentType: 'BUSINESS_LICENSE' as any, fileNames: ['license1.pdf', 'license2.pdf'] },
    ],
    businessPartner: {
      id: '123',
      name: 'Test Company',
      email: 'test@example.com',
      phoneNumber: '123456789',
      addressStreet: 'Test Street 1',
      addressCountry: 'CH',
      zipCode: '3000',
      city: 'Bern',
    },
    businessId: '251127-PMAP-00-123456',
  };

  beforeEach(async (): Promise<void> => {
    detailStore = {
      applicationId: signal('application-id'),
      statusChangeActions: signal([]),
      applicationDetails: signal(mockApplicationDetails),
      executeAction: jest.fn(),
    };

    authorizationService = {
      isAuthorizedAsEmployee: jest.fn().mockReturnValue(of(true)),
    };

    const resourcesStoreMock = {
      frames: signal([]),
      descriptors: signal([]),
      optionsLoading: signal(false),
      optionsError: signal(false),
      imageUrl: signal(null),
      imageLoading: signal(false),
      imageError: signal(false),
      imageMissing: signal(false),
      load: jest.fn(),
    };

    await TestBed.configureTestingModule({
      imports: [TranslateModule.forRoot(), ActionsDialogComponent, StoreModule.forRoot({})],
      providers: [
        { provide: DialogRef, useValue: createFakeDialogRef() },
        { provide: DetailStore, useValue: detailStore },
        { provide: AuthorizationService, useValue: authorizationService },
      ],
    })
      .overrideComponent(ActionsDialogComponent, {
        remove: { providers: [MarkAttributeResourcesStore] },
        add: { providers: [{ provide: MarkAttributeResourcesStore, useValue: resourcesStoreMock }] },
      })
      .compileComponents();
  });

  beforeEach((): void => {
    fixture = TestBed.createComponent(ActionsDialogComponent);
    component = fixture.componentInstance;
    dialogRef = TestBed.inject(DialogRef);
  });

  afterEach((): void => {
    fixture.destroy();
  });

  it('should create', (): void => {
    fixture.detectChanges();
    expect(component).toBeTruthy();
  });

  describe('confirm', (): void => {
    it('should call executeAction with Submit action and close dialog', (): void => {
      detailStore.statusChangeActions.set([{ key: StatusChangeActionItemDto.KeyEnum.Submit, enabled: true }]);
      fixture.detectChanges();

      component.form.get('decisionRadioButtons')?.setValue(StatusChangeActionItemDto.KeyEnum.Submit);
      const closeSpy = jest.spyOn(dialogRef, 'close');

      component['confirm']();

      expect(detailStore.executeAction).toHaveBeenCalledWith(StatusChangeActionItemDto.KeyEnum.Submit, [], '', '');
      expect(closeSpy).toHaveBeenCalled();
    });

    it('should call executeAction with RequestRevision action including documents to reupload and reason', (): void => {
      detailStore.statusChangeActions.set([{ key: StatusChangeActionItemDto.KeyEnum.RequestRevision, enabled: true }]);
      fixture.detectChanges();

      component.form.get('decisionRadioButtons')?.setValue(StatusChangeActionItemDto.KeyEnum.RequestRevision);
      const documentsToReupload = [{ documentId: 'doc1', fileNames: ['identity.pdf'] }];
      component.form.get('documentsToReupload')?.setValue(documentsToReupload);
      component.form.get('textArea')?.setValue('Please reupload documents');
      const closeSpy = jest.spyOn(dialogRef, 'close');

      component['confirm']();

      expect(detailStore.executeAction).toHaveBeenCalledWith(
        StatusChangeActionItemDto.KeyEnum.RequestRevision,
        documentsToReupload,
        'Please reupload documents',
        'Please reupload documents',
      );
      expect(closeSpy).toHaveBeenCalled();
    });

    it('should call executeAction with Cancel action and reason', (): void => {
      detailStore.statusChangeActions.set([{ key: StatusChangeActionItemDto.KeyEnum.Cancel, enabled: true }]);
      fixture.detectChanges();

      component.form.get('decisionRadioButtons')?.setValue(StatusChangeActionItemDto.KeyEnum.Cancel);
      component.form.get('textArea')?.setValue('Cancellation reason');
      const closeSpy = jest.spyOn(dialogRef, 'close');

      component['confirm']();

      expect(detailStore.executeAction).toHaveBeenCalledWith(StatusChangeActionItemDto.KeyEnum.Cancel, [], 'Cancellation reason', 'Cancellation reason');
      expect(closeSpy).toHaveBeenCalled();
    });

    it('should call executeAction with empty values when form controls have no values', (): void => {
      detailStore.statusChangeActions.set([{ key: StatusChangeActionItemDto.KeyEnum.Submit, enabled: true }]);
      fixture.detectChanges();

      component.form.get('decisionRadioButtons')?.setValue(StatusChangeActionItemDto.KeyEnum.Submit);

      component['confirm']();

      expect(detailStore.executeAction).toHaveBeenCalledWith(StatusChangeActionItemDto.KeyEnum.Submit, [], '', '');
    });

    it('should group selected table rows by document id when building documentsToReupload', (): void => {
      detailStore.statusChangeActions.set([{ key: StatusChangeActionItemDto.KeyEnum.RequestRevision, enabled: true }]);
      fixture.detectChanges();

      component.form.get('decisionRadioButtons')?.setValue(StatusChangeActionItemDto.KeyEnum.RequestRevision);
      component['onDocumentsTableSelectionChange']([
        { uid: 'doc2::license1.pdf', documentType: 'Business License', fileName: 'license1.pdf', index: 0 },
        { uid: 'doc2::license2.pdf', documentType: 'Business License', fileName: 'license2.pdf', index: 1 },
      ] as any);

      component.form.get('textArea')?.setValue('reason');

      component['confirm']();

      expect(detailStore.executeAction).toHaveBeenCalledWith(
        StatusChangeActionItemDto.KeyEnum.RequestRevision,
        [{ documentId: 'doc2', fileNames: ['license1.pdf', 'license2.pdf'] }],
        'reason',
        'reason',
      );
    });
  });

  describe('radioButtonConfig', (): void => {
    it('should generate radio button options from statusChangeActions', (): void => {
      detailStore.statusChangeActions.set([
        { key: StatusChangeActionItemDto.KeyEnum.Submit, enabled: true },
        { key: StatusChangeActionItemDto.KeyEnum.Cancel, enabled: false },
      ]);
      fixture.detectChanges();

      const config: QdFormRadioButtonsConfiguration = component['radioButtonConfig']();

      expect(config.options).toHaveLength(2);
      if (config.options) {
        expect(config.options[0]).toEqual({
          i18n: 'i18n.actions.dialog.radio-btn.option.SUBMIT',
          value: StatusChangeActionItemDto.KeyEnum.Submit,
          disabled: false,
        });
        expect(config.options[1]).toEqual({
          i18n: 'i18n.actions.dialog.radio-btn.option.CANCEL',
          value: StatusChangeActionItemDto.KeyEnum.Cancel,
          disabled: true,
        });
      }
    });

    it('should disable all radio buttons when all actions are disabled', (): void => {
      detailStore.statusChangeActions.set([
        { key: StatusChangeActionItemDto.KeyEnum.Submit, enabled: false },
        { key: StatusChangeActionItemDto.KeyEnum.Cancel, enabled: false },
      ]);
      fixture.detectChanges();

      const config = component['radioButtonConfig']();

      expect(config.disabled).toBe(true);
      expect(component.form.get('decisionRadioButtons')?.disabled).toBe(true);
    });

    it('should not disable radio buttons when at least one action is enabled', (): void => {
      detailStore.statusChangeActions.set([
        { key: StatusChangeActionItemDto.KeyEnum.Submit, enabled: true },
        { key: StatusChangeActionItemDto.KeyEnum.Cancel, enabled: false },
      ]);
      fixture.detectChanges();

      const config = component['radioButtonConfig']();

      expect(config.disabled).toBe(false);
      expect(component.form.get('decisionRadioButtons')?.enabled).toBe(true);
    });
  });

  describe('documentsTableData', (): void => {
    it('should generate one row per uploaded file across all required documents', (): void => {
      detailStore.statusChangeActions.set([{ key: StatusChangeActionItemDto.KeyEnum.RequestRevision, enabled: true }]);
      fixture.detectChanges();

      component.form.get('decisionRadioButtons')?.setValue(StatusChangeActionItemDto.KeyEnum.RequestRevision);

      const rows = component['documentsTableData']();

      expect(rows).toHaveLength(3);
      expect(rows).toEqual([
        { uid: 'doc1::identity.pdf', documentType: 'i18n.actions.dialog.checkboxes.option.PROOF_OF_IDENTITY', fileName: 'identity.pdf' },
        { uid: 'doc2::license1.pdf', documentType: 'i18n.actions.dialog.checkboxes.option.BUSINESS_LICENSE', fileName: 'license1.pdf' },
        { uid: 'doc2::license2.pdf', documentType: 'i18n.actions.dialog.checkboxes.option.BUSINESS_LICENSE', fileName: 'license2.pdf' },
      ]);
    });
  });

  describe('onDocumentsTableSelectionChange', (): void => {
    it('should group selected rows by document id and update the documentsToReupload form control', (): void => {
      detailStore.statusChangeActions.set([{ key: StatusChangeActionItemDto.KeyEnum.RequestRevision, enabled: true }]);
      fixture.detectChanges();

      component.form.get('decisionRadioButtons')?.setValue(StatusChangeActionItemDto.KeyEnum.RequestRevision);
      component['onDocumentsTableSelectionChange']([
        { uid: 'doc1::identity.pdf', documentType: 'Proof of identity', fileName: 'identity.pdf', index: 0 },
        { uid: 'doc2::license1.pdf', documentType: 'Business License', fileName: 'license1.pdf', index: 1 },
        { uid: 'doc2::license2.pdf', documentType: 'Business License', fileName: 'license2.pdf', index: 2 },
      ] as any);

      expect(component.form.get('documentsToReupload')?.value).toEqual([
        { documentId: 'doc1', fileNames: ['identity.pdf'] },
        { documentId: 'doc2', fileNames: ['license1.pdf', 'license2.pdf'] },
      ]);
    });

    it('should reset documentsToReupload to an empty array when no rows are selected', (): void => {
      detailStore.statusChangeActions.set([{ key: StatusChangeActionItemDto.KeyEnum.RequestRevision, enabled: true }]);
      fixture.detectChanges();

      component.form.get('decisionRadioButtons')?.setValue(StatusChangeActionItemDto.KeyEnum.RequestRevision);
      component['onDocumentsTableSelectionChange']([]);

      expect(component.form.get('documentsToReupload')?.value).toEqual([]);
    });
  });

  describe('textAreaConfig', (): void => {
    it('should have static configuration', (): void => {
      fixture.detectChanges();

      const config = component['textAreaConfig'];

      expect(config.label).toEqual({ i18n: 'i18n.actions.dialog.text-area' });
      expect(config.hint).toEqual({ i18n: 'i18n.actions.dialog.text-area.hint' });
      expect(config.disabled).toBe(false);
    });
  });
  describe('showDocumentsCheckboxes', (): void => {
    it('should return true when RequestRevision is selected', (): void => {
      detailStore.statusChangeActions.set([
        { key: StatusChangeActionItemDto.KeyEnum.Submit, enabled: true },
        { key: StatusChangeActionItemDto.KeyEnum.RequestRevision, enabled: true },
      ]);
      fixture.detectChanges();

      component.form.get('decisionRadioButtons')?.setValue(StatusChangeActionItemDto.KeyEnum.RequestRevision);
      fixture.detectChanges();

      expect(component['showDocumentsCheckboxes']()).toBe(true);
    });

    it('should return false when Submit is selected', (): void => {
      detailStore.statusChangeActions.set([
        { key: StatusChangeActionItemDto.KeyEnum.Submit, enabled: true },
        { key: StatusChangeActionItemDto.KeyEnum.RequestRevision, enabled: true },
      ]);
      fixture.detectChanges();

      component.form.get('decisionRadioButtons')?.setValue(StatusChangeActionItemDto.KeyEnum.Submit);
      fixture.detectChanges();

      expect(component['showDocumentsCheckboxes']()).toBe(false);
    });

    it('should return false when Cancel is selected', (): void => {
      detailStore.statusChangeActions.set([
        { key: StatusChangeActionItemDto.KeyEnum.Cancel, enabled: true },
        { key: StatusChangeActionItemDto.KeyEnum.RequestRevision, enabled: true },
      ]);
      fixture.detectChanges();

      component.form.get('decisionRadioButtons')?.setValue(StatusChangeActionItemDto.KeyEnum.Cancel);
      fixture.detectChanges();

      expect(component['showDocumentsCheckboxes']()).toBe(false);
    });

    it('should return false when no decision is selected', (): void => {
      detailStore.statusChangeActions.set([{ key: StatusChangeActionItemDto.KeyEnum.RequestRevision, enabled: true }]);
      fixture.detectChanges();

      expect(component['showDocumentsCheckboxes']()).toBe(false);
    });
  });

  describe('showTextArea', (): void => {
    it('should return true when RequestRevision action is selected and user is authorized as employee', (): void => {
      detailStore.statusChangeActions.set([{ key: StatusChangeActionItemDto.KeyEnum.RequestRevision, enabled: true }]);
      fixture.detectChanges();

      component.form.get('decisionRadioButtons')?.setValue(StatusChangeActionItemDto.KeyEnum.RequestRevision);

      expect(component['showTextArea']()).toBe(true);
    });

    it('should return true when Cancel action is selected and user is authorized as employee', (): void => {
      detailStore.statusChangeActions.set([{ key: StatusChangeActionItemDto.KeyEnum.Cancel, enabled: true }]);
      fixture.detectChanges();

      component.form.get('decisionRadioButtons')?.setValue(StatusChangeActionItemDto.KeyEnum.Cancel);

      expect(component['showTextArea']()).toBe(true);
    });

    it('should return false when user is not authorized as employee', (): void => {
      authorizationService.isAuthorizedAsEmployee.mockReturnValue(of(false));
      detailStore.statusChangeActions.set([{ key: StatusChangeActionItemDto.KeyEnum.RequestRevision, enabled: true }]);

      // Re-create component to apply new authorization value
      fixture = TestBed.createComponent(ActionsDialogComponent);
      component = fixture.componentInstance;
      fixture.detectChanges();

      expect(component['showTextArea']()).toBe(false);
    });

    it('should return false when neither RequestRevision or Cancel is selected', (): void => {
      detailStore.statusChangeActions.set([{ key: StatusChangeActionItemDto.KeyEnum.Submit, enabled: true }]);
      fixture.detectChanges();

      expect(component['showTextArea']()).toBe(false);
    });
  });

  describe('confirmBtnDisabled', (): void => {
    it('should return true when no decision is selected', (): void => {
      detailStore.statusChangeActions.set([{ key: StatusChangeActionItemDto.KeyEnum.Submit, enabled: true }]);
      fixture.detectChanges();

      // Don't set a value for required decisionRadioButtons
      expect(component['confirmBtnDisabled']()).toBe(true);
    });

    it('should return false when Submit is selected', (): void => {
      detailStore.statusChangeActions.set([{ key: StatusChangeActionItemDto.KeyEnum.Submit, enabled: true }]);
      fixture.detectChanges();

      component.form.get('decisionRadioButtons')?.setValue(StatusChangeActionItemDto.KeyEnum.Submit);
      fixture.detectChanges();

      expect(component.form.status).toBe('VALID');
      expect(component['confirmBtnDisabled']()).toBe(false);
    });

    it('should return true when Cancel is selected without text area value', (): void => {
      detailStore.statusChangeActions.set([{ key: StatusChangeActionItemDto.KeyEnum.Cancel, enabled: true }]);
      fixture.detectChanges();

      component.form.get('decisionRadioButtons')?.setValue(StatusChangeActionItemDto.KeyEnum.Cancel);
      fixture.detectChanges();

      expect(component.form.get('textArea')?.value).toBe('');
      expect(component.form.get('textArea')?.hasError('required')).toBe(true);
      expect(component.form.status).toBe('INVALID');
      expect(component['confirmBtnDisabled']()).toBe(true);
    });

    it('should return false when Cancel is selected with valid text area value', (): void => {
      detailStore.statusChangeActions.set([{ key: StatusChangeActionItemDto.KeyEnum.Cancel, enabled: true }]);
      fixture.detectChanges();

      component.form.get('decisionRadioButtons')?.setValue(StatusChangeActionItemDto.KeyEnum.Cancel);
      fixture.detectChanges();

      component.form.get('textArea')?.setValue('Cancellation reason');
      fixture.detectChanges();

      expect(component.form.status).toBe('VALID');
      expect(component['confirmBtnDisabled']()).toBe(false);
    });

    it('should return true when RequestRevision is selected without text area value and requiredDocuments', (): void => {
      detailStore.statusChangeActions.set([{ key: StatusChangeActionItemDto.KeyEnum.RequestRevision, enabled: true }]);
      fixture.detectChanges();

      component.form.get('decisionRadioButtons')?.setValue(StatusChangeActionItemDto.KeyEnum.RequestRevision);
      fixture.detectChanges();

      expect(component.form.get('textArea')?.value).toBe('');
      expect(component.form.get('textArea')?.hasError('required')).toBe(true);
      expect(component.form.get('documentsToReupload')?.value).toEqual([]);
      expect(component.form.get('documentsToReupload')?.hasError('required')).toBe(true);
      expect(component.form.status).toBe('INVALID');
      expect(component['confirmBtnDisabled']()).toBe(true);
    });

    it('should return false when RequestRevision is selected with valid text area value and one requiredDocument', (): void => {
      detailStore.statusChangeActions.set([{ key: StatusChangeActionItemDto.KeyEnum.RequestRevision, enabled: true }]);
      fixture.detectChanges();

      component.form.get('decisionRadioButtons')?.setValue(StatusChangeActionItemDto.KeyEnum.RequestRevision);
      fixture.detectChanges();

      component.form.get('textArea')?.setValue('Reason for revision');
      component.form.get('documentsToReupload')?.setValue([{ documentId: 'doc1', fileNames: ['identity.pdf'] }]);
      fixture.detectChanges();

      expect(component.form.status).toBe('VALID');
      expect(component['confirmBtnDisabled']()).toBe(false);
    });

    it('should dynamically add required validator when Cancel is selected', (): void => {
      detailStore.statusChangeActions.set([
        { key: StatusChangeActionItemDto.KeyEnum.Submit, enabled: true },
        { key: StatusChangeActionItemDto.KeyEnum.Cancel, enabled: true },
      ]);
      fixture.detectChanges();

      // Initially select Submit - no validator on textArea
      component.form.get('decisionRadioButtons')?.setValue(StatusChangeActionItemDto.KeyEnum.Submit);
      fixture.detectChanges();

      expect(component.form.get('textArea')?.hasError('required')).toBe(false);
      expect(component.form.status).toBe('VALID');

      // Switch to Cancel - validator should be added
      component.form.get('decisionRadioButtons')?.setValue(StatusChangeActionItemDto.KeyEnum.Cancel);
      fixture.detectChanges();

      expect(component.form.get('textArea')?.hasError('required')).toBe(true);
      expect(component.form.status).toBe('INVALID');
    });

    it('should dynamically remove required validator when switching from Cancel to Submit', (): void => {
      detailStore.statusChangeActions.set([
        { key: StatusChangeActionItemDto.KeyEnum.RequestRevision, enabled: true },
        { key: StatusChangeActionItemDto.KeyEnum.Submit, enabled: true },
        { key: StatusChangeActionItemDto.KeyEnum.Cancel, enabled: true },
      ]);
      fixture.detectChanges();

      // Select RequestRevision first - validator added
      component.form.get('decisionRadioButtons')?.setValue(StatusChangeActionItemDto.KeyEnum.RequestRevision);
      fixture.detectChanges();

      expect(component.form.get('textArea')?.hasError('required')).toBe(true);
      expect(component.form.get('documentsToReupload')?.hasError('required')).toBe(true);
      expect(component.form.status).toBe('INVALID');

      // Select Cancel first - validator added
      component.form.get('decisionRadioButtons')?.setValue(StatusChangeActionItemDto.KeyEnum.Cancel);
      fixture.detectChanges();

      expect(component.form.get('textArea')?.hasError('required')).toBe(true);
      expect(component.form.get('documentsToReupload')?.hasError('required')).toBe(false);
      expect(component.form.status).toBe('INVALID');

      // Switch to Submit - validator should be removed
      component.form.get('decisionRadioButtons')?.setValue(StatusChangeActionItemDto.KeyEnum.Submit);
      fixture.detectChanges();

      expect(component.form.get('textArea')?.hasError('required')).toBe(false);
      expect(component.form.get('documentsToReupload')?.hasError('required')).toBe(false);
      expect(component.form.status).toBe('VALID');
    });
  });

  describe('authorizedAsEmployee', (): void => {
    it('should return true when user is authorized as employee', (): void => {
      fixture.detectChanges();

      expect(component['authorizedAsEmployee']()).toBe(true);
    });

    it('should return false when user is not authorized as employee', (): void => {
      authorizationService.isAuthorizedAsEmployee.mockReturnValue(of(false));

      fixture = TestBed.createComponent(ActionsDialogComponent);
      component = fixture.componentInstance;
      fixture.detectChanges();

      expect(component['authorizedAsEmployee']()).toBe(false);
    });
  });

  describe('documentsToReupload form control', (): void => {
    it('should default to an empty array', (): void => {
      fixture.detectChanges();

      expect(component.form.get('documentsToReupload')?.value).toEqual([]);
    });

    it('should hold the value set by onDocumentsTableSelectionChange', (): void => {
      fixture.detectChanges();

      const documentsToReupload = [{ documentId: 'documentId1', fileNames: ['file1.pdf'] }];
      component.form.get('documentsToReupload')?.setValue(documentsToReupload);

      expect(component.form.get('documentsToReupload')?.value).toEqual(documentsToReupload);
    });
  });
});
