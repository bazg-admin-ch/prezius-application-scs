package ch.admin.bazg.prezius.application.adapter.in.frontendconfig;

import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.net.URI;
import java.util.List;

/**
 * Configuration properties that will be forwarded to the UI
 *
 * @param authority Authentication server to be used.
 * @param applicationUrl URL of the application for the redirect URI after a login.
 * @param logoutRedirectUri URL to go to after a logout.
 * @param mockPams Should PAMS mock be used.
 * @param pamsEnvironment Pams Environment to be used.
 * @param tokenAwarePattern List of backend where to a token shall be send.
 * @param clientId Oidc client id
 * @param silentRenew Should silent renew be used (currently only >= REF)
 * @param systemName Default system name for authorization filter
 * @param renewUserInfoAfterTokenRenew Should new claim be submitted after token was renewed (e.g. silent renew)
 * @param tokenAwarePatterns List of backends where to a token shall be send.
 * @param useAutoLogin Whether to log in automatically
 */
@ConfigurationProperties(prefix = "frontend.auth")
@Validated
record FrontendAuthProperties(
        URI authority,
        @NotNull URI applicationUrl,
        @NotNull URI logoutRedirectUri,
        boolean mockPams,
        @NotNull String pamsEnvironment,
        List<String> tokenAwarePattern,
        @NotNull String clientId,
        boolean silentRenew,
        @NotNull String systemName,
        boolean renewUserInfoAfterTokenRenew,
        List<String> tokenAwarePatterns,
        boolean useAutoLogin
) {
}
