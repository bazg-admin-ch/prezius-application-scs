import { Component, computed, inject, Signal } from '@angular/core';
import {
  QD_PAGE_OBJECT_RESOLVER_TOKEN,
  QdButtonModule,
  QdDialogConfig,
  QdDialogModule,
  QdDialogService,
  QdDialogSize,
  QdFormInputConfiguration,
  QdFormModule,
  QdIconModule,
  QdContactCardModule,
  QdContactData,
  QdGridModule,
  QdListModule,
  QdPageConfigCustom,
  QdPageConfigInspect,
  QdPageHeaderFacetConfig,
  QdPageInfoBannerConfig,
  QdPageModule,
  QdSectionConfig,
  QdSectionModule,
  QdSpinnerModule,
  QdTableConfig,
  QdTableData,
  QdTableModule,
  QdMenuButtonConfig,
} from '@quadrel-enterprise-ui/framework';
import { TranslateModule, TranslateService } from '@ngx-translate/core';
import { toSignal, toObservable } from '@angular/core/rxjs-interop';
import { combineLatest, map, merge, startWith } from 'rxjs';
import { AuthorizationService } from '../../shared/services/authorization.service';
import {
  ApplicationDetailsDto,
  ApplicationStatus,
  ApplicationType,
  BusinessActivityType,
  MarkImageSource,
  OtherActionItemDto,
  ProgressStepDto,
  RegistrationDetailType,
  StatusChangeActionItemDto,
  ViolatedReasonType,
} from '../../modules/openapi';
import { ApplicationDetailsResolver } from './resolver/application-details-resolver';
import { DetailStore } from './detail-store';
import { ProgressBannerConfigService } from './services/progress-banner-config-service';
import { DeleteConfirmationDialogComponent } from './dialogs/delete-confirmation-dialog/delete-confirmation-dialog.component';
import { ActionsDialogComponent } from './dialogs/actions-dialog/actions-dialog.component';
import { isMarkAttributeApprovalEligible } from './dialogs/actions-dialog/approval-mark-attributes';
import { DraftDetailsDialogComponent } from './dialogs/draft-details-dialog/draft-details-dialog.component';
import { InfoBanner, InfoBannerContent } from './dialogs/info-banner/info-banner';
import { buildRegistrationDeeplink, getI18nRegistrationTypeKey } from '../../shared/utils/registration-type-mapping';
import { buildInputUiRedirectUrl } from '../../shared/utils/input-ui-redirect';

type columns = 'status' | 'action' | 'details' | 'changedAt';

@Component({
  selector: 'app-application-detail',
  templateUrl: './application-detail.html',
  providers: [
    QdDialogService,
    AuthorizationService,
    {
      provide: QD_PAGE_OBJECT_RESOLVER_TOKEN,
      useClass: ApplicationDetailsResolver,
    },
  ],
  standalone: true,
  styleUrls: ['./application-detail.scss'],
  imports: [
    QdButtonModule,
    TranslateModule,
    QdSectionModule,
    QdPageModule,
    QdContactCardModule,
    QdGridModule,
    QdListModule,
    QdSpinnerModule,
    QdDialogModule,
    QdTableModule,
    QdIconModule,
    QdFormModule,
    InfoBanner,
  ],
})
export class ApplicationDetailComponent {
  private readonly translateService: TranslateService = inject(TranslateService);
  private readonly dialogService: QdDialogService = inject(QdDialogService);
  private readonly progressBannerConfigService: ProgressBannerConfigService = inject(ProgressBannerConfigService);
  private readonly authorizationService: AuthorizationService = inject(AuthorizationService);
  protected readonly detailStore = inject(DetailStore);

  /**
   * MA EMK employees keep the existing "Aktionen" dropdown and document-section layout unchanged.
   * GP (business partner) users get the redesigned action buttons and floating primary action.
   */
  protected readonly isEmkUser: Signal<boolean> = toSignal(this.authorizationService.isAuthorizedAsEmployee(), { initialValue: false });
  private readonly translatedTitle: Signal<string> = toSignal(this.translateService.stream('i18n.detail.page.title'), {
    initialValue: this.translateService.instant('i18n.detail.page.title'),
  });
  protected pageConfig = computed<QdPageConfigCustom<ApplicationDetailsDto> | QdPageConfigInspect<ApplicationDetailsDto>>(() => {
    const baseConfig = this.createBasePageConfig();
    if (this.isEmkUser()) {
      return { ...baseConfig, pageType: 'custom', pageTypeConfig: { customActions: this.generateCustomActions() } };
    }
    return {
      ...baseConfig,
      pageType: 'inspect',
      pageTypeConfig: {
        hideEdit: true,
        cancel: { handler: (): void => undefined },
        customActions: this.showDocumentSection() ? [{ label: { i18n: 'i18n.detail.sections.document.btn.manage' }, handler: (): void => this.redirectToInputUi() }] : [],
        delete: this.showDeleteAction() && this.isDraftStatus() ? { handler: (): void => this.openDeleteConfirmationDialog() } : undefined,
      },
    };
  });
  private createBasePageConfig(): { title: { i18n: string }; headerFacets: QdPageHeaderFacetConfig<ApplicationDetailsDto>[] } {
    return {
      title: { i18n: this.translatedTitle().concat(' ', this.detailStore.applicationDetails().businessId) },
      headerFacets: [
        {
          name: 'status',
          label: { i18n: 'i18n.detail.application.status' },
          options: {
            type: 'status',
            state: {
              DRAFT: 'warning',
              SUBMITTED: 'info',
              CUSTOMER_REVIEW_REQUESTED: 'warning',
              AWAITING_CUSTOMER_ACTION: 'warning',
              AWAITING_PAYMENT: 'warning',
              READY_FOR_APPROVAL: 'info',
              FINAL_REWORK_REQUESTED: 'warning',
              APPROVED: 'positive',
              CANCELLED: 'critical',
            },
            i18ns: 'i18n.detail.application.status',
          },
        },
        {
          name: 'businessId',
          label: { i18n: 'i18n.detail.application.businessId' },
          options: {
            type: 'value',
          },
        },
        {
          name: 'applicationType',
          label: { i18n: 'i18n.detail.application.applicationType' },
          options: {
            type: 'value',
            i18ns: 'i18n.detail.application.applicationType',
          },
        },
        {
          name: 'registrationDetailType',
          label: { i18n: 'i18n.applications.registrationDetailType' },
          options: {
            type: 'value',
            i18ns: 'i18n.applications.registrationDetailType',
          },
        },
        {
          name: 'submittedAt',
          label: { i18n: 'i18n.detail.application.submittedAt' },
          options: {
            type: 'value',
          },
        },
      ],
    };
  }
  protected progressBanner: Signal<QdPageInfoBannerConfig | null> = this.progressBannerConfigService.getInfoBannerConfig();
  protected progressBannerContent: Signal<InfoBannerContent | null> = this.progressBannerConfigService.getInfoBannerContent();
  protected progressBannerState = computed(() => this.progressBanner()?.state ?? 'info');

  protected readonly showSubjectRegistrationLink: Signal<boolean> = computed(() => {
    const details: ApplicationDetailsDto = this.detailStore.applicationDetails();
    if (!details.subjectRegistrationId) {
      return false;
    }
    return buildRegistrationDeeplink('', details.registrationDetailType as RegistrationDetailType, details.subjectRegistrationId) != null;
  });

  protected readonly subjectRegistrationDeeplink: Signal<string> = computed(() => {
    const details: ApplicationDetailsDto = this.detailStore.applicationDetails();
    const baseUrl: string = this.detailStore.preziusRegisterServiceBaseUrl();
    return buildRegistrationDeeplink(baseUrl, details.registrationDetailType as RegistrationDetailType, details.subjectRegistrationId ?? '') ?? '';
  });

  private readonly translationsChanged: Signal<unknown> = toSignal(merge(this.translateService.onLangChange, this.translateService.onTranslationChange).pipe(startWith(null)));

  protected readonly subjectRegistrationLinkParams: Signal<Record<string, string>> = computed(() => {
    this.translationsChanged();
    const registrationDetailType: string = this.detailStore.applicationDetails().registrationDetailType;
    const translatedType: string = this.translateService.instant(`i18n.applications.registrationDetailType.${registrationDetailType}`);
    const businessId: string = this.detailStore.registrationBusinessId();
    return { registrationType: translatedType, businessId };
  });

  protected applicationDetailsSectionConfig: QdSectionConfig = {
    title: {
      i18n: 'i18n.detail.sections.applicationDetails.title',
    },
  };

  protected readonly businessActivityInputConfig: Signal<QdFormInputConfiguration> = computed(() => ({
    label: { i18n: 'i18n.detail.sections.applicationDetails.businessActivity' },
    readonly: this.isEmkUser(),
  }));

  protected readonly markImageSourceInputConfig: Signal<QdFormInputConfiguration> = computed(() => ({
    label: { i18n: 'i18n.detail.sections.applicationDetails.markImageSource' },
    readonly: this.isEmkUser(),
  }));

  protected readonly showBusinessActivity: Signal<boolean> = computed(() => {
    const { applicationType, businessActivity, businessActivityTypes } = this.detailStore.applicationDetails();
    return applicationType !== ApplicationType.Deletion && (!!businessActivity || (businessActivityTypes ?? []).length > 0);
  });

  protected readonly businessActivityDisplay: Signal<string> = toSignal(
    combineLatest([toObservable(this.detailStore.applicationDetails), this.translateService.onLangChange.pipe(startWith(null))]).pipe(
      map(([details]) => {
        const { businessActivity, businessActivityTypes } = details;
        const typeLabels = (businessActivityTypes ?? []).map((type: BusinessActivityType) => this.translateService.instant(`i18n.business.activity.${type.toLowerCase()}`));
        if (businessActivity) {
          typeLabels.push(businessActivity);
        }
        return typeLabels.join(', ');
      }),
    ),
    { initialValue: '' },
  );

  protected readonly isIndividualMeltersLicence: Signal<boolean> = computed(() => {
    const type = this.detailStore.applicationDetails().registrationDetailType;
    return type === RegistrationDetailType.IndividualMeltersLicence;
  });

  private readonly hasProgressTableTypeSpecificWording: Signal<boolean> = computed(() => {
    const type = this.detailStore.applicationDetails().registrationDetailType;
    return (
      type === RegistrationDetailType.IndividualMeltersLicence ||
      type === RegistrationDetailType.PurchaseLicence ||
      type === RegistrationDetailType.AdditionalLicenceForTradingInBanking ||
      type === RegistrationDetailType.PurchaseRegistration ||
      type === RegistrationDetailType.MeltersLicence ||
      type === RegistrationDetailType.MeltersMark ||
      type === RegistrationDetailType.AssayerLicence ||
      type === RegistrationDetailType.AssayersMark ||
      type === RegistrationDetailType.CollectiveResponsibilityMark
    );
  });

  protected readonly showMarkImageSource: Signal<boolean> = computed(() => {
    const type = this.detailStore.applicationDetails().registrationDetailType;
    return type === RegistrationDetailType.IndividualMeltersLicence || type === RegistrationDetailType.IndividualMeltersMark;
  });

  protected readonly isDraftStatus: Signal<boolean> = computed(() => this.detailStore.applicationDetails().status === ApplicationStatus.Draft);
  protected readonly canEditDraftDetails: Signal<boolean> = computed(() => !this.isEmkUser() && this.isDraftStatus());

  protected readonly markImageSourceTranslationKey: Signal<string> = computed(() => {
    const source: MarkImageSource | undefined = this.detailStore.applicationDetails().markImageSource;
    return source ? `i18n.detail.sections.applicationDetails.markImageSource.${source}` : '';
  });

  protected documentSectionConfig: QdSectionConfig = {
    title: {
      i18n: 'i18n.detail.sections.document.title',
    },
  };

  protected readonly ownerContactData: Signal<QdContactData> = computed(() => {
    const businessPartner = this.detailStore.applicationDetails()?.businessPartner;
    return {
      contactFunction: { i18n: 'i18n.detail.sections.contact-data.owner' },
      companyName: businessPartner?.name,
      address: {
        street: businessPartner?.addressStreet,
        postalCode: businessPartner?.zipCode,
        city: businessPartner?.city ?? '',
        countryCode: businessPartner?.addressCountry,
      },
      phoneNumber: businessPartner?.phoneNumber,
      emailAddress: businessPartner?.email,
    };
  });

  protected progressTableSectionConfig: QdSectionConfig = {
    title: {
      i18n: 'i18n.detail.progress-section.title',
    },
  };

  protected progressData: Signal<QdTableData<columns>> = computed<QdTableData<columns>>(() => {
    const applicationType: ApplicationType = this.detailStore.applicationDetails().applicationType;
    const registrationDetailType = this.detailStore.applicationDetails().registrationDetailType;
    const hasTypeSpecificWording = this.hasProgressTableTypeSpecificWording();
    return this.detailStore.progressSteps().map(
      (value) =>
        ({
          status: this.mapStepStateToIcon(value.stepState),
          action: this.buildActionKey(applicationType, value.labelKey, hasTypeSpecificWording ? registrationDetailType : undefined),
          details: this.buildStepDetailKeys(applicationType, value.labelKey, hasTypeSpecificWording ? registrationDetailType : undefined),
          changedAt: value.changedAt,
        }) as ProgressEntry,
    );
  });

  private buildActionKey(applicationType: ApplicationType, labelKey: string, registrationDetailType?: RegistrationDetailType): string {
    const hasRenewalFirstReviewTypeSpecificLabel =
      applicationType === ApplicationType.Renewal && labelKey === 'firstReview' && registrationDetailType === RegistrationDetailType.PurchaseLicence;
    const hasNewRegistrationPaymentTypeSpecificLabel =
      applicationType === ApplicationType.NewRegistration && labelKey === 'payment' && registrationDetailType === RegistrationDetailType.PurchaseRegistration;
    if (hasRenewalFirstReviewTypeSpecificLabel || hasNewRegistrationPaymentTypeSpecificLabel) {
      return `${applicationType}.${labelKey}.${registrationDetailType}`;
    }
    return `${applicationType}.${labelKey}`;
  }

  private buildStepDetailKeys(applicationType: ApplicationType, labelKey: string, registrationDetailType?: RegistrationDetailType): string[] {
    const prefix = `i18n.detail.progress-section.table.details.${applicationType}`;
    const i18nTypeKey = getI18nRegistrationTypeKey(registrationDetailType);

    if (labelKey === 'payment') {
      if (applicationType === ApplicationType.Renewal) {
        return [`${prefix}.${labelKey}`];
      }
      if (this.hasSingleLinePaymentText(applicationType, registrationDetailType)) {
        return [`${prefix}.${labelKey}.${registrationDetailType}`];
      }
      if (this.isNewRegistrationOrRenewal(applicationType) && this.hasTypeSpecificText(applicationType, registrationDetailType)) {
        return [`${prefix}.${labelKey}`, `${prefix}.${labelKey}.${registrationDetailType}`];
      }
    }

    if (labelKey === 'uploadDocuments') {
      if (applicationType === ApplicationType.Renewal && registrationDetailType === RegistrationDetailType.CollectiveResponsibilityMark) {
        return [`${prefix}.${labelKey}.COLLECTIVE_RESPONSIBILITY_MARK`];
      }
      if (applicationType === ApplicationType.Renewal && registrationDetailType === RegistrationDetailType.IndividualMeltersLicence) {
        return [`${prefix}.${labelKey}.INDIVIDUAL_MELTERS_LICENCE`];
      }
      if (this.isNewRegistrationOrRenewal(applicationType) && this.hasTypeSpecificText(applicationType, registrationDetailType)) {
        return [`${prefix}.${labelKey}.${registrationDetailType}`];
      }
      if (applicationType === ApplicationType.NewRegistration) {
        const suffix = i18nTypeKey ? `.${i18nTypeKey}` : '';
        return [`${prefix}.${labelKey}${suffix}.1`, `${prefix}.${labelKey}${suffix}.2`, `${prefix}.${labelKey}${suffix}.3`];
      }
    }

    if (labelKey === 'physicalMarkImage' && i18nTypeKey) {
      return [`${prefix}.${labelKey}.${i18nTypeKey}`];
    }

    //Default case, return the generic key
    return [`${prefix}.${labelKey}`];
  }

  private isNewRegistrationOrRenewal(applicationType: ApplicationType): boolean {
    return applicationType === ApplicationType.NewRegistration || applicationType === ApplicationType.Renewal;
  }

  private isMeltersOrAssayerType(registrationDetailType?: RegistrationDetailType): boolean {
    return (
      registrationDetailType === RegistrationDetailType.MeltersLicence ||
      registrationDetailType === RegistrationDetailType.MeltersMark ||
      registrationDetailType === RegistrationDetailType.AssayerLicence ||
      registrationDetailType === RegistrationDetailType.AssayersMark
    );
  }

  private hasMeltersOrAssayerTypeSpecificWording(applicationType: ApplicationType, registrationDetailType?: RegistrationDetailType): boolean {
    return (
      (applicationType === ApplicationType.NewRegistration && this.isMeltersOrAssayerType(registrationDetailType)) ||
      (applicationType === ApplicationType.Renewal && registrationDetailType === RegistrationDetailType.MeltersLicence)
    );
  }

  private hasTypeSpecificText(applicationType: ApplicationType, registrationDetailType?: RegistrationDetailType): boolean {
    return (
      registrationDetailType === RegistrationDetailType.PurchaseLicence ||
      registrationDetailType === RegistrationDetailType.AdditionalLicenceForTradingInBanking ||
      this.hasMeltersOrAssayerTypeSpecificWording(applicationType, registrationDetailType)
    );
  }

  private hasSingleLinePaymentText(applicationType: ApplicationType, registrationDetailType?: RegistrationDetailType): boolean {
    return (
      registrationDetailType === RegistrationDetailType.PurchaseRegistration ||
      registrationDetailType === RegistrationDetailType.PurchaseLicence ||
      registrationDetailType === RegistrationDetailType.AdditionalLicenceForTradingInBanking ||
      this.hasMeltersOrAssayerTypeSpecificWording(applicationType, registrationDetailType)
    );
  }

  private mapStepStateToIcon(state: ProgressStepDto.StepStateEnum): string {
    switch (state) {
      case ProgressStepDto.StepStateEnum.Completed:
        return 'checkmark';
      case ProgressStepDto.StepStateEnum.Active:
        return 'arrowRightLight';
      case ProgressStepDto.StepStateEnum.Upcoming:
        return 'circle';
      default:
        return 'circle';
    }
  }

  progressTableConfig: QdTableConfig<columns> = {
    columns: [
      {
        column: 'status',
        type: 'icon',
      },
      {
        column: 'action',
        type: 'text',
        options: {
          isTranslated: true,
        },
      },
      {
        column: 'details',
        type: 'text',
        options: {
          isTranslated: true,
        },
      },
      {
        column: 'changedAt',
        type: 'date',
      },
    ],
    whichColumnFillsWidth: 'main',
    mainColumn: 'details',
    i18ns: 'i18n.detail.progress-section.table',
  };

  protected readonly showDocumentSection: Signal<boolean> = computed(() => {
    return this.detailStore.otherActions().some((action) => action.key === OtherActionItemDto.KeyEnum.EditDocuments);
  });

  protected readonly showDeleteAction: Signal<boolean> = computed(() => {
    return this.detailStore.otherActions().some((action) => action.key === OtherActionItemDto.KeyEnum.DeleteApplication);
  });

  private readonly filteredStatusChangeActions: Signal<StatusChangeActionItemDto[]> = computed(() => {
    return this.detailStore.statusChangeActions().filter((action) => action.enabled === true || action.disabledReasonKey !== ViolatedReasonType.WrongActorType);
  });

  /**
   * GP-only primary action shown as a floating button instead of inside the "Aktionen" dropdown.
   * Reuses the same status-change actions as the dropdown: a single action is executed directly,
   * multiple actions open the existing decision dialog.
   */
  protected readonly primaryAction: Signal<{ label: string; isDisabled: boolean; handler: () => void } | null> = computed(() => {
    const actions = this.filteredStatusChangeActions();
    if (actions.length > 1) {
      return { label: 'i18n.detail.application.decision', isDisabled: false, handler: () => this.openActionsDialog() };
    }
    if (actions.length === 1) {
      const action = actions[0];
      return {
        label: `i18n.detail.application.action.${action.key}`,
        isDisabled: !(action.enabled ?? false),
        handler: () =>
          action.key === StatusChangeActionItemDto.KeyEnum.Approve && isMarkAttributeApprovalEligible(this.detailStore.applicationDetails())
            ? this.openActionsDialog()
            : this.detailStore.executeAction(action.key, [], '', ''),
      };
    }
    return null;
  });

  protected redirectToInputUi(): void {
    const details: ApplicationDetailsDto = this.detailStore.applicationDetails();
    const redirectUrl: string = buildInputUiRedirectUrl(
      this.detailStore.preziusInputServiceBaseUrl(),
      this.detailStore.applicationId(),
      details.registrationDetailType,
      window.location.href,
      details.businessId,
      details.applicationType,
    );
    window.open(redirectUrl, '_self');
  }

  protected openSubjectRegistration(): void {
    window.open(this.subjectRegistrationDeeplink(), '_blank', 'noopener,noreferrer');
  }

  private generateCustomActions(): QdMenuButtonConfig['actions'] {
    const filteredStatusChangeActions = this.filteredStatusChangeActions();
    const customsActions: QdMenuButtonConfig['actions'] = [];
    const showModal: boolean =
      filteredStatusChangeActions.length > 1 ||
      filteredStatusChangeActions.some(
        (action) => action.key === StatusChangeActionItemDto.KeyEnum.Approve && isMarkAttributeApprovalEligible(this.detailStore.applicationDetails()),
      );
    const showOneEntry: boolean = filteredStatusChangeActions.length == 1;
    if (showModal) {
      customsActions.push(this.createMenuButtonConfig('i18n.detail.application.decision', () => this.openActionsDialog(), !showModal));
    } else if (showOneEntry) {
      const action = filteredStatusChangeActions[0];
      customsActions.push(
        this.createMenuButtonConfig(`i18n.detail.application.action.${action.key}`, () => this.detailStore.executeAction(action.key, [], '', ''), !(action.enabled ?? false)),
      );
    }

    if (this.showDeleteAction()) {
      customsActions.push(this.createMenuButtonConfig('i18n.detail.application.action.delete', () => this.openDeleteConfirmationDialog(), false));
    }

    return customsActions;
  }

  private createMenuButtonConfig(label: string, handler: () => void, isDisabled: boolean): QdMenuButtonConfig['actions'][number] {
    return {
      label: { i18n: label },
      handler: handler,
      isDisabled: isDisabled,
    };
  }

  protected openDraftDetailsDialog(): void {
    const dialogConfig: QdDialogConfig = {
      title: {
        i18n: 'i18n.draft.details.dialog.title',
      },
      dialogSize: QdDialogSize.Default,
      hideCloseHeaderButton: false,
    };
    this.dialogService.open(DraftDetailsDialogComponent, dialogConfig);
  }

  private openActionsDialog(): void {
    const dialogConfig: QdDialogConfig = {
      title: {
        i18n: 'i18n.actions.dialog.title',
      },
      dialogSize: QdDialogSize.Default,
      hideCloseHeaderButton: false,
    };

    this.dialogService.open(ActionsDialogComponent, dialogConfig);
  }

  protected openDeleteConfirmationDialog(): void {
    const dialogConfig: QdDialogConfig = {
      title: {
        i18n: 'i18n.delete.dialog.title',
      },
      dialogSize: QdDialogSize.Small,
      hideCloseHeaderButton: false,
    };

    this.dialogService.open(DeleteConfirmationDialogComponent, dialogConfig);
  }
}

export interface ProgressEntry {
  status: string;
  action: string;
  details: string[];
  changedAt: string;
}
