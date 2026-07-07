package com.wowexplorer;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:wowexplorer;DB_CLOSE_DELAY=-1;MODE=PostgreSQL",
        "spring.flyway.enabled=false",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@TestPropertySource(locations = "classpath:h2-common.properties")
class WowExplorerApplicationTests {

    @Test
    void contextLoads() {
    }
}
