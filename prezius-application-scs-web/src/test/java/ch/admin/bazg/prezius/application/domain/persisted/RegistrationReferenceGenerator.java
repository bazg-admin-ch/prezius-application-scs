package ch.admin.bazg.prezius.application.domain.persisted;

import ch.admin.bazg.prezius.common.domain.register.MarkType;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.UUID;
import java.util.function.UnaryOperator;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class RegistrationReferenceGenerator {

    public static RegistrationReference generate() {
        return generate(null);
    }

    public static RegistrationReference generate(final UnaryOperator<RegistrationReference.RegistrationReferenceBuilder> decorator) {
        final var businessPartner = BusinessPartnerGenerator.generate();
        final var registrationReference = RegistrationReference.createNew(
                UUID.randomUUID(), UUID.randomUUID().toString(), MarkType.RESPONSIBILITY_MARK,
                LocalDate.now().minusMonths(1), LocalDate.now(), LocalDate.now().plusYears(1), true,
                businessPartner, null);
        if (decorator != null) {
            return decorator.apply(registrationReference.toBuilder()).build();
        }
        return registrationReference;
    }
}
