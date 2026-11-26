import { RegistrationDetailType } from '../../modules/openapi';

export type RegistrationType = 'mark' | 'licence';

const MARK_TYPES: ReadonlySet<string> = new Set<string>([
  RegistrationDetailType.ResponsibilityMark,
  RegistrationDetailType.MeltersMark,
  RegistrationDetailType.IndividualMeltersMark,
  RegistrationDetailType.AssayersMark,
  RegistrationDetailType.CollectiveResponsibilityMark,
]);

const LICENCE_TYPES: ReadonlySet<string> = new Set<string>([
  RegistrationDetailType.MeltersLicence,
  RegistrationDetailType.IndividualMeltersLicence,
  RegistrationDetailType.AssayerLicence,
  RegistrationDetailType.PurchaseLicence,
  RegistrationDetailType.PurchaseRegistration,
  RegistrationDetailType.AdditionalLicenceForTradingInBanking,
]);

export function mapToRegistrationType(registrationDetailType: RegistrationDetailType): RegistrationType | undefined {
  if (MARK_TYPES.has(registrationDetailType)) {
    return 'mark';
  }
  if (LICENCE_TYPES.has(registrationDetailType)) {
    return 'licence';
  }
  return undefined;
}

const REGISTRATION_TYPE_I18N_MAP: Partial<Record<RegistrationDetailType, string>> = {
  [RegistrationDetailType.MeltersLicence]: 'MELTERS_LICENCE',
  [RegistrationDetailType.MeltersMark]: 'MELTERS_MARK',
  [RegistrationDetailType.AssayerLicence]: 'ASSAYER_LICENCE',
  [RegistrationDetailType.AssayersMark]: 'ASSAYERS_MARK',
  [RegistrationDetailType.IndividualMeltersLicence]: 'INDIVIDUAL_MELTERS_LICENCE_MARK',
  [RegistrationDetailType.IndividualMeltersMark]: 'INDIVIDUAL_MELTERS_MARK',
  [RegistrationDetailType.PurchaseLicence]: 'PURCHASE_LICENCE',
  [RegistrationDetailType.AdditionalLicenceForTradingInBanking]: 'ADDITIONAL_LICENCE_FOR_TRADING_IN_BANKING',
  [RegistrationDetailType.PurchaseRegistration]: 'PURCHASE_REGISTRATION',
  [RegistrationDetailType.CollectiveResponsibilityMark]: 'COLLECTIVE_RESPONSIBILITY_MARK',
};

export function getI18nRegistrationTypeKey(registrationDetailType?: RegistrationDetailType): string | undefined {
  if (!registrationDetailType) return undefined;
  return REGISTRATION_TYPE_I18N_MAP[registrationDetailType];
}

const BANNER_REGISTRATION_TYPE_NAMES: ReadonlySet<string> = new Set<string>([
  RegistrationDetailType.ResponsibilityMark,
  RegistrationDetailType.CollectiveResponsibilityMark,
  RegistrationDetailType.IndividualMeltersLicence,
]);

// Banner names are used mid-sentence, so they are kept in a separate namespace with lower-case forms outside German.
export function getRegistrationTypeNameI18nKey(registrationDetailType: RegistrationDetailType): string {
  if (BANNER_REGISTRATION_TYPE_NAMES.has(registrationDetailType)) {
    return `i18n.detail.info-banner.registration-type-name.${registrationDetailType}`;
  }
  return `i18n.applications.registrationDetailType.${registrationDetailType}`;
}

export function buildRegistrationDeeplink(baseUrl: string, registrationDetailType: RegistrationDetailType, registrationId: string): string | undefined {
  const registrationType: RegistrationType | undefined = mapToRegistrationType(registrationDetailType);
  if (!registrationType) {
    return undefined;
  }
  return `${baseUrl}/views/${registrationType}-registrations/${registrationId}`;
}
