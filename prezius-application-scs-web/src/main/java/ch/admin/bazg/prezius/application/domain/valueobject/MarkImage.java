package ch.admin.bazg.prezius.application.domain.valueobject;

import lombok.Value;
import lombok.experimental.Accessors;

@Value
@Accessors(fluent = true)
public class MarkImage {
    byte[] content;
    String contentType;
}
