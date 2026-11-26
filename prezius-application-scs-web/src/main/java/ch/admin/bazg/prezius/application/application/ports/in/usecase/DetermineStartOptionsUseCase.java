package ch.admin.bazg.prezius.application.application.ports.in.usecase;

import ch.admin.bazg.prezius.application.domain.valueobject.startoption.StartOptionAssessment;
import jakarta.validation.constraints.NotBlank;
import org.springframework.validation.annotation.Validated;

import java.util.List;

@Validated
public interface DetermineStartOptionsUseCase {

    List<StartOptionAssessment> process(@NotBlank String businessPartnerId);
}
