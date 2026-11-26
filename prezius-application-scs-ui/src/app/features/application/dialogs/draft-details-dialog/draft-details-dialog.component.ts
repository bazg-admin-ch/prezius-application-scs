import { Component, computed, effect, inject, OnInit } from '@angular/core';
import {
  QdButtonModule,
  QdDialogModule,
  QdFormModule,
  QdFormControl,
  QdFormGroup,
  QdValidators,
  QdFormCheckboxesConfiguration,
  QdFormInputConfiguration,
  QdFormRadioButtonsConfiguration,
  QdFormDropdownConfiguration,
  QdSpinnerModule,
  QdTextSectionModule,
  QdFormOption,
} from '@quadrel-enterprise-ui/framework';
import { DialogRef } from '@angular/cdk/dialog';
import { TranslateModule } from '@ngx-translate/core';
import { BusinessActivityType, MarkImageSource, RegistrationDetailType, UpdateApplicationDraftDetailsRequest } from '../../../../modules/openapi';
import { ReactiveFormsModule } from '@angular/forms';
import { DetailStore } from '../../detail-store';
import { DraftDetailsStore, LoadingStatus } from './draft-details-store';

@Component({
  selector: 'app-draft-details-dialog',
  standalone: true,
  imports: [QdDialogModule, QdFormModule, QdButtonModule, QdSpinnerModule, QdTextSectionModule, TranslateModule, ReactiveFormsModule],
  templateUrl: './draft-details-dialog.component.html',
  providers: [DraftDetailsStore],
})
export class DraftDetailsDialogComponent implements OnInit {
  protected readonly detailStore = inject(DetailStore);
  protected readonly draftDetailsStore = inject(DraftDetailsStore);
  protected readonly dialogRef: DialogRef = inject(DialogRef);
  protected readonly LoadingStatus = LoadingStatus;

  protected form!: QdFormGroup;
  protected businessActivityValues: BusinessActivityType[] = [];

  protected readonly businessActivityCheckboxesConfig: QdFormCheckboxesConfiguration = {
    label: { i18n: 'i18n.business.activity.label' },
    viewonly: false,
    hint: { i18n: 'i18n.business.activity.hint' },
    options: [
      { i18n: 'i18n.business.activity.factory', value: 'FACTORY' },
      { i18n: 'i18n.business.activity.workshop', value: 'WORKSHOP' },
      { i18n: 'i18n.business.activity.wholesale', value: 'WHOLESALE' },
      { i18n: 'i18n.business.activity.retail', value: 'RETAIL' },
    ],
  };

  protected readonly businessActivityOtherConfig: QdFormInputConfiguration = {
    label: { i18n: 'i18n.business.activity.other.label' },
    viewonly: false,
    hint: { i18n: 'i18n.business.activity.other.hint' },
  };

  protected readonly markImageSourceTypeConfig: QdFormRadioButtonsConfiguration = {
    label: { i18n: 'i18n.mark.image.source.label' },
    viewonly: false,
    options: [
      { i18n: 'i18n.mark.image.source.upload', value: 'UPLOAD' },
      { i18n: 'i18n.mark.image.source.existing', value: 'FROM_EXISTING_REGISTRATION' },
    ],
  };

  protected readonly markImageSourceRegistrationConfig = computed<QdFormDropdownConfiguration>(() => {
    const registrations = this.draftDetailsStore.availableRegistrations();
    const options: QdFormOption[] = registrations.map((reg) => ({
      i18n: reg.businessId || reg.id,
      value: reg.id,
    }));
    return {
      label: { i18n: 'i18n.mark.image.source.registration.label' },
      viewonly: false,
      options,
    };
  });

  protected readonly status = computed(() => this.draftDetailsStore.loadingStatus());
  protected readonly isLoading = computed(
    () =>
      this.draftDetailsStore.updateDraftDetailsStatus() === 'loading' ||
      this.draftDetailsStore.loadingStatus() === LoadingStatus.INITIAL ||
      this.draftDetailsStore.loadingStatus() === LoadingStatus.LOADING,
  );
  protected readonly hasError = computed(() => this.draftDetailsStore.updateDraftDetailsStatus() === 'error');

  protected readonly showMarkImageSourceSection = computed(() => {
    const type = this.detailStore.applicationDetails().registrationDetailType;
    return type === RegistrationDetailType.IndividualMeltersLicence || type === RegistrationDetailType.IndividualMeltersMark;
  });

  constructor() {
    effect(() => {
      if (this.draftDetailsStore.updateDraftDetailsStatus() === 'success') {
        this.dialogRef.close();
      }
    });
  }

  ngOnInit(): void {
    this.draftDetailsStore.resetUpdateDraftDetailsStatus();
    const details = this.detailStore.applicationDetails();

    this.businessActivityValues = details.businessActivityTypes ?? [];

    this.form = new QdFormGroup({
      businessActivityOther: new QdFormControl(details.businessActivity ?? ''),
      markImageSourceType: new QdFormControl(details.markImageSource ?? MarkImageSource.Upload),
      markImageSourceRegistrationId: new QdFormControl({ value: details.markImageSourceRegistrationId ?? null, disabled: true }),
    });

    this.form.get('businessActivityOther')?.valueChanges.subscribe(() => {
      this.form.updateValueAndValidity();
    });

    this.form.get('markImageSourceType')?.valueChanges.subscribe((value) => {
      this.onMarkImageSourceTypeChange(value);
    });

    if (this.showMarkImageSourceSection()) {
      this.draftDetailsStore.loadAvailableRegistrations(details.registrationDetailType);
      if (details.markImageSource === MarkImageSource.FromExistingRegistration) {
        this.onMarkImageSourceTypeChange('FROM_EXISTING_REGISTRATION');
      }
    } else {
      this.draftDetailsStore.setReady();
    }
  }

  private onMarkImageSourceTypeChange(type: string): void {
    const registrationIdControl = this.form.get('markImageSourceRegistrationId');
    if (type === 'FROM_EXISTING_REGISTRATION') {
      registrationIdControl?.enable();
      registrationIdControl?.setValidators([QdValidators.required()]);
    } else {
      registrationIdControl?.disable();
      registrationIdControl?.setValue(null);
      registrationIdControl?.clearValidators();
    }
    registrationIdControl?.updateValueAndValidity();
  }

  protected isFormValid(): boolean {
    const checkboxes = this.businessActivityValues.filter((v) => v != null);
    const other = this.form.get('businessActivityOther')?.value?.trim();
    const hasBusinessActivity = checkboxes.length > 0 || (other && other.length > 0);

    if (!hasBusinessActivity) {
      return false;
    }

    const markImageSourceType = this.form.get('markImageSourceType')?.value;
    if (this.showMarkImageSourceSection() && markImageSourceType === 'FROM_EXISTING_REGISTRATION') {
      const registrationId = this.form.get('markImageSourceRegistrationId')?.value;
      return !!registrationId;
    }

    return true;
  }

  protected retryLoadingRegistrations(): void {
    this.draftDetailsStore.loadAvailableRegistrations(this.detailStore.applicationDetails().registrationDetailType);
  }

  protected onSubmit(): void {
    if (!this.isFormValid() || this.isLoading()) {
      return;
    }

    const markImageSourceType = this.showMarkImageSourceSection()
      ? this.form.get('markImageSourceType')?.value
      : ((this.detailStore.applicationDetails().markImageSource as UpdateApplicationDraftDetailsRequest.MarkImageSourceTypeEnum) ?? undefined);

    const markImageSourceRegistrationId = markImageSourceType === 'FROM_EXISTING_REGISTRATION' ? this.form.get('markImageSourceRegistrationId')?.value : null;

    const businessActivityTypes: BusinessActivityType[] = this.businessActivityValues.filter((v): v is BusinessActivityType => v != null);
    const businessActivity = this.form.get('businessActivityOther')?.value?.trim() || undefined;

    const request: UpdateApplicationDraftDetailsRequest = {
      businessActivity,
      businessActivityTypes,
      markImageSourceType,
      markImageSourceRegistrationId,
    };
    this.draftDetailsStore.updateDraftDetails(request);
  }

  protected onCancel(): void {
    this.dialogRef.close();
  }
}
