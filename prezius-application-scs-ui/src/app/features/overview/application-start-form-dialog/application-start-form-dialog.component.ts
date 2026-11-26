import { Component, computed, inject, OnInit } from '@angular/core';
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
  QdFormOption,
  QdSpinnerModule,
} from '@quadrel-enterprise-ui/framework';
import { DialogRef } from '@angular/cdk/dialog';
import { TranslateModule } from '@ngx-translate/core';
import {
  ApplicationType,
  BusinessActivityType,
  CreateApplicationRequestDto,
  CreateNewRegistrationApplicationRequestDto,
  CreateRenewalApplicationRequestDto,
  RegistrationDetailType,
} from '../../../modules/openapi';
import { ReactiveFormsModule } from '@angular/forms';
import { OverviewStore } from '../overview-store';
import { CommonModule } from '@angular/common';
import { ApplicationStartFormDialogStore, LoadingStatus } from './application-start-form-dialog-store';

@Component({
  selector: 'app-application-start-form-dialog',
  standalone: true,
  imports: [CommonModule, QdDialogModule, QdFormModule, QdButtonModule, QdSpinnerModule, TranslateModule, ReactiveFormsModule],
  providers: [ApplicationStartFormDialogStore],
  templateUrl: './application-start-form-dialog.component.html',
})
export class ApplicationStartFormDialogComponent implements OnInit {
  protected readonly dialogRef: DialogRef = inject(DialogRef);
  protected readonly overviewStore = inject(OverviewStore);
  protected readonly dialogStore = inject(ApplicationStartFormDialogStore);
  protected readonly LoadingStatus = LoadingStatus;

  protected registrationDetailType!: RegistrationDetailType;
  protected applicationType: ApplicationType = ApplicationType.NewRegistration;
  protected subjectRegistrationId?: string;
  protected form!: QdFormGroup;

  protected readonly businessActivityCheckboxesConfig: QdFormCheckboxesConfiguration = {
    label: { i18n: 'i18n.business.activity.label' },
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
    hint: { i18n: 'i18n.business.activity.other.hint' },
  };

  protected readonly markImageSourceTypeConfig: QdFormRadioButtonsConfiguration = {
    label: { i18n: 'i18n.mark.image.source.label' },
    options: [
      { i18n: 'i18n.mark.image.source.upload', value: 'UPLOAD' },
      { i18n: 'i18n.mark.image.source.existing', value: 'FROM_EXISTING_REGISTRATION' },
    ],
  };

  protected markImageSourceRegistrationConfig = computed<QdFormDropdownConfiguration>(() => {
    const registrations = this.dialogStore.availableRegistrations();
    const options: QdFormOption[] = registrations.map((reg) => ({
      i18n: reg.businessId || reg.id,
      value: reg.id,
    }));
    return {
      label: { i18n: 'i18n.mark.image.source.registration.label' },
      options: options,
    };
  });

  protected status = computed(() => this.dialogStore.status());
  protected isLoading = computed(() => {
    const currentStatus = this.dialogStore.status();
    return currentStatus === LoadingStatus.LOADING || currentStatus === LoadingStatus.INITIAL;
  });
  protected hasError = computed(() => this.dialogStore.status() === LoadingStatus.ERROR);
  protected showMarkImageSourceSection = computed(() => this.dialogStore.showMarkImageSourceSection());

  ngOnInit(): void {
    this.registrationDetailType = this.dialogRef.config.data?.registrationDetailType;
    this.applicationType = this.dialogRef.config.data?.applicationType || ApplicationType.NewRegistration;
    this.subjectRegistrationId = this.dialogRef.config.data?.subjectRegistrationId;
    this.initForm();
    if (this.applicationType === ApplicationType.NewRegistration) {
      this.checkMarkImageSourceAvailability();
    } else {
      this.dialogStore.setReady();
    }
  }

  private initForm(): void {
    this.form = new QdFormGroup({
      businessActivityCheckboxes: new QdFormControl([]),
      businessActivityOther: new QdFormControl(''),
      markImageSourceType: new QdFormControl('UPLOAD'),
      markImageSourceRegistrationId: new QdFormControl({ value: null, disabled: true }),
    });

    this.form.get('businessActivityCheckboxes')?.valueChanges.subscribe(() => {
      this.form.updateValueAndValidity();
    });

    this.form.get('businessActivityOther')?.valueChanges.subscribe(() => {
      this.form.updateValueAndValidity();
    });

    this.form.get('markImageSourceType')?.valueChanges.subscribe((value) => {
      this.onMarkImageSourceTypeChange(value);
    });
  }

  private checkMarkImageSourceAvailability(): void {
    this.dialogStore.loadAvailableRegistrations(this.registrationDetailType);
  }

  protected retryLoadingRegistrations(): void {
    this.checkMarkImageSourceAvailability();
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
    const checkboxes = (this.form.get('businessActivityCheckboxes')?.value || []).filter((v: BusinessActivityType | null) => v != null);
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

  private resolveMarkImageSourceType(isMarkImageSourceNotApplicable: boolean): string | null {
    if (isMarkImageSourceNotApplicable) {
      return null;
    }
    return this.showMarkImageSourceSection() ? this.form.get('markImageSourceType')?.value : 'UPLOAD';
  }

  protected onSubmit(): void {
    if (!this.isFormValid()) {
      return;
    }

    const businessActivityTypes: BusinessActivityType[] = (this.form.get('businessActivityCheckboxes')?.value || []).filter((v: BusinessActivityType | null) => v != null);
    const businessActivity = this.form.get('businessActivityOther')?.value?.trim() || undefined;
    let request: CreateApplicationRequestDto;

    if (this.applicationType === ApplicationType.Renewal) {
      request = {
        applicationType: ApplicationType.Renewal,
        subjectRegistrationId: this.subjectRegistrationId!,
        businessActivity,
        businessActivityTypes,
      } as CreateRenewalApplicationRequestDto;
    } else {
      const isMarkImageSourceNotApplicable = this.registrationDetailType === RegistrationDetailType.PurchaseRegistration;
      const markImageSourceType = this.resolveMarkImageSourceType(isMarkImageSourceNotApplicable);
      const markImageSourceRegistrationId = markImageSourceType === 'FROM_EXISTING_REGISTRATION' ? this.form.get('markImageSourceRegistrationId')?.value : null;

      request = {
        applicationType: ApplicationType.NewRegistration,
        registrationDetailType: this.registrationDetailType,
        businessActivity,
        businessActivityTypes,
        markImageSourceType,
        markImageSourceRegistrationId,
      } as CreateNewRegistrationApplicationRequestDto;
    }

    this.overviewStore.createApplication(request);
  }

  protected onCancel(): void {
    this.dialogRef.close(null);
  }
}
