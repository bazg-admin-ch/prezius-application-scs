package ch.admin.bazg.prezius.application.domain.valueobject;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class MarkImageTest {

    @Test
    void givenEqualImagesWithDifferentByteArrayInstances_whenCompared_thenEqualWithSameHashCode() {
        final var first = new MarkImage(new byte[]{1, 2, 3}, "image/png");
        final var second = new MarkImage(new byte[]{1, 2, 3}, "image/png");

        assertThat(first).isEqualTo(second);
        assertThat(first.hashCode()).isEqualTo(second.hashCode());
    }

    @Test
    void givenDifferentByteArrayContents_whenCompared_thenNotEqual() {
        final var first = new MarkImage(new byte[]{1, 2, 3}, "image/png");
        final var second = new MarkImage(new byte[]{1, 2, 4}, "image/png");

        assertThat(first).isNotEqualTo(second);
    }

    @Test
    void givenImage_whenConvertedToString_thenIncludesByteArrayContents() {
        final var markImage = new MarkImage(new byte[]{1, 2, 3}, "image/png");

        assertThat(markImage.toString()).contains("content=[1, 2, 3]");
    }
}
