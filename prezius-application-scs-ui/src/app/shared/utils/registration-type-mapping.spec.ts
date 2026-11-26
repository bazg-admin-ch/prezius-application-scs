import { RegistrationDetailType } from '../../modules/openapi';
import { buildRegistrationDeeplink, getI18nRegistrationTypeKey, getRegistrationTypeNameI18nKey, mapToRegistrationType } from './registration-type-mapping';

describe('registration-type-mapping', () => {
  describe('mapToRegistrationType', () => {
    const markTypes: RegistrationDetailType[] = [
      RegistrationDetailType.ResponsibilityMark,
      RegistrationDetailType.MeltersMark,
      RegistrationDetailType.IndividualMeltersMark,
      RegistrationDetailType.AssayersMark,
      RegistrationDetailType.CollectiveResponsibilityMark,
    ];

    const licenceTypes: RegistrationDetailType[] = [
      RegistrationDetailType.MeltersLicence,
      RegistrationDetailType.IndividualMeltersLicence,
      RegistrationDetailType.AssayerLicence,
      RegistrationDetailType.PurchaseLicence,
      RegistrationDetailType.PurchaseRegistration,
      RegistrationDetailType.AdditionalLicenceForTradingInBanking,
    ];

    it.each(markTypes)('should map %s to mark', (type: RegistrationDetailType) => {
      expect(mapToRegistrationType(type)).toBe('mark');
    });

    it.each(licenceTypes)('should map %s to licence', (type: RegistrationDetailType) => {
      expect(mapToRegistrationType(type)).toBe('licence');
    });

    it('should return undefined for AGREEMENT_TYPE_ONE', () => {
      expect(mapToRegistrationType(RegistrationDetailType.AgreementTypeOne)).toBeUndefined();
    });

    it('should return undefined for AGREEMENT_TYPE_TWO', () => {
      expect(mapToRegistrationType(RegistrationDetailType.AgreementTypeTwo)).toBeUndefined();
    });

    it('should return undefined for an unknown type', () => {
      expect(mapToRegistrationType('UNKNOWN_TYPE' as RegistrationDetailType)).toBeUndefined();
    });
  });

  describe('buildRegistrationDeeplink', () => {
    const baseUrl = 'https://register.example.com';
    const registrationId = '550e8400-e29b-41d4-a716-446655440000';

    it('should build mark deeplink for RESPONSIBILITY_MARK', () => {
      expect(buildRegistrationDeeplink(baseUrl, RegistrationDetailType.ResponsibilityMark, registrationId)).toBe(`${baseUrl}/views/mark-registrations/${registrationId}`);
    });

    it('should build licence deeplink for ASSAYER_LICENCE', () => {
      expect(buildRegistrationDeeplink(baseUrl, RegistrationDetailType.AssayerLicence, registrationId)).toBe(`${baseUrl}/views/licence-registrations/${registrationId}`);
    });

    it('should build licence deeplink for PURCHASE_REGISTRATION', () => {
      expect(buildRegistrationDeeplink(baseUrl, RegistrationDetailType.PurchaseRegistration, registrationId)).toBe(`${baseUrl}/views/licence-registrations/${registrationId}`);
    });

    it('should return undefined for unsupported agreement type', () => {
      expect(buildRegistrationDeeplink(baseUrl, RegistrationDetailType.AgreementTypeOne, registrationId)).toBeUndefined();
    });

    it('should return undefined for unknown type', () => {
      expect(buildRegistrationDeeplink(baseUrl, 'UNKNOWN' as RegistrationDetailType, registrationId)).toBeUndefined();
    });
  });

  describe('getI18nRegistrationTypeKey', () => {
    it('should return INDIVIDUAL_MELTERS_LICENCE_MARK for IndividualMeltersLicence', () => {
      expect(getI18nRegistrationTypeKey(RegistrationDetailType.IndividualMeltersLicence)).toBe('INDIVIDUAL_MELTERS_LICENCE_MARK');
    });

    it('should return INDIVIDUAL_MELTERS_MARK for IndividualMeltersMark', () => {
      expect(getI18nRegistrationTypeKey(RegistrationDetailType.IndividualMeltersMark)).toBe('INDIVIDUAL_MELTERS_MARK');
    });

    it('should return PURCHASE_LICENCE for PurchaseLicence', () => {
      expect(getI18nRegistrationTypeKey(RegistrationDetailType.PurchaseLicence)).toBe('PURCHASE_LICENCE');
    });

    it('should return ADDITIONAL_LICENCE_FOR_TRADING_IN_BANKING for AdditionalLicenceForTradingInBanking', () => {
      expect(getI18nRegistrationTypeKey(RegistrationDetailType.AdditionalLicenceForTradingInBanking)).toBe('ADDITIONAL_LICENCE_FOR_TRADING_IN_BANKING');
    });

    it('should return PURCHASE_REGISTRATION for PurchaseRegistration', () => {
      expect(getI18nRegistrationTypeKey(RegistrationDetailType.PurchaseRegistration)).toBe('PURCHASE_REGISTRATION');
    });

    it.each([
      [RegistrationDetailType.MeltersLicence, 'MELTERS_LICENCE'],
      [RegistrationDetailType.MeltersMark, 'MELTERS_MARK'],
      [RegistrationDetailType.AssayerLicence, 'ASSAYER_LICENCE'],
      [RegistrationDetailType.AssayersMark, 'ASSAYERS_MARK'],
      [RegistrationDetailType.CollectiveResponsibilityMark, 'COLLECTIVE_RESPONSIBILITY_MARK'],
    ])('should return %s for %s', (registrationDetailType: RegistrationDetailType, i18nKey: string) => {
      expect(getI18nRegistrationTypeKey(registrationDetailType)).toBe(i18nKey);
    });

    it('should return undefined for undefined', () => {
      expect(getI18nRegistrationTypeKey(undefined)).toBeUndefined();
    });
  });

  describe('getRegistrationTypeNameI18nKey', () => {
    it.each([RegistrationDetailType.ResponsibilityMark, RegistrationDetailType.CollectiveResponsibilityMark, RegistrationDetailType.IndividualMeltersLicence])(
      'should return the banner name key for %s',
      (registrationDetailType: RegistrationDetailType) => {
        expect(getRegistrationTypeNameI18nKey(registrationDetailType)).toBe(`i18n.detail.info-banner.registration-type-name.${registrationDetailType}`);
      },
    );

    it('should return the application name key for PURCHASE_LICENCE', () => {
      expect(getRegistrationTypeNameI18nKey(RegistrationDetailType.PurchaseLicence)).toBe('i18n.applications.registrationDetailType.PURCHASE_LICENCE');
    });
  });
});
