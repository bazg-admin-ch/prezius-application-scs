package ch.admin.bazg.prezius.application.application.ports.in.query;

import ch.admin.bazg.prezius.application.domain.valueobject.TranslatedMarkAttribute;

import java.util.List;

public interface GetMarkAttributesQuery {

    List<TranslatedMarkAttribute> getMarkFrames();

    List<TranslatedMarkAttribute> getMarkDescriptors();
}
