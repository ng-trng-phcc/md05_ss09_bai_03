package com.quickbite.user_service;

import java.sql.DriverManager;
import java.sql.SQLException;
import java.time.Duration;
import java.util.Properties;

import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.ConfigurableApplicationContext;

/** Authenticated SQL readiness before Hibernate initializes the isolated schema. */
public class PostgreSqlReadiness
        implements ApplicationContextInitializer<ConfigurableApplicationContext> {
    @Override
    public void initialize(ConfigurableApplicationContext context) {
        var environment = context.getEnvironment();
        String url = environment.getRequiredProperty("SPRING_DATASOURCE_URL");
        String username = environment.getRequiredProperty("SPRING_DATASOURCE_USERNAME");
        String password = environment.getRequiredProperty("SPRING_DATASOURCE_PASSWORD");
        if (!url.matches("jdbc:postgresql://(postgres|127\\.0\\.0\\.1):[0-9]+/quickbite_ss09_bai03_test")) {
            throw new IllegalStateException("Tests require the dedicated bai03 disposable database");
        }
        Properties properties = new Properties();
        properties.setProperty("user", username);
        properties.setProperty("password", password);
        properties.setProperty("connectTimeout", "2");
        properties.setProperty("socketTimeout", "2");
        long deadline = System.nanoTime() + Duration.ofSeconds(90).toNanos();
        String lastState = "none";
        for (int attempt = 1; attempt <= 30 && System.nanoTime() < deadline; attempt++) {
            try (var connection = DriverManager.getConnection(url, properties);
                 var statement = connection.createStatement();
                 var result = statement.executeQuery("SELECT current_database(), current_user")) {
                if (!result.next() || !"quickbite_ss09_bai03_test".equals(result.getString(1))
                        || !username.equals(result.getString(2))
                        || !"PostgreSQL".equals(connection.getMetaData().getDatabaseProductName())
                        || connection.getMetaData().getDatabaseMajorVersion() != 14) {
                    throw new IllegalStateException("Wrong database identity or PostgreSQL major version");
                }
                System.out.printf("POSTGRES_READY product=PostgreSQL version=%s database=%s user=%s attempt=%d%n",
                        connection.getMetaData().getDatabaseProductVersion(), result.getString(1),
                        result.getString(2), attempt);
                return;
            } catch (SQLException exception) {
                lastState = exception.getSQLState();
                // Do not print exception messages, URLs or connection credentials.
                System.out.printf("PostgreSQL SQL readiness attempt=%d SQLState=%s%n", attempt, lastState);
                try {
                    Thread.sleep(1000);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException("PostgreSQL readiness interrupted");
                }
            }
        }
        throw new IllegalStateException("PostgreSQL SQL readiness exhausted; last SQLState=" + lastState);
    }
}
