package ch.admin.bazg.prezius.application.application.implementation.getmarkattributes;

import ch.admin.bazg.prezius.application.application.ports.in.query.GetMarkAttributesQuery;
import ch.admin.bazg.prezius.application.application.ports.out.external.GetMarkAttributesPort;
import ch.admin.bazg.prezius.application.common.ITBase;
import ch.admin.bazg.prezius.application.domain.valueobject.TranslatedMarkAttribute;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.client.ResourceAccessException;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

class GetMarkAttributesHandlerIT extends ITBase {

    @Autowired
    private GetMarkAttributesQuery query;

    @MockitoBean
    private GetMarkAttributesPort port;

    @Test
    void givenDifferentLists_whenGettingAttributes_thenReturnsTheCorrespondingList() {
        final var frames = List.of(new TranslatedMarkAttribute(UUID.randomUUID(), "rund", "round", "rond", "rotondo"));
        final var descriptors = List.of(new TranslatedMarkAttribute(UUID.randomUUID(), "Baum", "tree", "arbre", "albero"));
        when(port.getMarkFrames()).thenReturn(frames);
        when(port.getMarkDescriptors()).thenReturn(descriptors);

        assertThat(query.getMarkFrames()).isEqualTo(frames);
        assertThat(query.getMarkDescriptors()).isEqualTo(descriptors);
    }

    @Test
    void givenRegisterUnavailable_whenGettingAttributes_thenPropagatesFailure() {
        final var failure = new ResourceAccessException("Connection refused");
        when(port.getMarkFrames()).thenThrow(failure);
        when(port.getMarkDescriptors()).thenThrow(failure);

        assertThatThrownBy(query::getMarkFrames).isSameAs(failure);
        assertThatThrownBy(query::getMarkDescriptors).isSameAs(failure);
    }
}
