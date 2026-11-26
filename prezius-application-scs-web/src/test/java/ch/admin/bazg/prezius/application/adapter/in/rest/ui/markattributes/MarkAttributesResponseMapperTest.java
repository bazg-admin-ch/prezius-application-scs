package ch.admin.bazg.prezius.application.adapter.in.rest.ui.markattributes;

import ch.admin.bazg.prezius.application.api.ui.model.TranslatedItemDto;
import ch.admin.bazg.prezius.application.domain.valueobject.TranslatedMarkAttribute;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class MarkAttributesResponseMapperTest {

    private final MarkAttributesResponseMapper mapper = Mappers.getMapper(MarkAttributesResponseMapper.class);

    @Test
    void givenTranslatedAttributes_whenMapping_thenPreservesAllFieldsAndOrder() {
        final var firstId = UUID.randomUUID();
        final var secondId = UUID.randomUUID();
        final var attributes = List.of(
                new TranslatedMarkAttribute(firstId, "Baum", "tree", "arbre", "albero"),
                new TranslatedMarkAttribute(secondId, "rund", "round", "rond", "rotondo"));

        assertThat(mapper.toDtoList(attributes)).containsExactly(
                new TranslatedItemDto(firstId, "Baum", "tree", "arbre", "albero"),
                new TranslatedItemDto(secondId, "rund", "round", "rond", "rotondo"));
    }

    @Test
    void givenEmptyList_whenMapping_thenReturnsEmptyList() {
        assertThat(mapper.toDtoList(List.of())).isEmpty();
    }
}
