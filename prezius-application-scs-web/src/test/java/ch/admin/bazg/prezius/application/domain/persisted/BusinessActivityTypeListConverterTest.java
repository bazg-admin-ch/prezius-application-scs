package ch.admin.bazg.prezius.application.domain.persisted;

import ch.admin.bazg.prezius.application.domain.valueobject.BusinessActivityType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BusinessActivityTypeListConverterTest {

    private final BusinessActivityTypeListConverter converter = new BusinessActivityTypeListConverter();

    // convertToDatabaseColumn

    @Test
    void convertToDatabaseColumn_whenListIsNull_thenReturnNull() {
        assertThat(converter.convertToDatabaseColumn(null)).isNull();
    }

    @Test
    void convertToDatabaseColumn_whenListIsEmpty_thenReturnNull() {
        assertThat(converter.convertToDatabaseColumn(List.of())).isNull();
    }

    @Test
    void convertToDatabaseColumn_whenListHasSingleElement_thenReturnSingleName() {
        assertThat(converter.convertToDatabaseColumn(List.of(BusinessActivityType.FACTORY))).isEqualTo("FACTORY");
    }

    @Test
    void convertToDatabaseColumn_whenListHasMultipleElements_thenReturnCommaSeparatedNames() {
        assertThat(converter.convertToDatabaseColumn(List.of(BusinessActivityType.FACTORY, BusinessActivityType.WHOLESALE, BusinessActivityType.RETAIL)))
                .isEqualTo("FACTORY,WHOLESALE,RETAIL");
    }

    // convertToEntityAttribute

    @Test
    void convertToEntityAttribute_whenDbDataIsNull_thenReturnNull() {
        assertThat(converter.convertToEntityAttribute(null)).isNull();
    }

    @Test
    void convertToEntityAttribute_whenDbDataIsBlank_thenReturnNull() {
        assertThat(converter.convertToEntityAttribute("   ")).isNull();
    }

    @Test
    void convertToEntityAttribute_whenDbDataIsEmpty_thenReturnNull() {
        assertThat(converter.convertToEntityAttribute("")).isNull();
    }

    @Test
    void convertToEntityAttribute_whenDbDataHasSingleValue_thenReturnSingleElementList() {
        assertThat(converter.convertToEntityAttribute("WORKSHOP")).containsExactly(BusinessActivityType.WORKSHOP);
    }

    @Test
    void convertToEntityAttribute_whenDbDataHasMultipleValues_thenReturnList() {
        assertThat(converter.convertToEntityAttribute("FACTORY,WHOLESALE,RETAIL"))
                .containsExactly(BusinessActivityType.FACTORY, BusinessActivityType.WHOLESALE, BusinessActivityType.RETAIL);
    }

    @Test
    void convertToEntityAttribute_whenDbDataHasValuesWithWhitespace_thenTrimAndReturnList() {
        assertThat(converter.convertToEntityAttribute("FACTORY, WHOLESALE , RETAIL"))
                .containsExactly(BusinessActivityType.FACTORY, BusinessActivityType.WHOLESALE, BusinessActivityType.RETAIL);
    }

    @Test
    void convertToEntityAttribute_whenDbDataHasUnknownValue_thenThrowException() {
        assertThatThrownBy(() -> converter.convertToEntityAttribute("UNKNOWN"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    // round-trip

    @Test
    void roundTrip_whenConvertingAllValues_thenReturnOriginalList() {
        final List<BusinessActivityType> original = List.of(BusinessActivityType.FACTORY, BusinessActivityType.WORKSHOP, BusinessActivityType.WHOLESALE, BusinessActivityType.RETAIL);
        final String dbColumn = converter.convertToDatabaseColumn(original);
        assertThat(converter.convertToEntityAttribute(dbColumn)).isEqualTo(original);
    }
}
