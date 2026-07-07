package com.wowexplorer;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

@SpringBootTest(properties = {
        // H2's PostgreSQL mode doesn't know TIMESTAMPTZ, so alias it on connect and the
        // unmodified migration applies (INIT runs before Flyway).
        "spring.datasource.url=jdbc:h2:mem:flyway;DB_CLOSE_DELAY=-1;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;"
                + "INIT=CREATE DOMAIN IF NOT EXISTS TIMESTAMPTZ AS TIMESTAMP WITH TIME ZONE",
        "spring.flyway.enabled=true",
        "spring.jpa.hibernate.ddl-auto=validate"
})
@TestPropertySource(locations = "classpath:h2-common.properties")
class FlywayMigrationTest {

    @Test
    void migrationsApplyAndSchemaValidates() {
    }
}
