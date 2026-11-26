package ch.admin.bazg.prezius.application.adapter.in.rest.ui.qdfilterv2;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.ToString;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * IMPORTANT: Delete as soon as quadrel has published an update for the new format!!! https://jira.example.com/browse/DAZUIC-3906
 * QdFilterV2 represents the new filter format sent from the UI as a JSON array:
 * [{ "category": "status", "items": ["ACTIVE"] }, { "category": "registrationNumber", "items": ["123"] }]
 */
@ToString
@JsonIgnoreProperties(ignoreUnknown = true)
public class QdFilterV2 {

    @Getter
    private final List<FilterCategory> categories;
    @Getter
    private final String uid;

    @JsonCreator
    public QdFilterV2(
            @JsonProperty("categories") List<FilterCategory> categories,
            @JsonProperty("uid") String uid) {
        this.categories = categories != null ? categories : Collections.emptyList();
        this.uid = uid;
    }


    /**
     * Get a filter category by its name
     * 
     * @param categoryName the name of the category
     * @return Optional containing the category if found, empty otherwise
     */
    public Optional<FilterCategory> getCategory(final String categoryName) {
        return categories.stream()
                .filter(category -> categoryName.equals(category.getCategory()))
                .findFirst();
    }

    /**
     * Filter category class representing a single filter category with its items
     */
    @Getter
    @ToString
    public static class FilterCategory {
        private final String category;
        private final List<String> items;

        @JsonCreator
        public FilterCategory(
                @JsonProperty("category") String category,
                @JsonProperty("items") List<String> items) {
            this.category = category;
            this.items = items != null ? items : Collections.emptyList();
        }

        /**
         * Get the first item in the items list if available
         * 
         * @return Optional containing the first item if available, empty otherwise
         */
        public Optional<String> getFirstItem() {
            return items.isEmpty() ? Optional.empty() : Optional.of(items.get(0));
        }
    }
}
