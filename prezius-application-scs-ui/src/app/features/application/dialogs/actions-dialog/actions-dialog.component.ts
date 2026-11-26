import { Component, computed, effect, inject, Signal, signal, untracked, WritableSignal } from '@angular/core';
import {
  QdButtonModule,
  QdDialogModule,
  QdFormControl,
  QdFormGroup,
  QdFormModule,
  QdFormRadioButtonsConfiguration,
  QdFormTextAreaConfiguration,
  QdTableConfig,
  QdTableData,
  QdTableModule,
  QdValidators,
  QdFormOption,
  QdTableSelectedRows,
  QdFilterModule,
  QdFilterConfigData,
  QdFilterPostBodyData,
  QdFormInputConfiguration,
  QdSpinnerModule,
  QdGridModule,
  QdColumnDirective,
  QdSectionModule,
  QdSectionConfig,
  QdImageModule,
} from '@quadrel-enterprise-ui/framework';
import { DetailStore } from '../../detail-store';
import { DialogRef } from '@angular/cdk/dialog';
import { FormControl, ReactiveFormsModule } from '@angular/forms';
import { RejectedDocumentDto, StatusChangeActionItemDto, TranslatedItemDto } from '../../../../modules/openapi';
import { toSignal } from '@angular/core/rxjs-interop';
import { map, startWith } from 'rxjs';
import { TranslateModule, TranslateService } from '@ngx-translate/core';
import { AuthorizationService } from '../../../../shared/services/authorization.service';
import KeyEnum = StatusChangeActionItemDto.KeyEnum;
import { approvalMarkAttributes, isMarkAttributeApprovalEligible } from './approval-mark-attributes';
import { MarkAttributeResourcesStore } from './mark-attribute-resources-store';

type DocumentsTableColumn = 'documentType' | 'fileName';

@Component({
  selector: 'app-actions-dialog',
  standalone: true,
  imports: [
    QdDialogModule,
    QdFormModule,
    ReactiveFormsModule,
    QdButtonModule,
    QdTableModule,
    TranslateModule,
    QdFilterModule,
    QdSpinnerModule,
    QdGridModule,
    QdColumnDirective,
    QdSectionModule,
    QdImageModule,
  ],
  providers: [MarkAttributeResourcesStore],
  templateUrl: './actions-dialog.component.html',
})
export class ActionsDialogComponent {
  private readonly detailStore = inject(DetailStore);
  private readonly dialogRef = inject(DialogRef);
  private readonly authorizationService: AuthorizationService = inject(AuthorizationService);
  private readonly translateService: TranslateService = inject(TranslateService);
  protected readonly markAttributeResources = inject(MarkAttributeResourcesStore);
  form: QdFormGroup = new QdFormGroup({
    decisionRadioButtons: new QdFormControl(null, QdValidators.required()),
    documentsToReupload: new QdFormControl<RejectedDocumentDto[]>([]),
    textArea: new QdFormControl(''),
    charactersCombination: new QdFormControl(''),
    numbersCombination: new QdFormControl(''),
    markDescriptorIds: new QdFormControl<string[]>([]),
    markFrameIds: new QdFormControl<string[]>([]),
  });

  protected readonly charactersConfig: QdFormInputConfiguration = { label: { i18n: 'i18n.markAttributes.characters' } };
  protected readonly numbersConfig: QdFormInputConfiguration = { label: { i18n: 'i18n.markAttributes.numbers' } };
  protected readonly attributesSectionConfig: QdSectionConfig = { title: { i18n: 'i18n.markAttributes.title' } };
  protected readonly imageSectionConfig: QdSectionConfig = { title: { i18n: 'i18n.markAttributes.image' } };
  private readonly language = toSignal(this.translateService.onLangChange.pipe(map((event) => event.lang)), {
    initialValue: this.translateService.currentLang || this.translateService.defaultLang || 'de',
  });
  private readonly selectedFrames = toSignal(this.form.get('markFrameIds')!.valueChanges, { initialValue: [] as string[] });
  private readonly selectedDescriptors = toSignal(this.form.get('markDescriptorIds')!.valueChanges, { initialValue: [] as string[] });
  protected readonly frameConfig = computed(() => this.optionsConfig('markFrameIds', 'i18n.markAttributes.frames', this.markAttributeResources.frames(), this.selectedFrames()));
  protected readonly descriptorConfig = computed(() =>
    this.optionsConfig('markDescriptorIds', 'i18n.markAttributes.descriptors', this.markAttributeResources.descriptors(), this.selectedDescriptors()),
  );
  protected readonly showMarkAttributes = computed(
    () =>
      this.authorizedAsEmployee() &&
      this.selectedDecisionRadioButton() === KeyEnum.Approve &&
      this.detailStore.statusChangeActions().some((action) => action.key === KeyEnum.Approve && action.enabled) &&
      isMarkAttributeApprovalEligible(this.detailStore.applicationDetails()),
  );

  protected readonly authorizedAsEmployee: Signal<boolean> = toSignal(this.authorizationService.isAuthorizedAsEmployee(), { initialValue: false });

  protected readonly showDocumentsCheckboxes: Signal<boolean> = computed(() => this.selectedDecisionRadioButton() === StatusChangeActionItemDto.KeyEnum.RequestRevision);

  protected readonly showTextArea: Signal<boolean> = computed(() => {
    const selectedAllowedRadioBtn: boolean = [StatusChangeActionItemDto.KeyEnum.RequestRevision, StatusChangeActionItemDto.KeyEnum.Cancel].includes(
      this.selectedDecisionRadioButton(),
    );
    return selectedAllowedRadioBtn && this.authorizedAsEmployee();
  });

  protected readonly radioButtonConfig: WritableSignal<QdFormRadioButtonsConfiguration> = signal({
    label: { i18n: 'i18n.actions.dialog.radio-btn.label' },
    options: [],
    disabled: false,
  });

  protected readonly textAreaConfig: QdFormTextAreaConfiguration = {
    label: { i18n: 'i18n.actions.dialog.text-area' },
    hint: { i18n: 'i18n.actions.dialog.text-area.hint' },
    disabled: false,
  };

  constructor() {
    effect(() => {
      const validators = this.showMarkAttributes() ? [QdValidators.maxLength(255)] : [];
      for (const name of ['charactersCombination', 'numbersCombination']) {
        const control = this.form.get(name)!;
        control.setValidators(validators);
        control.updateValueAndValidity();
      }
    });
    let previousApplicationId: string | null = null;
    effect(() => {
      const applicationId = this.detailStore.applicationId();
      const visible = this.showMarkAttributes();
      // Track only the application ID and visibility. load() also reads imageUrl;
      // tracking that internal read could trigger another reset/reload when the image changes.
      untracked(() => {
        if (previousApplicationId !== applicationId) {
          this.form.patchValue({ charactersCombination: '', numbersCombination: '', markFrameIds: [], markDescriptorIds: [] });
          previousApplicationId = applicationId;
        }
        this.markAttributeResources.load(visible ? applicationId : null);
      });
    });
    // Dynamically populate radio button options based on available actions
    effect(
      () => {
        const options: QdFormOption[] = [];
        const allDisabled: boolean = this.detailStore.statusChangeActions().every((action) => !action.enabled);
        this.detailStore.statusChangeActions().forEach((action) => {
          options.push({
            i18n: `i18n.actions.dialog.radio-btn.option.${action.key}`,
            value: action.key,
            disabled: !action.enabled,
          });
        });

        if (allDisabled) {
          this.form.get('decisionRadioButtons')?.disable();
        } else {
          this.form.get('decisionRadioButtons')?.enable();
        }

        this.radioButtonConfig.set({
          label: { i18n: 'i18n.actions.dialog.radio-btn.label' },
          options: options,
          disabled: allDisabled,
        });
      },
      { allowSignalWrites: true },
    );

    // Dynamically add/remove validators based on selected decision
    effect(() => {
      const selectedDecision = this.selectedDecisionRadioButton();
      const textAreaControl = this.form.get('textArea');
      const documentsToReuploadControl = this.form.get('documentsToReupload');

      textAreaControl?.clearValidators();
      documentsToReuploadControl?.clearValidators();
      if (selectedDecision === KeyEnum.RequestRevision) {
        textAreaControl?.setValidators(QdValidators.required());
        documentsToReuploadControl?.setValidators([QdValidators.required(), QdValidators.minLength(1)]);
      } else if (selectedDecision === StatusChangeActionItemDto.KeyEnum.Cancel) {
        textAreaControl?.setValidators(QdValidators.required());
      }

      textAreaControl?.updateValueAndValidity();
      documentsToReuploadControl?.updateValueAndValidity();
    });
  }

  private readonly selectedDecisionRadioButton = toSignal(
    (this.form.get('decisionRadioButtons') as FormControl).valueChanges.pipe(startWith(this.form.get('decisionRadioButtons')!.value)),
  );

  private readonly formStatus = toSignal(this.form.statusChanges.pipe(startWith(this.form.status)));

  protected confirm(): void {
    const selectedDecision: StatusChangeActionItemDto.KeyEnum = this.selectedDecisionRadioButton();
    const documentsToReupload: RejectedDocumentDto[] = this.form.get('documentsToReupload')?.value || [];
    const reason: string = this.form.get('textArea')?.value || '';
    const attributes = this.showMarkAttributes()
      ? approvalMarkAttributes(this.detailStore.applicationDetails(), selectedDecision, {
          charactersCombination: this.form.get('charactersCombination')?.value || '',
          numbersCombination: this.form.get('numbersCombination')?.value || '',
          markFrameIds: this.form.get('markFrameIds')?.value || [],
          markDescriptorIds: this.form.get('markDescriptorIds')?.value || [],
        })
      : undefined;
    if (attributes) {
      this.detailStore.executeAction(selectedDecision, documentsToReupload, reason, reason, attributes);
    } else {
      this.detailStore.executeAction(selectedDecision, documentsToReupload, reason, reason);
    }
    this.close();
  }

  protected close(): void {
    this.dialogRef.close();
  }

  protected retryMarkAttributes(): void {
    this.markAttributeResources.load(this.showMarkAttributes() ? this.detailStore.applicationId() : null);
  }

  protected updateMarkSelection(category: 'markFrameIds' | 'markDescriptorIds', selection: QdFilterPostBodyData): void {
    const ids = selection.categories.find((entry) => entry.category === category)?.items ?? [];
    const control = this.form.get(category)!;
    const current: string[] = control.value || [];
    if (ids.length !== current.length || ids.some((id, index) => id !== current[index])) control.setValue(ids);
  }

  private optionsConfig(category: string, label: string, options: TranslatedItemDto[], selected: string[]): QdFilterConfigData {
    const language = this.language();
    const key = language === 'fr' || language === 'it' || language === 'en' ? language : 'de';
    return {
      isInstantFiltering: true,
      connectWithRouter: false,
      categories: [
        {
          category,
          type: 'multiSelect',
          i18n: label,
          filter: true,
          items: options.map((option) => ({ item: option.id, i18n: option[key], active: (selected || []).includes(option.id) })),
        },
      ],
    };
  }

  protected readonly documentsTableConfig: QdTableConfig<DocumentsTableColumn> = {
    columns: [
      { column: 'documentType', type: 'text' },
      { column: 'fileName', type: 'text' },
    ],
    selection: {
      type: 'multiSelect',
    },
    i18ns: 'i18n.actions.dialog.table',
  };

  protected readonly documentsTableData = computed((): QdTableData<DocumentsTableColumn> => {
    const rows: QdTableData<DocumentsTableColumn> = [];
    this.detailStore.applicationDetails().requiredDocuments?.forEach((document) => {
      (document.fileNames ?? []).forEach((fileName) => {
        rows.push({
          uid: `${document.id}::${fileName}`,
          documentType: this.translateService.instant(`i18n.actions.dialog.checkboxes.option.${document.documentType}`),
          fileName,
        });
      });
    });

    return rows;
  });

  protected onDocumentsTableSelectionChange(selectedRows: QdTableSelectedRows<DocumentsTableColumn>): void {
    const fileNamesByDocumentId = new Map<string, string[]>();
    selectedRows.forEach((row) => {
      const uid = String(row.uid);
      const [documentId, fileName] = uid.split('::');
      const fileNames = fileNamesByDocumentId.get(documentId) ?? [];
      fileNames.push(fileName);
      fileNamesByDocumentId.set(documentId, fileNames);
    });

    const documentsToReupload: RejectedDocumentDto[] = Array.from(fileNamesByDocumentId.entries()).map(([documentId, fileNames]) => ({
      documentId,
      fileNames,
    }));

    this.form.get('documentsToReupload')?.setValue(documentsToReupload);
  }

  protected confirmBtnDisabled: Signal<boolean> = computed(() => {
    return this.formStatus() !== 'VALID';
  });
}
