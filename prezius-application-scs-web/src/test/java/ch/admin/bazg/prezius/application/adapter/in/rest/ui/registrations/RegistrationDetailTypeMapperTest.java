package ch.admin.bazg.prezius.application.adapter.in.rest.ui.registrations;

import ch.admin.bazg.prezius.application.api.ui.model.RegistrationDetailType;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static ch.admin.bazg.prezius.application.common.mocks.MockProfiles.TEST;
import static org.assertj.core.api.Assertions.assertThat;

@ActiveProfiles(TEST)
@SpringBootTest(classes = {RegistrationDetailTypeMapperImpl.class})
@RequiredArgsConstructor(onConstructor_ = @Autowired)
class RegistrationDetailTypeMapperTest {

    @ParameterizedTest
    @EnumSource(RegistrationDetailType.class)
    void toDomain_whenCalled_thenReturnRightType(RegistrationDetailType type) {
        final var mappedType = RegistrationDetailTypeMapper.toDomain(type);

        assertThat(mappedType.getName()).isEqualTo(type.name());
    }


    @Test
    void toDomain_whenTypeIsNull_thenReturnNull() {
        assertThat(RegistrationDetailTypeMapper.toDomain(null)).isNull();
    }
}