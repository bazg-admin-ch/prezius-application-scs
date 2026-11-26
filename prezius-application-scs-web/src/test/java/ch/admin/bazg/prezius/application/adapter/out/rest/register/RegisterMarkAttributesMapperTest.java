package ch.admin.bazg.prezius.application.adapter.out.rest.register;

import ch.admin.bazg.prezius.application.domain.valueobject.TranslatedMarkAttribute;
import ch.admin.bazg.prezius.register.publicapi.client.model.TranslatedItemDto;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class RegisterMarkAttributesMapperTest {

    private final RegisterMarkAttributesMapper mapper = Mappers.getMapper(RegisterMarkAttributesMapper.class);

    @Test
    void givenTranslatedItems_whenMapping_thenPreservesAllFieldsAndOrder() {
        final var firstId = UUID.randomUUID();
        final var secondId = UUID.randomUUID();
        final var first = new TranslatedItemDto().id(firstId).de("Baum").en("tree").fr("arbre").it("albero");
        final var second = new TranslatedItemDto().id(secondId).de("rund").en("round").fr("rond").it("rotondo");

        assertThat(mapper.toAttributes(List.of(first, second))).containsExactly(
                new TranslatedMarkAttribute(firstId, "Baum", "tree", "arbre", "albero"),
                new TranslatedMarkAttribute(secondId, "rund", "round", "rond", "rotondo"));
    }

    @Test
    void givenEmptyList_whenMapping_thenReturnsEmptyList() {
        assertThat(mapper.toAttributes(List.of())).isEmpty();
    }
}
