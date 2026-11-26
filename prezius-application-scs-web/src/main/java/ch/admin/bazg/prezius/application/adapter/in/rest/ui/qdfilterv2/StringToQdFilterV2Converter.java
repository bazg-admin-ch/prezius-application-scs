package ch.admin.bazg.prezius.application.adapter.in.rest.ui.qdfilterv2;

import tools.jackson.databind.ObjectMapper;
import org.springframework.core.convert.converter.Converter;
import org.springframework.stereotype.Component;

@Component
public class StringToQdFilterV2Converter implements Converter<String, QdFilterV2> {
    private final ObjectMapper objectMapper;

    public StringToQdFilterV2Converter(final ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public QdFilterV2 convert(final String source) {
        if (source == null) {
            return null;
        }
        try {
            return objectMapper.readValue(source, QdFilterV2.class);
        } catch (final Exception e) {
            throw new IllegalArgumentException("Failed to convert filter parameter", e);
        }
    }
}
