package ch.admin.bazg.prezius.application.domain.persisted;

import ch.admin.bazg.prezius.common.domain.register.RegistrationDetailType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@AllArgsConstructor(access = AccessLevel.PROTECTED) // For JPA
@NoArgsConstructor(access = AccessLevel.PROTECTED) // For JPA
@Getter
@Builder(toBuilder = true)
public class RegistrationReference {

    @Id
    private UUID registrationId;

    private String businessId;

    private RegistrationDetailType registrationDetailType;

    private LocalDate appliedOn;
    private LocalDate registeredOn;
    private LocalDate expiresOn;
    private boolean active;

    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "modified_at")
    private Instant modifiedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "business_partner_id")
    @Setter(AccessLevel.PACKAGE)
    protected BusinessPartner businessPartner;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "mark_image_source_registration_id")
    private RegistrationReference markImageSourceRegistration;

    @SuppressWarnings("java:S107")
    public static RegistrationReference createNew(
            final UUID registrationId, final String businessId,
            final RegistrationDetailType registrationDetailType,
            final LocalDate appliedOn, final LocalDate registeredOn,
            final LocalDate expiresOn, final boolean active,
            final BusinessPartner businessPartner, final RegistrationReference markImageSourceRegistration) {
        return new RegistrationReference(
                registrationId, businessId,
                registrationDetailType,
                appliedOn, registeredOn, expiresOn, active,
                Instant.now(), Instant.now(),
                businessPartner, markImageSourceRegistration
        );
    }

    public void update(final LocalDate expiresOn, final boolean active, final RegistrationReference markImageSourceRegistration) {
        this.expiresOn = expiresOn;
        this.active = active;
        this.modifiedAt = Instant.now();
        this.markImageSourceRegistration = markImageSourceRegistration;
    }
}
