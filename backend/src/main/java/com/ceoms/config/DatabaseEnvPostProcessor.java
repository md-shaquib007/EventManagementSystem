package com.ceoms.config;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;

import java.io.InputStream;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;

/**
 * Loads optional local/secret db.properties and normalizes postgres:// / postgresql://
 * connection URIs (including embedded credentials) into Spring Boot JDBC properties.
 */
public class DatabaseEnvPostProcessor implements EnvironmentPostProcessor {

    private static final String PROPERTY_SOURCE_NAME = "ceomsDbPropertiesOverride";

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        if (isTestEnvironment(environment)) {
            return;
        }

        Properties fileProps = loadDbProperties();
        Map<String, Object> resolved = resolveDatabaseProperties(environment, fileProps);
        if (!resolved.isEmpty()) {
            environment.getPropertySources().addFirst(new MapPropertySource(PROPERTY_SOURCE_NAME, resolved));
        }
    }

    static boolean isTestEnvironment(ConfigurableEnvironment environment) {
        if (Arrays.asList(environment.getActiveProfiles()).contains("test")) {
            return true;
        }
        String activeProp = environment.getProperty("spring.profiles.active", "");
        if (Arrays.stream(activeProp.split(",")).map(String::trim).anyMatch("test"::equals)) {
            return true;
        }
        String dsUrl = environment.getProperty("spring.datasource.url", "");
        return dsUrl.startsWith("jdbc:h2:");
    }

    static Map<String, Object> resolveDatabaseProperties(ConfigurableEnvironment environment, Properties fileProps) {
        Map<String, Object> overrides = new LinkedHashMap<>();

        String rawUrl = firstRealValue(
                environment.getProperty("SPRING_DATASOURCE_URL"),
                environment.getProperty("DB_URL"),
                environment.getProperty("DATABASE_URL"),
                environment.getProperty("dbUrl"),
                environment.getProperty("JDBC_URL"),
                environment.getProperty("jdbcUrl"),
                environment.getProperty("NEON_DB_URL"),
                environment.getProperty("neonDbUrl"),
                fileProps.getProperty("DB_URL"),
                fileProps.getProperty("dbUrl"),
                fileProps.getProperty("db.url"),
                fileProps.getProperty("NEON_DB_URL"),
                fileProps.getProperty("neonDbUrl"),
                fileProps.getProperty("JDBC_URL")
        );

        String explicitEnvUser = firstRealValue(
                environment.getProperty("DB_USERNAME"),
                environment.getProperty("DB_USER")
        );
        String explicitEnvPass = firstRealValue(
                environment.getProperty("DB_PASSWORD"),
                environment.getProperty("DB_PASS")
        );

        String propUser = firstRealValue(
                environment.getProperty("dbUsername"),
                fileProps.getProperty("DB_USERNAME"),
                fileProps.getProperty("DB_USER"),
                fileProps.getProperty("dbUsername"),
                fileProps.getProperty("db.username")
        );
        String propPass = firstRealValue(
                environment.getProperty("dbPassword"),
                fileProps.getProperty("DB_PASSWORD"),
                fileProps.getProperty("DB_PASS"),
                fileProps.getProperty("dbPassword"),
                fileProps.getProperty("db.password")
        );

        if (rawUrl != null) {
            if (rawUrl.startsWith("postgres://") || rawUrl.startsWith("postgresql://")) {
                ParsedPostgresUri parsed = parsePostgresUri(rawUrl);
                overrides.put("spring.datasource.url", parsed.jdbcUrl());

                String username = firstRealValue(explicitEnvUser, parsed.username(), propUser);
                String password = firstRealValue(explicitEnvPass, parsed.password(), propPass);
                if (username != null) {
                    overrides.put("spring.datasource.username", username);
                }
                if (password != null) {
                    overrides.put("spring.datasource.password", password);
                }
            } else {
                overrides.put("spring.datasource.url", rawUrl);
                String username = firstRealValue(explicitEnvUser, propUser);
                String password = firstRealValue(explicitEnvPass, propPass);
                if (username != null) {
                    overrides.put("spring.datasource.username", username);
                }
                if (password != null) {
                    overrides.put("spring.datasource.password", password);
                }
            }
        } else {
            String username = firstRealValue(explicitEnvUser, propUser);
            String password = firstRealValue(explicitEnvPass, propPass);
            if (username != null) {
                overrides.put("spring.datasource.username", username);
            }
            if (password != null) {
                overrides.put("spring.datasource.password", password);
            }
        }

        String jwtSecret = firstRealValue(
                environment.getProperty("JWT_SECRET"),
                environment.getProperty("jwtSecret"),
                fileProps.getProperty("JWT_SECRET"),
                fileProps.getProperty("jwtSecret")
        );
        if (jwtSecret != null) {
            overrides.put("ceoms.jwt.secret", jwtSecret);
        }

        String uploadDir = firstRealValue(
                environment.getProperty("UPLOAD_DIR"),
                environment.getProperty("uploadDir"),
                fileProps.getProperty("UPLOAD_DIR"),
                fileProps.getProperty("uploadDir")
        );
        if (uploadDir != null) {
            overrides.put("ceoms.upload.dir", uploadDir);
        }

        return overrides;
    }

    static ParsedPostgresUri parsePostgresUri(String rawUri) {
        String normalized = rawUri.startsWith("postgres://")
                ? "postgresql://" + rawUri.substring("postgres://".length())
                : rawUri;
        URI uri = URI.create(normalized);

        String username = null;
        String password = null;
        String rawUserInfo = uri.getRawUserInfo();
        if (rawUserInfo != null && !rawUserInfo.isEmpty()) {
            int colonIdx = rawUserInfo.indexOf(':');
            if (colonIdx >= 0) {
                username = decodeComponent(rawUserInfo.substring(0, colonIdx));
                password = decodeComponent(rawUserInfo.substring(colonIdx + 1));
            } else {
                username = decodeComponent(rawUserInfo);
            }
        }

        StringBuilder jdbc = new StringBuilder("jdbc:postgresql://");
        jdbc.append(uri.getHost());
        if (uri.getPort() > 0) {
            jdbc.append(':').append(uri.getPort());
        }
        String path = uri.getRawPath();
        jdbc.append((path == null || path.isEmpty()) ? "/" : path);
        if (uri.getRawQuery() != null && !uri.getRawQuery().isEmpty()) {
            jdbc.append('?').append(uri.getRawQuery());
        }

        return new ParsedPostgresUri(jdbc.toString(), username, password);
    }

    private static String decodeComponent(String value) {
        return URLDecoder.decode(value, StandardCharsets.UTF_8);
    }

    private static String firstRealValue(String... candidates) {
        for (String candidate : candidates) {
            if (candidate == null) {
                continue;
            }
            String trimmed = candidate.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            if (trimmed.startsWith("${") && trimmed.endsWith("}")) {
                continue;
            }
            return trimmed;
        }
        return null;
    }

    private static Properties loadDbProperties() {
        Properties props = new Properties();
        Resource fs = new FileSystemResource("db.properties");
        Resource cp = new ClassPathResource("db.properties");
        loadInto(props, cp);
        loadInto(props, fs);
        return props;
    }

    private static void loadInto(Properties target, Resource resource) {
        if (!resource.exists()) {
            return;
        }
        try (InputStream in = resource.getInputStream()) {
            target.load(in);
        } catch (Exception ignored) {
        }
    }

    record ParsedPostgresUri(String jdbcUrl, String username, String password) {}
}
