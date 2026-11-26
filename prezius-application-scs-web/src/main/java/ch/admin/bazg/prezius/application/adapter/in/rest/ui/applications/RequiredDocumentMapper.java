package ch.admin.bazg.prezius.application.adapter.in.rest.ui.applications;

import ch.admin.bazg.prezius.application.api.ui.model.RequiredDocumentDto;
import ch.admin.bazg.prezius.application.domain.persisted.DocumentStatusTracker;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
interface RequiredDocumentMapper {
    @Mapping(target = "fileNames", source = "uploadedFileNameList")
    RequiredDocumentDto toDto(DocumentStatusTracker tracker);

    List<RequiredDocumentDto> toDtoList(List<DocumentStatusTracker> trackers);

    default ch.admin.bazg.prezius.application.api.ui.model.DocumentType toUiApiDocumentType(final ch.admin.bazg.prezius.common.domain.documents.DocumentType domainType) {
        if (domainType == null) {return null;}
        // Only map values that exist in the UI API DocumentType enum
        try {
            return ch.admin.bazg.prezius.application.api.ui.model.DocumentType.valueOf(domainType.name());
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Domain DocumentType '" + domainType + "' cannot be mapped to UI API DocumentType", ex);
        }
    }
}
