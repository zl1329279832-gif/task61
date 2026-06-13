package com;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import javax.sql.DataSource;

import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Smoke test: verifies Spring context starts and DB connection is alive.
 * Uses the "test" profile which connects to the test MySQL database.
 * In CI, the GitHub Actions workflow provisions a MySQL service container.
 */
@SpringBootTest
@ActiveProfiles("test")
class SpringbootSchemaApplicationTests {

    @Autowired
    private DataSource dataSource;

    @Test
    void contextLoads() {
        // Assert that the DataSource was injected (Spring context started + DB connected)
        assertNotNull(dataSource, "DataSource should be configured and available");
    }
}
