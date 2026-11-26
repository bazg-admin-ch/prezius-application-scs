import { QdAppSetup, QdAuthConfigServerSide, QdLogLevel } from '@quadrel-enterprise-ui/auth';
import { QdAppEnvironment } from '@quadrel-enterprise-ui/framework';

export const backendServiceEndpointWithoutTrailingSlash: string = 'http://localhost:8097/prezius-application';

export const appSetup: QdAppSetup = {
  production: false,
  serviceEndpoint: backendServiceEndpointWithoutTrailingSlash + '/',
};

export const authConfig: QdAuthConfigServerSide = {
  configPathSegment: 'ui-api/configuration/auth',
  clientId: 'prezius-application-ui',
  systemName: 'prezius',
  logLevel: QdLogLevel.Debug,
  renewUserInfoAfterTokenRenew: true,
  silentRenew: true,
  silentRenewUrl: `${window.location.origin}/assets/auth/silent-renew.html`,
  useAutoLogin: false,
};

export const appEnvironment: QdAppEnvironment = {
  production: appSetup.production,
  BACKEND_SERVICE_API: appSetup.serviceEndpoint,
  CONFIGURATION_PATH: 'ui-api/configuration/auth',
};
