package ch.admin.bazg.prezius.application.domain.domainservice.documents;

import ch.admin.bazg.prezius.application.domain.domainservice.documents.RequiredDocumentsRegistry.RequiredDocument;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationType;
import ch.admin.bazg.prezius.application.domain.valueobject.DocumentGate;
import ch.admin.bazg.prezius.common.domain.documents.DocumentType;
import ch.admin.bazg.prezius.common.domain.register.AgreementType;
import ch.admin.bazg.prezius.common.domain.register.LicenceType;
import ch.admin.bazg.prezius.common.domain.register.MarkType;
import ch.admin.bazg.prezius.common.domain.register.RegistrationDetailType;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.assertj.core.api.Assertions.assertThat;

class RequiredDocumentsRegistryTest {

    @Nested
    class NewRegistration {

        @Test
        void whenResponsibilityMark_thenReturnThreeDocuments() {
            final var result = RequiredDocumentsRegistry.resolve(ApplicationType.NEW_REGISTRATION, MarkType.RESPONSIBILITY_MARK);

            assertThat(result).containsExactly(
                    new RequiredDocument(DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER, DocumentGate.SUBMISSION),
                    new RequiredDocument(DocumentType.MARK_IMAGE, DocumentGate.SUBMISSION),
                    new RequiredDocument(DocumentType.PHYSICAL_MARK_IMAGE, DocumentGate.APPROVAL)
            );
        }

        @Test
        void whenIndividualMeltersMark_thenReturnThreeDocuments() {
            final var result = RequiredDocumentsRegistry.resolve(ApplicationType.NEW_REGISTRATION, MarkType.INDIVIDUAL_MELTERS_MARK);

            assertThat(result).containsExactly(
                    new RequiredDocument(DocumentType.MARK_IMAGE, DocumentGate.SUBMISSION),
                    new RequiredDocument(DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER, DocumentGate.SUBMISSION),
                    new RequiredDocument(DocumentType.PHYSICAL_MARK_IMAGE, DocumentGate.APPROVAL)
            );
        }

        @Test
        void whenIndividualMeltersMarkWithMarkImageFromExistingRegistration_thenReturnExtractOfCommercialRegisterAndPhysicalMarkImage() {
            final var result = RequiredDocumentsRegistry.resolve(ApplicationType.NEW_REGISTRATION, MarkType.INDIVIDUAL_MELTERS_MARK, true);

            assertThat(result).containsExactly(
                    new RequiredDocument(DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER, DocumentGate.SUBMISSION),
                    new RequiredDocument(DocumentType.PHYSICAL_MARK_IMAGE, DocumentGate.APPROVAL)
            );
        }

        @Test
        void whenIndividualMeltersLicenceWithMarkImageFromExistingRegistration_thenReturnExtractOfCommercialRegisterAndPhysicalMarkImage() {
            final var result = RequiredDocumentsRegistry.resolve(ApplicationType.NEW_REGISTRATION, LicenceType.INDIVIDUAL_MELTERS_LICENCE, true);

            assertThat(result).containsExactly(
                    new RequiredDocument(DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER, DocumentGate.SUBMISSION),
                    new RequiredDocument(DocumentType.PHYSICAL_MARK_IMAGE, DocumentGate.APPROVAL)
            );
        }

        @Test
        void whenMeltersMark_thenReturnMarkImage() {
            final var result = RequiredDocumentsRegistry.resolve(ApplicationType.NEW_REGISTRATION, MarkType.MELTERS_MARK);

            assertThat(result).containsExactly(
                    new RequiredDocument(DocumentType.MARK_IMAGE, DocumentGate.SUBMISSION),
                    new RequiredDocument(DocumentType.PHYSICAL_MARK_IMAGE, DocumentGate.APPROVAL)
            );
        }

        @Test
        void whenAssayersMark_thenReturnMarkImage() {
            final var result = RequiredDocumentsRegistry.resolve(ApplicationType.NEW_REGISTRATION, MarkType.ASSAYERS_MARK);

            assertThat(result).containsExactly(
                    new RequiredDocument(DocumentType.MARK_IMAGE, DocumentGate.SUBMISSION),
                    new RequiredDocument(DocumentType.PHYSICAL_MARK_IMAGE, DocumentGate.APPROVAL)
            );
        }

        @Test
        void whenCollectiveResponsibilityMark_thenReturnMarkImage() {
            final var result = RequiredDocumentsRegistry.resolve(ApplicationType.NEW_REGISTRATION, MarkType.COLLECTIVE_RESPONSIBILITY_MARK);

            assertThat(result).containsExactly(
                    new RequiredDocument(DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER, DocumentGate.SUBMISSION),
                    new RequiredDocument(DocumentType.MARK_IMAGE, DocumentGate.SUBMISSION),
                    new RequiredDocument(DocumentType.PHYSICAL_MARK_IMAGE, DocumentGate.APPROVAL)
            );
        }

        @Test
        void whenIndividualMeltersLicence_thenReturnThreeDocuments() {
            final var result = RequiredDocumentsRegistry.resolve(ApplicationType.NEW_REGISTRATION, LicenceType.INDIVIDUAL_MELTERS_LICENCE);

            assertThat(result).containsExactly(
                    new RequiredDocument(DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER, DocumentGate.SUBMISSION),
                    new RequiredDocument(DocumentType.MARK_IMAGE, DocumentGate.SUBMISSION),
                    new RequiredDocument(DocumentType.PHYSICAL_MARK_IMAGE, DocumentGate.APPROVAL)
            );
        }

        @Test
        void whenMeltersLicence_thenReturnMarkImageAndApplicationFormDocuments() {
            final var result = RequiredDocumentsRegistry.resolve(ApplicationType.NEW_REGISTRATION, LicenceType.MELTERS_LICENCE);

            assertThat(result).containsExactly(
                    new RequiredDocument(DocumentType.MARK_IMAGE, DocumentGate.SUBMISSION),
                    new RequiredDocument(DocumentType.APPLICATION_FORM, DocumentGate.SUBMISSION),
                    new RequiredDocument(DocumentType.PROOFS_APPLICATION_FORM, DocumentGate.SUBMISSION),
                    new RequiredDocument(DocumentType.PHYSICAL_MARK_IMAGE, DocumentGate.APPROVAL)
            );
        }

        @Test
        void whenAssayerLicence_thenReturnMarkImageAndApplicationFormDocuments() {
            final var result = RequiredDocumentsRegistry.resolve(ApplicationType.NEW_REGISTRATION, LicenceType.ASSAYER_LICENCE);

            assertThat(result).containsExactly(
                    new RequiredDocument(DocumentType.MARK_IMAGE, DocumentGate.SUBMISSION),
                    new RequiredDocument(DocumentType.APPLICATION_FORM, DocumentGate.SUBMISSION),
                    new RequiredDocument(DocumentType.PROOFS_APPLICATION_FORM, DocumentGate.SUBMISSION),
                    new RequiredDocument(DocumentType.PHYSICAL_MARK_IMAGE, DocumentGate.APPROVAL)
            );
        }

        @ParameterizedTest
        @EnumSource(AgreementType.class)
        void whenAgreementType_thenReturnEmptyList(final AgreementType agreementType) {
            final var result = RequiredDocumentsRegistry.resolve(ApplicationType.NEW_REGISTRATION, agreementType);

            assertThat(result).isEmpty();
        }

        @Test
        void whenPurchaseRegistration_thenReturnCommercialRegisterExtract() {
            final var result = RequiredDocumentsRegistry.resolve(ApplicationType.NEW_REGISTRATION, LicenceType.PURCHASE_REGISTRATION);

            assertThat(result).containsExactly(
                    new RequiredDocument(DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER, DocumentGate.SUBMISSION)
            );
        }

        @Test
        void whenPurchaseLicence_thenReturnApplicationFormDocuments() {
            final var result = RequiredDocumentsRegistry.resolve(ApplicationType.NEW_REGISTRATION, LicenceType.PURCHASE_LICENCE);

            assertThat(result).containsExactly(
                    new RequiredDocument(DocumentType.APPLICATION_FORM, DocumentGate.SUBMISSION),
                    new RequiredDocument(DocumentType.PROOFS_APPLICATION_FORM, DocumentGate.SUBMISSION)
            );
        }

        @Test
        void whenAdditionalLicenceForTradingInBanking_thenReturnApplicationFormDocuments() {
            final var result = RequiredDocumentsRegistry.resolve(ApplicationType.NEW_REGISTRATION, LicenceType.ADDITIONAL_LICENCE_FOR_TRADING_IN_BANKING);

            assertThat(result).containsExactly(
                    new RequiredDocument(DocumentType.APPLICATION_FORM, DocumentGate.SUBMISSION),
                    new RequiredDocument(DocumentType.PROOFS_APPLICATION_FORM, DocumentGate.SUBMISSION)
            );
        }
    }

    @Nested
    class Renewal {

        @Test
        void whenResponsibilityMark_thenReturnOneDocument() {
            final var result = RequiredDocumentsRegistry.resolve(ApplicationType.RENEWAL, MarkType.RESPONSIBILITY_MARK);

            assertThat(result).containsExactly(
                    new RequiredDocument(DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER, DocumentGate.SUBMISSION)
            );
        }

        @Test
        void whenCollectiveResponsibilityMark_thenReturnOneDocument() {
            final var result = RequiredDocumentsRegistry.resolve(ApplicationType.RENEWAL, MarkType.COLLECTIVE_RESPONSIBILITY_MARK);

            assertThat(result).containsExactly(
                    new RequiredDocument(DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER, DocumentGate.SUBMISSION)
            );
        }

        @Test
        void whenPurchaseLicence_thenReturnApplicationFormDocuments() {
            final var result = RequiredDocumentsRegistry.resolve(ApplicationType.RENEWAL, LicenceType.PURCHASE_LICENCE);

            assertThat(result).containsExactly(
                    new RequiredDocument(DocumentType.APPLICATION_FORM, DocumentGate.SUBMISSION),
                    new RequiredDocument(DocumentType.PROOFS_APPLICATION_FORM, DocumentGate.SUBMISSION)
            );
        }

        @Test
        void whenMeltersLicence_thenReturnApplicationFormDocuments() {
            final var result = RequiredDocumentsRegistry.resolve(ApplicationType.RENEWAL, LicenceType.MELTERS_LICENCE);

            assertThat(result).containsExactly(
                    new RequiredDocument(DocumentType.APPLICATION_FORM, DocumentGate.SUBMISSION),
                    new RequiredDocument(DocumentType.PROOFS_APPLICATION_FORM, DocumentGate.SUBMISSION)
            );
        }

        @Test
        void whenIndividualMeltersLicence_thenReturnApplicationFormDocuments() {
            final var result = RequiredDocumentsRegistry.resolve(ApplicationType.RENEWAL, LicenceType.INDIVIDUAL_MELTERS_LICENCE);

            assertThat(result).containsExactly(
                    new RequiredDocument(DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER, DocumentGate.SUBMISSION)
            );
        }

        @ParameterizedTest
        @EnumSource(value = MarkType.class, names = {"RESPONSIBILITY_MARK", "COLLECTIVE_RESPONSIBILITY_MARK"}, mode = EnumSource.Mode.EXCLUDE)
        void whenOtherMarkType_thenReturnEmptyList(final MarkType markType) {
            final var result = RequiredDocumentsRegistry.resolve(ApplicationType.RENEWAL, markType);

            assertThat(result).isEmpty();
        }

        @ParameterizedTest
        @EnumSource(value = LicenceType.class, names = {"PURCHASE_LICENCE", "MELTERS_LICENCE", "INDIVIDUAL_MELTERS_LICENCE"}, mode = EnumSource.Mode.EXCLUDE)
        void whenOtherLicenceType_thenReturnEmptyList(final LicenceType licenceType) {
            final var result = RequiredDocumentsRegistry.resolve(ApplicationType.RENEWAL, licenceType);

            assertThat(result).isEmpty();
        }
    }

    @Nested
    class Deletion {

        @ParameterizedTest
        @EnumSource(MarkType.class)
        void whenAnyDetailType_thenReturnEmptyList(final RegistrationDetailType detailType) {
            final var result = RequiredDocumentsRegistry.resolve(ApplicationType.DELETION, detailType);

            assertThat(result).isEmpty();
        }
    }

    @ParameterizedTest
    @EnumSource(LicenceType.class)
    void givenLicenceType_whenResolvingDeletionDocuments_thenReturnEmptyList(
            final LicenceType licenceType) {
        final var result = RequiredDocumentsRegistry.resolve(
                ApplicationType.DELETION, licenceType);

        assertThat(result).isEmpty();
    }
}
