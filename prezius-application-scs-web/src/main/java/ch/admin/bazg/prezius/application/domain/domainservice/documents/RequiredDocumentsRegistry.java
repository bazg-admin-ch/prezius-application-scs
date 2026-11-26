package ch.admin.bazg.prezius.application.domain.domainservice.documents;

import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationType;
import ch.admin.bazg.prezius.application.domain.valueobject.DocumentGate;
import ch.admin.bazg.prezius.common.domain.documents.DocumentType;
import ch.admin.bazg.prezius.common.domain.register.LicenceType;
import ch.admin.bazg.prezius.common.domain.register.MarkType;
import ch.admin.bazg.prezius.common.domain.register.RegistrationDetailType;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class RequiredDocumentsRegistry {

    public record RequiredDocument(DocumentType documentType, DocumentGate documentGate) {}

    private record Key(ApplicationType applicationType, RegistrationDetailType registrationDetailType) {}

    private static final Map<Key, List<RequiredDocument>> REGISTRY = Map.ofEntries(
            Map.entry(new Key(ApplicationType.NEW_REGISTRATION, MarkType.RESPONSIBILITY_MARK), List.of(
                    new RequiredDocument(DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER, DocumentGate.SUBMISSION),
                    new RequiredDocument(DocumentType.MARK_IMAGE, DocumentGate.SUBMISSION),
                    new RequiredDocument(DocumentType.PHYSICAL_MARK_IMAGE, DocumentGate.APPROVAL))),
            Map.entry(new Key(ApplicationType.RENEWAL, MarkType.RESPONSIBILITY_MARK), List.of(
                    new RequiredDocument(DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER, DocumentGate.SUBMISSION))),
            Map.entry(new Key(ApplicationType.NEW_REGISTRATION, LicenceType.PURCHASE_REGISTRATION), List.of(
                    new RequiredDocument(DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER, DocumentGate.SUBMISSION))),
            Map.entry(new Key(ApplicationType.NEW_REGISTRATION, MarkType.INDIVIDUAL_MELTERS_MARK), List.of(
                    new RequiredDocument(DocumentType.MARK_IMAGE, DocumentGate.SUBMISSION),
                    new RequiredDocument(DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER, DocumentGate.SUBMISSION),
                    new RequiredDocument(DocumentType.PHYSICAL_MARK_IMAGE, DocumentGate.APPROVAL))),
            Map.entry(new Key(ApplicationType.NEW_REGISTRATION, LicenceType.INDIVIDUAL_MELTERS_LICENCE), List.of(
                    new RequiredDocument(DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER, DocumentGate.SUBMISSION),
                    new RequiredDocument(DocumentType.MARK_IMAGE, DocumentGate.SUBMISSION),
                    new RequiredDocument(DocumentType.PHYSICAL_MARK_IMAGE, DocumentGate.APPROVAL))),
            Map.entry(new Key(ApplicationType.NEW_REGISTRATION, LicenceType.PURCHASE_LICENCE), List.of(
                    new RequiredDocument(DocumentType.APPLICATION_FORM, DocumentGate.SUBMISSION),
                    new RequiredDocument(DocumentType.PROOFS_APPLICATION_FORM, DocumentGate.SUBMISSION))),
            Map.entry(new Key(ApplicationType.RENEWAL, LicenceType.PURCHASE_LICENCE), List.of(
                    new RequiredDocument(DocumentType.APPLICATION_FORM, DocumentGate.SUBMISSION),
                    new RequiredDocument(DocumentType.PROOFS_APPLICATION_FORM, DocumentGate.SUBMISSION))),
            Map.entry(new Key(ApplicationType.NEW_REGISTRATION, LicenceType.ADDITIONAL_LICENCE_FOR_TRADING_IN_BANKING), List.of(
                    new RequiredDocument(DocumentType.APPLICATION_FORM, DocumentGate.SUBMISSION),
                    new RequiredDocument(DocumentType.PROOFS_APPLICATION_FORM, DocumentGate.SUBMISSION))),
            Map.entry(new Key(ApplicationType.NEW_REGISTRATION, LicenceType.MELTERS_LICENCE), List.of(
                    new RequiredDocument(DocumentType.MARK_IMAGE, DocumentGate.SUBMISSION),
                    new RequiredDocument(DocumentType.APPLICATION_FORM, DocumentGate.SUBMISSION),
                    new RequiredDocument(DocumentType.PROOFS_APPLICATION_FORM, DocumentGate.SUBMISSION),
                    new RequiredDocument(DocumentType.PHYSICAL_MARK_IMAGE, DocumentGate.APPROVAL))),
            Map.entry(new Key(ApplicationType.RENEWAL, LicenceType.MELTERS_LICENCE), List.of(
                    new RequiredDocument(DocumentType.APPLICATION_FORM, DocumentGate.SUBMISSION),
                    new RequiredDocument(DocumentType.PROOFS_APPLICATION_FORM, DocumentGate.SUBMISSION))),
            Map.entry(new Key(ApplicationType.NEW_REGISTRATION, MarkType.MELTERS_MARK), List.of(
                    new RequiredDocument(DocumentType.MARK_IMAGE, DocumentGate.SUBMISSION),
                    new RequiredDocument(DocumentType.PHYSICAL_MARK_IMAGE, DocumentGate.APPROVAL))),
            Map.entry(new Key(ApplicationType.NEW_REGISTRATION, LicenceType.ASSAYER_LICENCE), List.of(
                    new RequiredDocument(DocumentType.MARK_IMAGE, DocumentGate.SUBMISSION),
                    new RequiredDocument(DocumentType.APPLICATION_FORM, DocumentGate.SUBMISSION),
                    new RequiredDocument(DocumentType.PROOFS_APPLICATION_FORM, DocumentGate.SUBMISSION),
                    new RequiredDocument(DocumentType.PHYSICAL_MARK_IMAGE, DocumentGate.APPROVAL))),
            Map.entry(new Key(ApplicationType.NEW_REGISTRATION, MarkType.ASSAYERS_MARK), List.of(
                    new RequiredDocument(DocumentType.MARK_IMAGE, DocumentGate.SUBMISSION),
                    new RequiredDocument(DocumentType.PHYSICAL_MARK_IMAGE, DocumentGate.APPROVAL))),
            Map.entry(new Key(ApplicationType.NEW_REGISTRATION, MarkType.COLLECTIVE_RESPONSIBILITY_MARK), List.of(
                    new RequiredDocument(DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER, DocumentGate.SUBMISSION),
                    new RequiredDocument(DocumentType.MARK_IMAGE, DocumentGate.SUBMISSION),
                    new RequiredDocument(DocumentType.PHYSICAL_MARK_IMAGE, DocumentGate.APPROVAL))),
            Map.entry(new Key(ApplicationType.RENEWAL, MarkType.COLLECTIVE_RESPONSIBILITY_MARK), List.of(
                    new RequiredDocument(DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER, DocumentGate.SUBMISSION))),
            Map.entry(new Key(ApplicationType.RENEWAL, LicenceType.INDIVIDUAL_MELTERS_LICENCE), List.of(
                    new RequiredDocument(DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER, DocumentGate.SUBMISSION)))
    );

    public static List<RequiredDocument> resolve(final ApplicationType applicationType, final RegistrationDetailType registrationDetailType) {
        return REGISTRY.getOrDefault(new Key(applicationType, registrationDetailType), List.of());
    }

    public static List<RequiredDocument> resolve(final ApplicationType applicationType, final RegistrationDetailType registrationDetailType,
                                                 final boolean markImageFromExistingRegistration) {
        final var documents = resolve(applicationType, registrationDetailType);
        if (!markImageFromExistingRegistration) {
            return documents;
        }
        return documents.stream()
                        .filter(document -> document.documentType() != DocumentType.MARK_IMAGE)
                        .toList();
    }
}
