package ch.admin.bazg.prezius.application.adapter.in.rest.ui;

import ch.admin.bazg.prezius.application.api.ui.model.BusinessPartnerDto;
import ch.admin.bazg.prezius.application.domain.persisted.BusinessPartner;
import ch.admin.bazg.prezius.application.domain.persisted.BusinessPartnerGenerator;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static ch.admin.bazg.prezius.application.common.mocks.MockProfiles.TEST;
import static org.assertj.core.api.Assertions.assertThat;

@ActiveProfiles(TEST)
@SpringBootTest(classes = {
        BusinessPartnerMapperImpl.class
})
@RequiredArgsConstructor(onConstructor_ = @Autowired)
class BusinessPartnerMapperTest {

    private final BusinessPartnerMapper mapper;

    @Test
    void toDto_mapsAllFieldsCorrectly() {
        final BusinessPartner bp = BusinessPartnerGenerator.generate();

        final BusinessPartnerDto result = mapper.toDto(bp);

        assertThat(result.getId()).isEqualTo(bp.getId());
        assertThat(result.getName()).isEqualTo(bp.getName());
        assertThat(result.getAddressStreet()).isEqualTo(bp.getAddressStreet());
        assertThat(result.getZipCode()).isEqualTo(bp.getAddressZipCode());
        assertThat(result.getCity()).isEqualTo(bp.getAddressCity());
        assertThat(result.getPhoneNumber()).isEqualTo(bp.getPhoneNumber());
        assertThat(result.getEmail()).isEqualTo(bp.getEmail());
        assertThat(result.getAddressCountry()).isEqualTo(bp.getAddressCountry());
    }

    @Test
    void toDtoList_mapsAllFieldsCorrectly() {
        final BusinessPartner bp = BusinessPartnerGenerator.generate();
        final List<BusinessPartner> entities = List.of(bp);

        final List<BusinessPartnerDto> dtos = mapper.toDtoList(entities);

        assertThat(dtos).hasSize(1);
        final BusinessPartnerDto dto = dtos.getFirst();
        assertThat(dto.getId()).isEqualTo(bp.getId());
        assertThat(dto.getName()).isEqualTo(bp.getName());
        assertThat(dto.getAddressStreet()).isEqualTo(bp.getAddressStreet());
        assertThat(dto.getZipCode()).isEqualTo(bp.getAddressZipCode());
        assertThat(dto.getCity()).isEqualTo(bp.getAddressCity());
        assertThat(dto.getPhoneNumber()).isEqualTo(bp.getPhoneNumber());
        assertThat(dto.getEmail()).isEqualTo(bp.getEmail());
        assertThat(dto.getAddressCountry()).isEqualTo(bp.getAddressCountry());
    }
}

