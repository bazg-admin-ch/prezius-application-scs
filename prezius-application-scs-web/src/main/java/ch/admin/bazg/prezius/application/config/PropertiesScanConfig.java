package ch.admin.bazg.prezius.application.config;

import ch.admin.bazg.prezius.application.PreziusApplicationApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationPropertiesScan(basePackageClasses = PreziusApplicationApplication.class)
class PropertiesScanConfig {
}
