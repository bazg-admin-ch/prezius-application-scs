package ch.admin.bazg.prezius.application.domain.persisted;

import ch.admin.bazg.prezius.application.domain.valueobject.BusinessActivityType;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.util.Arrays;
import java.util.List;

@Converter
class BusinessActivityTypeListConverter implements AttributeConverter<List<BusinessActivityType>, String> {

    @Override
    public String convertToDatabaseColumn(final List<BusinessActivityType> types) {
        if (types == null || types.isEmpty()) {
            return null;
        }
        return types.stream().map(Enum::name).reduce((a, b) -> a + "," + b).orElse(null);
    }

    @Override
    public List<BusinessActivityType> convertToEntityAttribute(final String dbData) {
        if (dbData == null || dbData.isBlank()) {
            return null;
        }
        return Arrays.stream(dbData.split(","))
                     .map(String::trim)
                     .filter(s -> !s.isEmpty())
                     .map(BusinessActivityType::valueOf)
                     .toList();
    }
}
