package ch.admin.bazg.prezius.application.adapter.in.rest.ui.applications;

import ch.admin.bazg.prezius.application.adapter.in.rest.ui.BusinessPartnerMapperImpl;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static ch.admin.bazg.prezius.application.common.mocks.MockProfiles.TEST;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@ActiveProfiles(TEST)
@SpringBootTest(classes = {
        GetApplicationDetailsResponseMapperImpl.class,
        RequiredDocumentMapperImpl.class,
        BusinessPartnerMapperImpl.class
})
@RequiredArgsConstructor(onConstructor_ = @Autowired)
class GetApplicationDetailsResponseMapperDocumentTypeTest {
    @Autowired
    private RequiredDocumentMapper requiredDocumentMapper;

    @Test
    void toUiApiDocumentType_nullReturnsNull() {
        assertThat(requiredDocumentMapper.toUiApiDocumentType(null)).isNull();
    }

    @ParameterizedTest
    @CsvSource({
            "EXTRACT_OF_COMMERCIAL_REGISTER,EXTRACT_OF_COMMERCIAL_REGISTER",
            "MARK_IMAGE,MARK_IMAGE",
            "PHYSICAL_MARK_IMAGE,PHYSICAL_MARK_IMAGE",
            "APPLICATION_FORM,APPLICATION_FORM",
            "PROOFS_APPLICATION_FORM,PROOFS_APPLICATION_FORM"
    })
    void toUiApiDocumentType_mapsValidValues(
            final ch.admin.bazg.prezius.common.domain.documents.DocumentType domainType,
            final ch.admin.bazg.prezius.application.api.ui.model.DocumentType expectedUiApiType) {
        assertThat(requiredDocumentMapper.toUiApiDocumentType(domainType)).isEqualTo(expectedUiApiType);
    }

    @ParameterizedTest
    @EnumSource(value = ch.admin.bazg.prezius.common.domain.documents.DocumentType.class,
                names = {"EXTRACT_OF_COMMERCIAL_REGISTER", "MARK_IMAGE", "PHYSICAL_MARK_IMAGE", "APPLICATION_FORM", "PROOFS_APPLICATION_FORM"},
                mode = EnumSource.Mode.EXCLUDE)
    void toUiApiDocumentType_invalidThrows(final ch.admin.bazg.prezius.common.domain.documents.DocumentType domainType) {
        assertThatThrownBy(() -> requiredDocumentMapper.toUiApiDocumentType(domainType))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining(domainType.name());
    }
}
