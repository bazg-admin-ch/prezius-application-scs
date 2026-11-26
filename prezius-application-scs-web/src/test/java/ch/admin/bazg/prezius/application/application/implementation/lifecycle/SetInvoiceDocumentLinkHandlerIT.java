package ch.admin.bazg.prezius.application.application.implementation.lifecycle;

import ch.admin.bazg.prezius.application.application.ports.in.usecase.SetInvoiceDocumentLinkUseCase.Input;
import ch.admin.bazg.prezius.application.common.ITBase;
import ch.admin.bazg.prezius.application.domain.exception.ApplicationNotFoundException;
import ch.admin.bazg.prezius.application.domain.persisted.ApplicationGenerator;
import jakarta.validation.ConstraintViolationException;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@RequiredArgsConstructor(onConstructor_ = @Autowired)
class SetInvoiceDocumentLinkHandlerIT extends ITBase {

    private final SetInvoiceDocumentLinkHandler handlerUnderTest;

    @Test
    void whenInvoiceDocumentLinkSet_thenLinkSavedToApplication() {
        final var application = storageHelper.store(ApplicationGenerator.generate());
        final var documentLink = "https://example.com/invoice.pdf";
        final var input = new Input(List.of(application.getId()), documentLink);

        handlerUnderTest.process(input);

        final var foundApplication = applicationRepository.findById(application.getId()).orElseThrow();
        assertThat(foundApplication.getInvoiceDocumentLink()).isEqualTo(documentLink);
    }

    @Test
    void whenInvoiceDocumentLinkAlreadyExists_thenLinkOverwritten() {
        final var oldLink = "https://example.com/old-invoice.pdf";
        final var application = storageHelper.store(ApplicationGenerator.generate(a -> a.invoiceDocumentLink(oldLink)));
        final var newLink = "https://example.com/new-invoice.pdf";
        final var input = new Input(List.of(application.getId()), newLink);

        handlerUnderTest.process(input);

        final var foundApplication = applicationRepository.findById(application.getId()).orElseThrow();
        assertThat(foundApplication.getInvoiceDocumentLink()).isEqualTo(newLink);
    }

    @Test
    void whenMultipleApplicationIds_thenAllLinksUpdated() {
        final var app1 = storageHelper.store(ApplicationGenerator.generate());
        final var app2 = storageHelper.store(ApplicationGenerator.generate());
        final var documentLink = "https://example.com/invoice.pdf";
        final var input = new Input(List.of(app1.getId(), app2.getId()), documentLink);

        handlerUnderTest.process(input);

        final var foundApp1 = applicationRepository.findById(app1.getId()).orElseThrow();
        assertThat(foundApp1.getInvoiceDocumentLink()).isEqualTo(documentLink);

        final var foundApp2 = applicationRepository.findById(app2.getId()).orElseThrow();
        assertThat(foundApp2.getInvoiceDocumentLink()).isEqualTo(documentLink);
    }

    @Test
    void whenApplicationDoesNotExist_thenApplicationNotFoundExceptionThrown() {
        final var nonExistentApplicationId = UUID.randomUUID();
        final var documentLink = "https://example.com/invoice.pdf";
        final var input = new Input(List.of(nonExistentApplicationId), documentLink);

        assertThatThrownBy(() -> handlerUnderTest.process(input))
                .isInstanceOf(ApplicationNotFoundException.class);
    }

    @Test
    void whenApplicationIdsIsNull_thenConstraintViolationExceptionThrown() {
        final var documentLink = "https://example.com/invoice.pdf";
        final var input = new Input(null, documentLink);

        assertThatThrownBy(() -> handlerUnderTest.process(input))
                .isInstanceOf(ConstraintViolationException.class);
    }

    @Test
    void whenInvoiceDocumentLinkIsNull_thenConstraintViolationExceptionThrown() {
        final var input = new Input(List.of(UUID.randomUUID()), null);

        assertThatThrownBy(() -> handlerUnderTest.process(input))
                .isInstanceOf(ConstraintViolationException.class);
    }

    @Test
    void whenInvoiceDocumentLinkIsBlank_thenConstraintViolationExceptionThrown() {
        final var input = new Input(List.of(UUID.randomUUID()), "   ");

        assertThatThrownBy(() -> handlerUnderTest.process(input))
                .isInstanceOf(ConstraintViolationException.class);
    }
}
