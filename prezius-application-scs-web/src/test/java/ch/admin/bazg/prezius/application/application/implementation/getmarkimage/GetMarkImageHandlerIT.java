package ch.admin.bazg.prezius.application.application.implementation.getmarkimage;

import ch.admin.bazg.prezius.application.application.ports.in.query.GetMarkImageQuery;
import ch.admin.bazg.prezius.application.application.ports.out.external.GetMarkImagePort;
import ch.admin.bazg.prezius.application.common.ITBase;
import ch.admin.bazg.prezius.application.domain.exception.MarkImageNotFoundException;
import ch.admin.bazg.prezius.application.domain.valueobject.MarkImage;
import jakarta.validation.ConstraintViolationException;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@RequiredArgsConstructor(onConstructor_ = @Autowired)
class GetMarkImageHandlerIT extends ITBase {

    private final GetMarkImageQuery handlerUnderTest;

    @MockitoBean
    private GetMarkImagePort getMarkImagePort;

    @Test
    void whenMarkImageExists_thenReturnMarkImageOfPort() {
        final var applicationId = UUID.randomUUID();
        final var markImage = new MarkImage(new byte[]{1, 2, 3}, "image/png");
        when(getMarkImagePort.getMarkImage(applicationId)).thenReturn(markImage);

        final var result = handlerUnderTest.getMarkImage(applicationId);

        assertThat(result).isEqualTo(markImage);
        verify(getMarkImagePort).getMarkImage(applicationId);
    }

    @Test
    void whenMarkImageDoesNotExist_thenPropagateMarkImageNotFoundException() {
        final var applicationId = UUID.randomUUID();
        when(getMarkImagePort.getMarkImage(applicationId)).thenThrow(new MarkImageNotFoundException(applicationId));

        assertThatThrownBy(() -> handlerUnderTest.getMarkImage(applicationId))
                .isInstanceOf(MarkImageNotFoundException.class);
    }

    @Test
    void whenApplicationIdIsNull_thenConstraintViolationExceptionThrown() {
        assertThatThrownBy(() -> handlerUnderTest.getMarkImage(null))
                .isInstanceOf(ConstraintViolationException.class)
                .satisfies(ex -> assertThat(((ConstraintViolationException) ex).getConstraintViolations())
                        .extracting(v -> v.getPropertyPath().toString())
                        .containsExactly("getMarkImage.applicationId"));
    }
}
