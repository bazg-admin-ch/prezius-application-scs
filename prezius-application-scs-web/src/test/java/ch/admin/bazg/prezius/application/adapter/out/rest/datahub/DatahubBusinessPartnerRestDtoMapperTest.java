package ch.admin.bazg.prezius.application.adapter.out.rest.datahub;

import ch.admin.bazg.prezius.application.domain.persisted.BusinessPartner;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static ch.admin.bazg.prezius.application.common.mocks.MockProfiles.TEST;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

@ActiveProfiles(TEST)
@SpringBootTest(classes = {DatahubBusinessPartnerRestDtoMapperImpl.class})
@RequiredArgsConstructor(onConstructor_ = @Autowired)
class DatahubBusinessPartnerRestDtoMapperTest {

    private final DatahubBusinessPartnerRestDtoMapper mapperUnderTest;

    private static final String EMK_CODE = "ZKH16";

    @Test
    void toModel_whenValidBp_thenBpMappedCorrectly() {
        final DatahubBusinessPartnerRestDto businessPartnerRestDto = new DatahubBusinessPartnerRestDto(
                "testId",
                "2",
                null,
                new DatahubBusinessPartnerRestDto.CompanyRestDto("TestCompany"),
                new DatahubBusinessPartnerRestDto.AddressRestDto("street", "number", "zip", "city", "country"),
                "phoneNumber",
                "email",
                "de",
                List.of(new DatahubBusinessPartnerRestDto.RoleRestDto(EMK_CODE))
        );
        final BusinessPartner mappedBusinessPartner = mapperUnderTest.toModel(businessPartnerRestDto);
        assertThat(mappedBusinessPartner.getId()).isEqualTo("testId");
        assertThat(mappedBusinessPartner.getName()).isEqualTo("TestCompany");
        assertThat(mappedBusinessPartner.getAddressStreet()).isEqualTo("street");
        assertThat(mappedBusinessPartner.getAddressNumber()).isEqualTo("number");
        assertThat(mappedBusinessPartner.getAddressZipCode()).isEqualTo("zip");
        assertThat(mappedBusinessPartner.getAddressCity()).isEqualTo("city");
        assertThat(mappedBusinessPartner.getAddressCountry()).isEqualTo("country");
        assertThat(mappedBusinessPartner.getPhoneNumber()).isEqualTo("phoneNumber");
        assertThat(mappedBusinessPartner.getEmail()).isEqualTo("email");
        assertThat(mappedBusinessPartner.getCorrespondenceLanguage()).isEqualTo("de");
    }

    @Test
    void toModel_whenBusinessPartnerTypeIs1_thenGetNameFromPerson() {
        final DatahubBusinessPartnerRestDto businessPartnerRestDto = new DatahubBusinessPartnerRestDto(
                "testId",
                "1",
                new DatahubBusinessPartnerRestDto.PersonRestDto("first", "last"),
                null,
                new DatahubBusinessPartnerRestDto.AddressRestDto("street", "number", "zip", "city", "country"),
                "phoneNumber",
                "email",
                "de",
                List.of(new DatahubBusinessPartnerRestDto.RoleRestDto(EMK_CODE))
        );
        final BusinessPartner mappedBusinessPartner = mapperUnderTest.toModel(businessPartnerRestDto);
        assertThat(mappedBusinessPartner.getName()).isEqualTo("first last");
    }

    @Test
    void toModel_whenBusinessPartnerTypeIsNotPersonOrCompany_thenThrowException() {
        final DatahubBusinessPartnerRestDto businessPartnerRestDto = new DatahubBusinessPartnerRestDto(
                "testId",
                "8",
                new DatahubBusinessPartnerRestDto.PersonRestDto("first", "last"),
                null,
                new DatahubBusinessPartnerRestDto.AddressRestDto("street", "number", "zip", "city", "country"),
                "phoneNumber",
                "email",
                "de",
                List.of(new DatahubBusinessPartnerRestDto.RoleRestDto(EMK_CODE))
        );

        assertThrows(IllegalStateException.class, () -> mapperUnderTest.toModel(businessPartnerRestDto));
    }

    @Test
    void toModel_whenBusinessPartnerTypeIs1ButPersonIsNull_thenSetNameToEmpty() {
        final DatahubBusinessPartnerRestDto businessPartnerRestDto = new DatahubBusinessPartnerRestDto(
                "testId",
                "1",
                null,
                null,
                new DatahubBusinessPartnerRestDto.AddressRestDto("street", "number", "zip", "city", "country"),
                "phoneNumber",
                "email",
                "de",
                List.of(new DatahubBusinessPartnerRestDto.RoleRestDto(EMK_CODE))
        );
        final BusinessPartner mappedBusinessPartner = mapperUnderTest.toModel(businessPartnerRestDto);
        assertThat(mappedBusinessPartner.getName()).isEmpty();
    }

    @Test
    void toModel_whenBusinessPartnerTypeIs2ButCompanyIsNull_thenSetNameToEmpty() {
        final DatahubBusinessPartnerRestDto businessPartnerRestDto = new DatahubBusinessPartnerRestDto(
                "testId",
                "2",
                null,
                null,
                new DatahubBusinessPartnerRestDto.AddressRestDto("street", "number", "zip", "city", "country"),
                "phoneNumber",
                "email",
                "de",
                List.of(new DatahubBusinessPartnerRestDto.RoleRestDto(EMK_CODE))
        );
        final BusinessPartner mappedBusinessPartner = mapperUnderTest.toModel(businessPartnerRestDto);
        assertThat(mappedBusinessPartner.getName()).isEmpty();
    }
}
