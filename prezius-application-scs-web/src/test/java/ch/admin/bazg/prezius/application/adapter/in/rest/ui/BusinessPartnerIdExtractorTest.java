package ch.admin.bazg.prezius.application.adapter.in.rest.ui;

import ch.admin.bazg.prezius.common.authorization.AuthorizationInfo;
import ch.admin.bazg.prezius.common.authorization.PreziusAuthorizationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BusinessPartnerIdExtractorTest {

    @Mock
    private PreziusAuthorizationService preziusAuthorizationService;

    @InjectMocks
    private BusinessPartnerIdExtractor extractorUnderTest;

    @Test
    void whenAuthorizationInfoHasExactlyOneBusinessPartner_thenReturnIt() {
        final var businessPartnerId = "123";
        final var resource = "myResource";
        final var operation = "myOperation";
        when(preziusAuthorizationService.generateAuthorizationInfo(resource, operation)).thenReturn(AuthorizationInfo.asBusinessPartner(businessPartnerId));

        final var result = extractorUnderTest.extractSingleBusinessPartnerIdOrThrow(resource, operation);

        assertThat(result).isEqualTo(businessPartnerId);
    }

    @Test
    void whenAuthorizationInfoHasTwoBusinessPartners_thenThrowException() {
        when(preziusAuthorizationService.generateAuthorizationInfo(any(), any())).thenReturn(new AuthorizationInfo(false, List.of("123", "456"), List.of()));

        assertThrows(AccessDeniedException.class, () -> extractorUnderTest.extractSingleBusinessPartnerIdOrThrow("resource", "operation"));
    }

    @Test
    void whenAuthorizationInfoHasNoBusinessPartners_thenThrowException() {
        when(preziusAuthorizationService.generateAuthorizationInfo(any(), any())).thenReturn(new AuthorizationInfo(false, List.of(), List.of()));

        assertThrows(AccessDeniedException.class, () -> extractorUnderTest.extractSingleBusinessPartnerIdOrThrow("resource", "operation"));
    }

    @Test
    void whenAuthorizationBpsAreNull_thenThrowException() {
        when(preziusAuthorizationService.generateAuthorizationInfo(any(), any())).thenReturn(new AuthorizationInfo(false, null, List.of()));

        assertThrows(AccessDeniedException.class, () -> extractorUnderTest.extractSingleBusinessPartnerIdOrThrow("resource", "operation"));
    }

}