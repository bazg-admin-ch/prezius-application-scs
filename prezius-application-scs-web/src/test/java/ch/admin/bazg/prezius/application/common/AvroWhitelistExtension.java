package ch.admin.bazg.prezius.application.common;

import ch.admin.bit.jeap.messaging.avro.security.AvroClassSecurity;
import org.junit.jupiter.api.extension.BeforeAllCallback;
import org.junit.jupiter.api.extension.ExtensionContext;

public final class AvroWhitelistExtension implements BeforeAllCallback {

    @Override
    public void beforeAll(final ExtensionContext context) {
        AvroClassSecurity.installDefaultIfMissing();
    }
}
