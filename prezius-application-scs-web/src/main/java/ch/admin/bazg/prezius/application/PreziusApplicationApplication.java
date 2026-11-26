package ch.admin.bazg.prezius.application;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.core.Ordered;
import org.springframework.core.env.Environment;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.retry.annotation.EnableRetry;
import org.springframework.transaction.annotation.EnableTransactionManagement;

@SpringBootApplication
@EntityScan(basePackages = "ch.admin.bazg.prezius.application")
@EnableRetry
@EnableJpaRepositories(basePackages = "ch.admin.bazg.prezius.application")
@EnableTransactionManagement(order = Ordered.LOWEST_PRECEDENCE - 1)
@Slf4j
public class PreziusApplicationApplication {

    public static void main(String[] args) {

        Environment env = SpringApplication.run(PreziusApplicationApplication.class, args).getEnvironment();

        if (env.matchesProfiles("local")) {
            log.info("""
                             ----------------------------------------------------------
                             \t\
                             {} is running! &#9825;\s
                             \t\
                                         
                             \tFrontend (npm): \t\thttp://localhost:4297
                             \tFrontend (bundled): \thttp://localhost:8097{}
                             \tSwaggerUI: \t\t\t\thttp://localhost:{}{}/swagger-ui.html?urls.primaryName=Service%20API
                             \t\
                             Profile(s): \t\t\t{}\
                                         
                             ----------------------------------------------------------""",
                     env.getProperty("spring.application.name"),
                     env.getProperty("server.servlet.context-path"),
                     env.getProperty("server.port"),
                     env.getProperty("server.servlet.context-path"),
                     env.getActiveProfiles());
        }
    }
}

