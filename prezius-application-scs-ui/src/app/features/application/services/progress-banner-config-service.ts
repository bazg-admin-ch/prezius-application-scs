import { inject, Injectable, Signal, signal, effect, WritableSignal } from '@angular/core';
import { formatDate } from '@angular/common';
import { DetailStore } from '../detail-store';
import { AuthorizationService } from '../../../shared/services/authorization.service';
import { toSignal } from '@angular/core/rxjs-interop';
import { map, startWith } from 'rxjs/operators';
import { QdDialogConfig, QdDialogService, QdDialogSize, QdPageInfoBannerConfig } from '@quadrel-enterprise-ui/framework';
import { ApplicationStatus, ApplicationType, DocumentType, ProgressBannerDto, RegistrationDetailType } from '../../../modules/openapi';
import { TranslateService } from '@ngx-translate/core';
import { combineLatest, of, Subscription } from 'rxjs';
import StateEnum = ProgressBannerDto.StateEnum;
import { FurtherInfoDialogComponent } from '../dialogs/further-info-dialog/further-info-dialog.component';
import { InfoBannerContent } from '../dialogs/info-banner/info-banner';
import { getI18nRegistrationTypeKey, getRegistrationTypeNameI18nKey } from '../../../shared/utils/registration-type-mapping';
import { buildInputUiRedirectUrl } from '../../../shared/utils/input-ui-redirect';
type ActorType = 'employee' | 'business-partner';

@Injectable({
  providedIn: 'root',
})
export class ProgressBannerConfigService {
  protected readonly detailStore = inject(DetailStore);
  private readonly dialogService: QdDialogService = inject(QdDialogService);
  protected readonly translateService: TranslateService = inject(TranslateService);
  protected readonly authorizationService: AuthorizationService = inject(AuthorizationService);
  protected readonly authorizedAsEmployee: Signal<boolean | undefined> = toSignal(this.authorizationService.isAuthorizedAsEmployee());
  protected readonly authorizedAsBp: Signal<boolean | undefined> = toSignal(this.authorizationService.getAuthorizedBusinessPartnerId().pipe(map((bpId) => !!bpId)));
  private infoBannerConfig: WritableSignal<QdPageInfoBannerConfig | null> = signal<QdPageInfoBannerConfig | null>(null);
  private infoBannerContent: WritableSignal<InfoBannerContent | null> = signal<InfoBannerContent | null>(null);
  private readonly currentLang: Signal<string | null> = toSignal(
    this.translateService.onLangChange.pipe(
      startWith(null),
      map((e) => e?.lang ?? null),
    ),
    { initialValue: null },
  );

  private translatedDocumentTypes: WritableSignal<string> = signal('');
  private translationSubscription: Subscription | null = null;

  constructor() {
    effect(
      () => {
        const actorType: ActorType | null = this.authorizedAsEmployee() ? 'employee' : this.authorizedAsBp() ? 'business-partner' : null;
        this.currentLang();
        if (actorType === null || !this.detailStore.progressBanner()) {
          return;
        }
        this.createConfig(actorType);
      },
      { allowSignalWrites: true },
    );
    effect(
      () => {
        const config = this.infoBannerConfig();
        if (!config) {
          return;
        }
        this.computeInfoBannerContent(config);
      },
      { allowSignalWrites: true },
    );
  }

  private computeInfoBannerContent(config: QdPageInfoBannerConfig): void {
    const titleKey = config.title?.i18n || '';
    const textValue = config.i18n || '';
    const linkTextKey = config.link?.i18n || '';

    // Clean up previous subscription to avoid memory leaks
    if (this.translationSubscription) {
      this.translationSubscription.unsubscribe();
    }
    const inputUiRedirectUrl: string = buildInputUiRedirectUrl(
      this.detailStore.preziusInputServiceBaseUrl(),
      this.detailStore.applicationId(),
      this.detailStore.applicationDetails().registrationDetailType,
      window.location.href,
      this.detailStore.applicationDetails().businessId,
      this.detailStore.applicationDetails().applicationType,
    );

    // Use translate stream to ensure translations are reactive and handle language changes
    // Check if textValue is an i18n key (starts with 'i18n.') or already translated text
    this.translationSubscription = combineLatest([
      titleKey ? this.translateService.stream(titleKey) : of(''),
      textValue.startsWith('i18n.') ? this.translateService.stream(textValue) : of(textValue),
      linkTextKey ? this.translateService.stream(linkTextKey) : of(''),
    ]).subscribe(([title, text, linkText]) => {
      this.infoBannerContent.set({
        title: title.replaceAll('\n', '<br>'),
        text: text.replaceAll('\n', '<br>').replace('$LINK$', inputUiRedirectUrl),
        linkText,
        linkHandler: config.link?.handler ?? (() => null),
      });
    });
  }

  getInfoBannerConfig(): Signal<QdPageInfoBannerConfig | null> {
    return this.infoBannerConfig;
  }

  getInfoBannerContent(): Signal<InfoBannerContent | null> {
    return this.infoBannerContent;
  }

  private createConfig(actorType: ActorType): void {
    const progressBanner: ProgressBannerDto | null = this.detailStore.progressBanner();
    const registrationDetailType: RegistrationDetailType = this.detailStore.applicationDetails().registrationDetailType;
    const applicationStatus: ApplicationStatus | undefined = progressBanner?.applicationStatus;
    const bannerState: StateEnum = progressBanner?.state ?? StateEnum.ReadyForUserAction;
    const infoBannerState: QdPageInfoBannerConfig['state'] = this.determineInfoBannerState(progressBanner?.state);
    const applicationType: ApplicationType = this.detailStore.applicationDetails().applicationType;
    const auditPendingBannerSuffix: string = this.isAuditPendingAwaitingPaymentBanner(progressBanner) ? '.AUDIT_PENDING' : '';

    // Config with placeholders or link
    if (bannerState === StateEnum.PreconditionsNotMet) {
      // Translation with two placeholders (comments + documents)
      if (applicationStatus === ApplicationStatus.CustomerReviewRequested || applicationStatus === ApplicationStatus.FinalReworkRequested) {
        this.translateMissingDocs(progressBanner?.missingDocuments);
        this.createBannerWithPlaceholders(bannerState, infoBannerState, applicationStatus, actorType, applicationType, {
          comments: progressBanner?.comment ?? '',
          documents: this.translatedDocumentTypes(),
        });
        return;
      }
      // Config with link to open modal (only relevant for NEW_REGISTRATION)
      if (applicationStatus === ApplicationStatus.AwaitingCustomerAction) {
        this.setInfoBannerWithLinkFurtherInfoModal(actorType, applicationType, bannerState, applicationStatus, infoBannerState, registrationDetailType);
        return;
      }
      // Config with link to input-scs for documents to be uploaded (only relevant for business partners)
      if (applicationStatus === ApplicationStatus.Draft && actorType === 'business-partner' && this.requiresInputUiLink()) {
        const titleKey = this.resolveI18nKey(`i18n.detail.info-banner.${actorType}.title.${applicationType}.${bannerState}.${applicationStatus}`);
        const descriptionKey = this.resolveI18nKey(`i18n.detail.info-banner.${actorType}.description.${applicationType}.${bannerState}.${applicationStatus}`);
        this.infoBannerConfig.set({
          state: infoBannerState,
          title: { i18n: titleKey },
          i18n: descriptionKey,
          link: {
            i18n: `${descriptionKey}.link`,
            handler: () => this.redirectToInputUi(),
          },
        });
        return;
      }
    }
    // Cancelled with comment placeholder
    if (applicationStatus === ApplicationStatus.Cancelled) {
      this.createBannerWithPlaceholders(bannerState, infoBannerState, applicationStatus, actorType, applicationType, {
        comments: progressBanner?.comment ?? '',
      });
      return;
    }

    if (applicationType === ApplicationType.Deletion) {
      const registrationDetailType = this.detailStore.applicationDetails().registrationDetailType;
      this.createBannerWithPlaceholders(bannerState, infoBannerState, applicationStatus, actorType, applicationType, {
        registrationDetailType: this.translateService.instant(getRegistrationTypeNameI18nKey(registrationDetailType)),
      });
      return;
    }

    if (
      applicationStatus === ApplicationStatus.AwaitingCustomerAction &&
      applicationType === ApplicationType.NewRegistration &&
      actorType === 'business-partner' &&
      bannerState == StateEnum.ReadyForUserAction
    ) {
      this.setInfoBannerWithLinkFurtherInfoModal(actorType, applicationType, bannerState, applicationStatus, infoBannerState, registrationDetailType);
      return;
    }

    // RENEWAL APPROVED with registration type and validity date placeholders
    if (applicationStatus === ApplicationStatus.Approved && applicationType === ApplicationType.Renewal && progressBanner?.expiresOn) {
      this.createBannerWithPlaceholders(bannerState, infoBannerState, applicationStatus, actorType, applicationType, {
        registrationDetailType: this.translateService.instant(getRegistrationTypeNameI18nKey(registrationDetailType)),
        validityDate: formatDate(progressBanner.expiresOn, 'dd.MM.yyyy', 'en-US'),
      });
      return;
    }

    // Default config (no placeholders, no link)
    this.infoBannerConfig.set({
      state: infoBannerState,
      title: {
        i18n: this.resolveI18nKey(`i18n.detail.info-banner.${actorType}.title.${applicationType}.${bannerState}.${applicationStatus}${auditPendingBannerSuffix}`),
      },
      i18n: this.resolveI18nKey(`i18n.detail.info-banner.${actorType}.description.${applicationType}.${bannerState}.${applicationStatus}${auditPendingBannerSuffix}`),
    });
  }

  private resolveI18nKey(baseKey: string): string {
    const registrationDetailType = this.detailStore.applicationDetails().registrationDetailType;
    const suffix = getI18nRegistrationTypeKey(registrationDetailType as RegistrationDetailType);
    if (suffix) {
      const specificKey = `${baseKey}.${suffix}`;
      const translated = this.translateService.instant(specificKey);
      if (translated !== specificKey) {
        return specificKey;
      }
    }
    return baseKey;
  }

  private requiresInputUiLink(): boolean {
    const registrationDetailType = this.detailStore.applicationDetails().registrationDetailType;
    return registrationDetailType === RegistrationDetailType.PurchaseLicence || registrationDetailType === RegistrationDetailType.AdditionalLicenceForTradingInBanking;
  }

  private redirectToInputUi(): void {
    const redirectUrl: string = buildInputUiRedirectUrl(
      this.detailStore.preziusInputServiceBaseUrl(),
      this.detailStore.applicationId(),
      this.detailStore.applicationDetails().registrationDetailType,
      window.location.href,
      this.detailStore.applicationDetails().businessId,
      this.detailStore.applicationDetails().applicationType,
    );
    window.open(redirectUrl, '_self');
  }

  private setInfoBannerWithLinkFurtherInfoModal(
    actorType: ActorType,
    applicationType: ApplicationType,
    bannerState: StateEnum,
    applicationStatus: ApplicationStatus,
    infoBannerState: QdPageInfoBannerConfig['state'],
    registrationDetailType: RegistrationDetailType,
  ): void {
    const titleKey: string = this.resolveI18nKey(`i18n.detail.info-banner.${actorType}.title.${applicationType}.${bannerState}.${applicationStatus}`);
    const meltersLicenceDescription: string = this.resolveI18nKey(
      `i18n.detail.info-banner.${actorType}.description.${applicationType}.${bannerState}.${applicationStatus}.MELTERS_LICENCE_MARK`,
    );
    const descriptionKey: string = this.resolveI18nKey(`i18n.detail.info-banner.${actorType}.description.${applicationType}.${bannerState}.${applicationStatus}`);
    // Only the preconditions state has a dedicated MELTERS_LICENCE_MARK description; the ready state resolves MELTERS_LICENCE through descriptionKey.
    const useMeltersLicenceMarkDescription: boolean = registrationDetailType === RegistrationDetailType.MeltersLicence && bannerState === StateEnum.PreconditionsNotMet;
    this.infoBannerConfig.set({
      state: infoBannerState,
      title: { i18n: titleKey },
      i18n: useMeltersLicenceMarkDescription ? meltersLicenceDescription : descriptionKey,
      link: {
        i18n: `${descriptionKey}.link`,
        handler: (): void => this.openCustomerActionFurtherInfoDialog(),
      },
    });
  }

  private determineInfoBannerState(bannerState: StateEnum | undefined): QdPageInfoBannerConfig['state'] {
    switch (bannerState) {
      case StateEnum.AwaitingCounterpartAction:
        return 'info';
      case StateEnum.Approved:
        return 'positive';
      case StateEnum.PreconditionsNotMet:
      case StateEnum.ReadyForUserAction:
        return 'warning';
      case StateEnum.Canceled:
        return 'critical';
      default:
        return 'info';
    }
  }

  private isAuditPendingAwaitingPaymentBanner(progressBanner: ProgressBannerDto | null): boolean {
    return (
      progressBanner?.applicationStatus === ApplicationStatus.AwaitingPayment &&
      progressBanner.state === StateEnum.PreconditionsNotMet &&
      progressBanner.requirementsNotMetReason === ProgressBannerDto.RequirementsNotMetReasonEnum.AuditPending
    );
  }

  private createBannerWithPlaceholders(
    bannerState: StateEnum,
    infoBannerState: QdPageInfoBannerConfig['state'],
    applicationStatus: ApplicationStatus | undefined,
    actorType: ActorType,
    applicationType: ApplicationType,
    params: Record<string, string>,
  ): void {
    const descriptionKey = this.resolveI18nKey(`i18n.detail.info-banner.${actorType}.description.${applicationType}.${bannerState}.${applicationStatus}`);
    const titleKey = this.resolveI18nKey(`i18n.detail.info-banner.${actorType}.title.${applicationType}.${bannerState}.${applicationStatus}`);
    this.translateService
      .stream(descriptionKey, params)
      .pipe(
        map(
          (description) =>
            ({
              state: infoBannerState,
              title: { i18n: titleKey },
              i18n: description,
            }) as QdPageInfoBannerConfig,
        ),
      )
      .subscribe((config) => this.infoBannerConfig.set(config));
  }

  private translateMissingDocs(docTypes: DocumentType[] | null | undefined): void {
    if (!docTypes || docTypes.length === 0) {
      return;
    }
    combineLatest(docTypes.map((docTyp) => this.translateService.stream(`i18n.detail.info-banner.business-partner.description.document.${docTyp}`)))
      .pipe(map((translatedArray) => translatedArray.join(', ')))
      .subscribe((documents) => {
        this.translatedDocumentTypes.set(documents);
      });
  }

  private openCustomerActionFurtherInfoDialog(): void {
    const dialogConfig: QdDialogConfig = {
      title: {
        i18n: 'i18n.further-info.dialog.title',
      },
      dialogSize: QdDialogSize.Default,
      hideCloseHeaderButton: false,
    };

    this.dialogService.open(FurtherInfoDialogComponent, dialogConfig);
  }
}
