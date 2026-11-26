package ch.admin.bazg.prezius.application.domain.persisted;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.UUID;

@Embeddable
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class MarkAttributes {

    @Column(length = 255)
    private String charactersCombination;
    @Column(length = 255)
    private String numbersCombination;
    @Convert(converter = UuidListConverter.class)
    @Column(columnDefinition = "text")
    private List<UUID> markFrameIds;
    @Convert(converter = UuidListConverter.class)
    @Column(columnDefinition = "text")
    private List<UUID> markDescriptorIds;

    public static MarkAttributes of(final String characters, final String numbers,
                                    final List<UUID> frames, final List<UUID> descriptors) {
        final String lettersValue = characters == null || characters.isBlank() ? null : characters;
        final String numbersValue = numbers == null || numbers.isBlank() ? null : numbers;
        final List<UUID> frameValues = frames == null || frames.isEmpty() ? null : List.copyOf(frames);
        final List<UUID> descriptorValues = descriptors == null || descriptors.isEmpty() ? null : List.copyOf(descriptors);
        if (lettersValue == null && numbersValue == null && frameValues == null && descriptorValues == null) {
            return null;
        }
        return new MarkAttributes(lettersValue, numbersValue, frameValues, descriptorValues);
    }
}
