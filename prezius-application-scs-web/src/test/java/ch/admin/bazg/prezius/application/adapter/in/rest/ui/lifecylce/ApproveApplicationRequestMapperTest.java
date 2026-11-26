package ch.admin.bazg.prezius.application.adapter.in.rest.ui.lifecylce;

import ch.admin.bazg.prezius.application.api.ui.model.ApproveApplicationRequestDto;
import ch.admin.bazg.prezius.application.application.ports.in.usecase.ApproveApplicationUseCase;
import ch.admin.bazg.prezius.common.domain.register.RegistrationType;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class ApproveApplicationRequestMapperTest {

    private final ApproveApplicationRequestMapper mapper = Mappers.getMapper(ApproveApplicationRequestMapper.class);

    @Test
    void givenAttributes_whenMapping_thenPreservesAllFieldsAndListOrder() {
        final var applicationId = UUID.randomUUID();
        final var allowedTypes = List.of(RegistrationType.MARK, RegistrationType.LICENCE);
        final var frameIds = List.of(UUID.randomUUID(), UUID.randomUUID());
        final var descriptorIds = List.of(UUID.randomUUID(), UUID.randomUUID());
        final var attributes = new ApproveApplicationRequestDto()
                .charactersCombination("AB")
                .numbersCombination("0012")
                .markFrameIds(frameIds)
                .markDescriptorIds(descriptorIds);

        assertThat(mapper.toInput(applicationId, allowedTypes, attributes)).isEqualTo(
                new ApproveApplicationUseCase.Input(applicationId, allowedTypes, "AB", "0012", frameIds, descriptorIds));
    }

    @Test
    void givenNoRequestBody_whenMapping_thenPreservesApprovalContextWithoutAttributes() {
        final var applicationId = UUID.randomUUID();
        final var allowedTypes = List.of(RegistrationType.LICENCE);

        assertThat(mapper.toInput(applicationId, allowedTypes, null)).isEqualTo(
                new ApproveApplicationUseCase.Input(applicationId, allowedTypes));
    }

    @Test
    void givenPartialAttributes_whenMapping_thenPreservesMissingValuesAndEmptyLists() {
        final var applicationId = UUID.randomUUID();
        final var allowedTypes = List.of(RegistrationType.MARK);
        final var attributes = new ApproveApplicationRequestDto().charactersCombination("AB");

        assertThat(mapper.toInput(applicationId, allowedTypes, attributes)).isEqualTo(
                new ApproveApplicationUseCase.Input(applicationId, allowedTypes, "AB", null, List.of(), List.of()));
    }
}
