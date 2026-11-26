package ch.admin.bazg.prezius.application.domain.domainservice;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.atomic.AtomicInteger;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class BusinessIdGenerator {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyMMdd");
    private static final String PREZIUS_APPLICATION_CENTRAL_OFFICE = "PMAP-00";
    private static final AtomicInteger COUNTER = new AtomicInteger((int) (System.nanoTime() % 1000000));

    /**
     * Generates a business ID in the format: [JJMMTT]-[Geschäftszeichen]-[Zufällig generierte Zeichen]
     * Example: 260123-PMAP-00-123456
     *
     * @param createdAt the creation timestamp
     * @return the generated business ID
     */
    public static String generate(final Instant createdAt) {
        final String datePrefix = DATE_FORMATTER.format(createdAt.atZone(ZoneId.systemDefault()));
        final String randomSuffix = String.format("%06d", COUNTER.incrementAndGet() % 1000000);
        return String.format("%s-%s-%s", datePrefix, PREZIUS_APPLICATION_CENTRAL_OFFICE, randomSuffix);
    }
}
