package ch.admin.bazg.prezius.application.domain.persisted;

import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStatus;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationType;
import ch.admin.bazg.prezius.application.domain.valueobject.MarkImageSourceType;
import ch.admin.bazg.prezius.common.domain.register.MarkType;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.function.UnaryOperator;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class ApplicationGenerator {

    public static Application generate() {
        return generate(null);
    }

    public static Application generate(final UnaryOperator<Application.ApplicationBuilder> decorator) {
        final var businessPartner = BusinessPartnerGenerator.generate();
        final var application = Application.createNewRegistration(MarkType.RESPONSIBILITY_MARK, businessPartner, null, MarkImageSourceType.FROM_EXISTING_REGISTRATION, "Juwelier", null, null);
        application.getDocumentStatusTrackers().clear();
        if (decorator != null) {
            return decorator.apply(application.toBuilder()).build();
        }
        return application;
    }

    public static Application generateWithStatus(final ApplicationStatus status) {
        return generate(builder -> builder.status(status));
    }

    public static Application generateWithApplicationType(final ApplicationType applicationType) {
        return generate(builder -> builder.applicationType(applicationType));
    }

    public static Application generateWithBusinessPartner(final BusinessPartner businessPartner, final UnaryOperator<Application.ApplicationBuilder> decorator) {
        final var application = Application.createNewRegistration(MarkType.RESPONSIBILITY_MARK, businessPartner, null, MarkImageSourceType.FROM_EXISTING_REGISTRATION, "Juwelier", null, null);
        application.getDocumentStatusTrackers().clear();
        if (decorator != null) {
            return decorator.apply(application.toBuilder()).build();
        }
        return application;
    }
}
