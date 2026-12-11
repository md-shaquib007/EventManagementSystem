package com.ceoms.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

import java.util.Map;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.*;

class DatabaseEnvPostProcessorTest {

    @Test
    @DisplayName("Converts postgresql:// URI with embedded user/pass from db.properties to JDBC format")
    void testConvertsNeonPostgresUriFromDbProperties() {
        MockEnvironment env = new MockEnvironment();
        Properties props = new Properties();
        props.setProperty("dbUrl", "postgresql://neondb_owner:p%40ss%21123@ep-dawn-field.aws.neon.tech/neondb?sslmode=require&channel_binding=require");
        props.setProperty("dbUsername", "postgres");
        props.setProperty("dbPassword", "postgres");
        props.setProperty("jwtSecret", "${JWT_SECRET:}");

        Map<String, Object> resolved = DatabaseEnvPostProcessor.resolveDatabaseProperties(env, props);

        assertEquals(
                "jdbc:postgresql://ep-dawn-field.aws.neon.tech/neondb?sslmode=require&channel_binding=require",
                resolved.get("spring.datasource.url")
        );
        assertEquals("neondb_owner", resolved.get("spring.datasource.username"));
        assertEquals("p@ss!123", resolved.get("spring.datasource.password"));
        assertFalse(resolved.containsKey("ceoms.jwt.secret"));
    }

    @Test
    @DisplayName("Reads uppercase JWT_SECRET from db.properties into ceoms.jwt.secret")
    void testUppercaseJwtSecretInDbProperties() {
        MockEnvironment env = new MockEnvironment();
        Properties props = new Properties();
        props.setProperty("JWT_SECRET", "custom-test-secret-at-least-thirty-two-chars-long");

        Map<String, Object> resolved = DatabaseEnvPostProcessor.resolveDatabaseProperties(env, props);

        assertEquals("custom-test-secret-at-least-thirty-two-chars-long", resolved.get("ceoms.jwt.secret"));
    }

    @Test
    @DisplayName("Skips override when test profile is active")
    void testSkipsInTestProfile() {
        MockEnvironment env = new MockEnvironment();
        env.setActiveProfiles("test");
        assertTrue(DatabaseEnvPostProcessor.isTestEnvironment(env));
    }
}
