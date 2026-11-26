import { buildInputUiRedirectUrl } from './input-ui-redirect';

describe('buildInputUiRedirectUrl', (): void => {
  it('should build the redirect url with correlationId, back, registrationDetailType, applicationBusinessId and applicationType query params', (): void => {
    const result: string = buildInputUiRedirectUrl(
      'https://input-scs.example.com',
      'application-id-123',
      'PURCHASE_LICENCE',
      'https://application.example.com/detail',
      'BID-456',
      'NEW_REGISTRATION',
    );

    const expectedBackUrl: string = encodeURIComponent(btoa('https://application.example.com/detail'));
    expect(result).toBe(
      `https://input-scs.example.com/views/application-inputs?correlationId=application-id-123&back=${expectedBackUrl}&registrationDetailType=PURCHASE_LICENCE&applicationBusinessId=BID-456&applicationType=NEW_REGISTRATION`,
    );
  });

  it('should encode the current url as base64 in the back query param', (): void => {
    const result: string = buildInputUiRedirectUrl(
      'https://input-scs.example.com',
      'application-id-123',
      'ADDITIONAL_LICENCE_FOR_TRADING_IN_BANKING',
      'https://app/?a=1&b=2',
      'BID-456',
      'RENEWAL',
    );

    expect(result).toContain(encodeURIComponent(btoa('https://app/?a=1&b=2')));
  });
});
