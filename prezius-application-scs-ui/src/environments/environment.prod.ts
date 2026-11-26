import { QdAppEnvironment } from '@quadrel-enterprise-ui/framework';
import { QdAppSetup, QdAuthConfigServerSide, QdLogLevel } from '@quadrel-enterprise-ui/auth';

export const backendServiceEndpointWithoutTrailingSlash: string = '/prezius-application';

export const appSetup: QdAppSetup = {
  production: true,
  serviceEndpoint: backendServiceEndpointWithoutTrailingSlash + '/',
};

export const authConfig: QdAuthConfigServerSide = {
  configPathSegment: 'ui-api/configuration/auth',
  clientId: 'prezius-application-ui',
  systemName: 'prezius',
  logLevel: QdLogLevel.Error,
  renewUserInfoAfterTokenRenew: true,
  silentRenew: true,
  silentRenewUrl: `${window.location.origin}/prezius-application/assets/auth/silent-renew.html`,
  useAutoLogin: true,
};

export const appEnvironment: QdAppEnvironment = {
  production: appSetup.production,
  BACKEND_SERVICE_API: appSetup.serviceEndpoint,
  CONFIGURATION_PATH: 'ui-api/configuration/auth',
};
