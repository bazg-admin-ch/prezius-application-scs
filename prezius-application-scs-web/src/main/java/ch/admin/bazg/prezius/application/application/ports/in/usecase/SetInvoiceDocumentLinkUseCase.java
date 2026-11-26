package ch.admin.bazg.prezius.application.application.ports.in.usecase;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.validation.annotation.Validated;

import java.util.List;
import java.util.UUID;

@Validated
public interface SetInvoiceDocumentLinkUseCase {

    void process(@NotNull @Valid Input input);

    record Input(
            @NotNull List<@NotNull UUID> applicationIds,
            @NotBlank String invoiceDocumentLink
    ) {
    }
}
