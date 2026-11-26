package ch.admin.bazg.prezius.application.domain.persisted;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

class MarkAttributesTest {

    @Test
    void givenEmptyValues_whenCapturing_thenNoEmbeddedAttributesAreCreated() {
        assertThat(MarkAttributes.of(null, null, null, null)).isNull();
        assertThat(MarkAttributes.of("  ", "", List.of(), List.of())).isNull();
    }

    @Test
    void givenPartialValues_whenCapturing_thenPreservesTextAndCopiesSelections() {
        final var ids = new ArrayList<>(List.of(UUID.randomUUID()));
        final var attributes = MarkAttributes.of(null, "0012", ids, null);
        ids.clear();
        assertThat(attributes.getCharactersCombination()).isNull();
        assertThat(attributes.getNumbersCombination()).isEqualTo("0012");
        assertThat(attributes.getMarkFrameIds()).hasSize(1);
        assertThat(attributes.getMarkDescriptorIds()).isNull();
    }

    @Test
    void givenMultipleIds_whenConvertingToCsvAndBack_thenPreservesOrderAndAllValues() {
        final var converter = new UuidListConverter();
        final var ids = IntStream.range(0, 10).mapToObj(index -> UUID.randomUUID()).toList();
        final var stored = converter.convertToDatabaseColumn(ids);
        assertThat(stored.length()).isGreaterThan(255);
        assertThat(converter.convertToEntityAttribute(stored)).containsExactlyElementsOf(ids);
        assertThat(converter.convertToDatabaseColumn(List.of())).isNull();
        assertThat(converter.convertToEntityAttribute(null)).isNull();
        assertThat(converter.convertToEntityAttribute(" ")).isNull();
    }
}
