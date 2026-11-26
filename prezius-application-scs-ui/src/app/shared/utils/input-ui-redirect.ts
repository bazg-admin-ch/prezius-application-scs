export function buildInputUiRedirectUrl(
  baseUrl: string,
  applicationId: string,
  registrationDetailType: string,
  currentUrl: string,
  applicationBusinessId: string,
  applicationType: string,
): string {
  const backUrl: string = encodeURIComponent(btoa(currentUrl));
  return `${baseUrl}/views/application-inputs?correlationId=${applicationId}&back=${backUrl}&registrationDetailType=${registrationDetailType}&applicationBusinessId=${applicationBusinessId}&applicationType=${applicationType}`;
}
