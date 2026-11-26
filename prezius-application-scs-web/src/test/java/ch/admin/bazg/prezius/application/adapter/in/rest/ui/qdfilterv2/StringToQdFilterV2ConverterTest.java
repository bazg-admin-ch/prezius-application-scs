package ch.admin.bazg.prezius.application.adapter.in.rest.ui.qdfilterv2;

import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class StringToQdFilterV2ConverterTest {

    private StringToQdFilterV2Converter converter;

    @BeforeEach
    void setUp() {
        final ObjectMapper objectMapper = new ObjectMapper();
        converter = new StringToQdFilterV2Converter(objectMapper);
    }

    @Test
    void convert_validJson_returnsQdFilterV2() {
        final String json = """
                {
                  "uid": "abc-123",
                  "categories": [
                    { "category": "status", "items": ["ACTIVE", "INACTIVE"] },
                    { "category": "registrationNumber", "items": ["123"] }
                  ]
                }
                """;

        final QdFilterV2 result = converter.convert(json);

        assertThat(result).isNotNull();
        assertThat(result.getUid()).isEqualTo("abc-123");
        assertThat(result.getCategories().size()).isEqualTo(2);

        final Optional<QdFilterV2.FilterCategory> statusCategory = result.getCategory("status");
        assertThat(statusCategory).isPresent();
        assertThat(statusCategory.get().getFirstItem().orElse(null)).isEqualTo("ACTIVE");
    }

    @Test
    void convert_invalidJson_throwsException() {
        final String invalidJson = "{this is not valid json}";

        final IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            converter.convert(invalidJson);
        });

        assertThat(exception.getMessage()).contains("Failed to convert filter parameter");
    }
}
