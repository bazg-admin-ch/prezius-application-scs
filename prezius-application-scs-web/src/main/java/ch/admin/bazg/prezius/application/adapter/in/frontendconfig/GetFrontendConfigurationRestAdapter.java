package ch.admin.bazg.prezius.application.adapter.in.frontendconfig;

import io.swagger.v3.oas.annotations.ExternalDocumentation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.info.BuildProperties;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "FrontendConfigurationController",
     description = "Serves configuration information for the frontend as specified by Quadrel-Services/QdAuth.",
     externalDocs = @ExternalDocumentation(url = "https://confluence.example.com/display/DAZUIC/Integration+der+Qd-Auth+Library"))
@RestController
@RequestMapping("/ui-api/configuration")
@RequiredArgsConstructor
@Slf4j
class GetFrontendConfigurationRestAdapter {

    @Autowired(required = false)
    private BuildProperties buildProperties;

    private final FrontendAuthProperties frontendConfigProperties;

    @GetMapping("/auth")
    public FrontendAuthConfigurationDto getConfiguration() {
        return FrontendAuthConfigurationDto.builder()
                                           .applicationUrl(frontendConfigProperties.applicationUrl().toString())
                                           .pamsEnvironment(frontendConfigProperties.pamsEnvironment())
                                           .logoutRedirectUri(frontendConfigProperties.logoutRedirectUri().toString())
                                           .mockPams(frontendConfigProperties.mockPams())
                                           .tokenAwarePatterns(frontendConfigProperties.tokenAwarePatterns())
                                           .authority(frontendConfigProperties.authority().toString())
                                           .redirectUrl(frontendConfigProperties.applicationUrl().toString())
                                           .clientId(frontendConfigProperties.clientId())
                                           .useAutoLogin(frontendConfigProperties.useAutoLogin())
                                           .build();
    }

    @GetMapping("/version")
    public String getVersion() {
        return buildProperties != null ? buildProperties.getVersion() : null;
    }

}
