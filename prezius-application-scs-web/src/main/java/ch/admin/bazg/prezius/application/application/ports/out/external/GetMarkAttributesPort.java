package ch.admin.bazg.prezius.application.application.ports.out.external;

import ch.admin.bazg.prezius.application.domain.valueobject.TranslatedMarkAttribute;

import java.util.List;

public interface GetMarkAttributesPort {

    List<TranslatedMarkAttribute> getMarkFrames();

    List<TranslatedMarkAttribute> getMarkDescriptors();
}
