import {
  ApplicationDetailsDto,
  ApplicationType,
  ApproveApplicationRequestDto,
  MarkImageSource,
  RegistrationDetailType,
  StatusChangeActionItemDto,
} from '../../../../modules/openapi';

type ApprovalDetails = Pick<ApplicationDetailsDto, 'applicationType' | 'registrationDetailType' | 'markImageSource'>;

export interface ApprovalMarkAttributeValues {
  charactersCombination: string;
  numbersCombination: string;
  markFrameIds: string[];
  markDescriptorIds: string[];
}

const eligibleTypes = new Set<RegistrationDetailType>([
  RegistrationDetailType.ResponsibilityMark,
  RegistrationDetailType.MeltersLicence,
  RegistrationDetailType.MeltersMark,
  RegistrationDetailType.IndividualMeltersLicence,
  RegistrationDetailType.IndividualMeltersMark,
  RegistrationDetailType.AssayerLicence,
  RegistrationDetailType.AssayersMark,
  RegistrationDetailType.CollectiveResponsibilityMark,
]);

export function isMarkAttributeApprovalEligible(details: ApprovalDetails | null | undefined): boolean {
  return (
    !!details &&
    details.applicationType === ApplicationType.NewRegistration &&
    eligibleTypes.has(details.registrationDetailType) &&
    details.markImageSource !== MarkImageSource.FromExistingRegistration
  );
}

export function approvalMarkAttributes(
  details: ApprovalDetails | null | undefined,
  action: StatusChangeActionItemDto.KeyEnum,
  values: ApprovalMarkAttributeValues,
): ApproveApplicationRequestDto | undefined {
  if (action !== StatusChangeActionItemDto.KeyEnum.Approve || !isMarkAttributeApprovalEligible(details)) {
    return undefined;
  }
  const request: ApproveApplicationRequestDto = {};
  if (values.charactersCombination.trim()) request.charactersCombination = values.charactersCombination;
  if (values.numbersCombination.trim()) request.numbersCombination = values.numbersCombination;
  if (values.markFrameIds.length) request.markFrameIds = [...values.markFrameIds];
  if (values.markDescriptorIds.length) request.markDescriptorIds = [...values.markDescriptorIds];
  return Object.keys(request).length ? request : undefined;
}
