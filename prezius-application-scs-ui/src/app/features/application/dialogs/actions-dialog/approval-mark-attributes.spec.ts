import { ApplicationType, MarkImageSource, RegistrationDetailType, StatusChangeActionItemDto } from '../../../../modules/openapi';
import { approvalMarkAttributes, isMarkAttributeApprovalEligible } from './approval-mark-attributes';

describe('Approval mark attributes', () => {
  const coveredTypes: RegistrationDetailType[] = [
    RegistrationDetailType.ResponsibilityMark,
    RegistrationDetailType.MeltersLicence,
    RegistrationDetailType.MeltersMark,
    RegistrationDetailType.IndividualMeltersLicence,
    RegistrationDetailType.IndividualMeltersMark,
    RegistrationDetailType.AssayerLicence,
    RegistrationDetailType.AssayersMark,
    RegistrationDetailType.CollectiveResponsibilityMark,
  ];
  const details = { applicationType: ApplicationType.NewRegistration, registrationDetailType: RegistrationDetailType.ResponsibilityMark, markImageSource: MarkImageSource.Upload };
  const values = { charactersCombination: 'AB', numbersCombination: '0012', markDescriptorIds: ['descriptor-1', 'descriptor-2'], markFrameIds: ['frame-1'] };

  it.each(coveredTypes)('should allow new uploaded marks of type %s', (registrationDetailType) => {
    expect(isMarkAttributeApprovalEligible({ ...details, registrationDetailType })).toBe(true);
  });

  it.each(Object.values(RegistrationDetailType).filter((type) => !coveredTypes.includes(type)))('should exclude type %s', (registrationDetailType) => {
    expect(isMarkAttributeApprovalEligible({ ...details, registrationDetailType })).toBe(false);
  });

  it.each([ApplicationType.Renewal, ApplicationType.Deletion])('should exclude %s applications', (applicationType) => {
    expect(isMarkAttributeApprovalEligible({ ...details, applicationType })).toBe(false);
  });

  it('should exclude existing registration image sources and missing detail', () => {
    expect(isMarkAttributeApprovalEligible({ ...details, markImageSource: MarkImageSource.FromExistingRegistration })).toBe(false);
    expect(isMarkAttributeApprovalEligible(null)).toBe(false);
  });

  it('should include an unspecified image source as required by the negative source condition', () => {
    expect(isMarkAttributeApprovalEligible({ ...details, markImageSource: undefined })).toBe(true);
  });

  it('should retain letters, leading zeros and selected identifiers on approval', () => {
    expect(approvalMarkAttributes(details, StatusChangeActionItemDto.KeyEnum.Approve, values)).toEqual(values);
  });

  it('should omit empty values and send no body for an empty form', () => {
    expect(approvalMarkAttributes(details, StatusChangeActionItemDto.KeyEnum.Approve, { ...values, numbersCombination: '', markDescriptorIds: [], markFrameIds: [] })).toEqual({
      charactersCombination: 'AB',
    });
    expect(
      approvalMarkAttributes(details, StatusChangeActionItemDto.KeyEnum.Approve, { charactersCombination: '  ', numbersCombination: '', markDescriptorIds: [], markFrameIds: [] }),
    ).toBeUndefined();
  });

  it.each(Object.values(StatusChangeActionItemDto.KeyEnum).filter((action) => action !== StatusChangeActionItemDto.KeyEnum.Approve))(
    'should never leak attributes to %s',
    (action) => {
      expect(approvalMarkAttributes(details, action, values)).toBeUndefined();
    },
  );

  it('should not submit stale values if the application becomes ineligible', () => {
    expect(approvalMarkAttributes({ ...details, applicationType: ApplicationType.Deletion }, StatusChangeActionItemDto.KeyEnum.Approve, values)).toBeUndefined();
  });
});
