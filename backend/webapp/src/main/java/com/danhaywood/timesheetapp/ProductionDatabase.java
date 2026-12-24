package com.danhaywood.timesheetapp;

import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.context.annotation.Import;
import org.springframework.core.env.Environment;

@Configuration(proxyBeanMethods = false)
@Profile("prod | production")
@Import({ReferenceData.class, StartupGate.class})
class ProductionDatabase {
    // Reject overrides before Flyway can touch a different store.
    @Bean
    static BeanFactoryPostProcessor requirePostgres(Environment environment) {
        return factory -> {
            String url = environment.getRequiredProperty("spring.datasource.url");
            if (!url.matches("jdbc:postgresql://127[.]0[.]0[.]1:[0-9]+/timesheet(_[a-z0-9]+)*[?]currentSchema=public")
                    || !"timesheet".equals(environment.getProperty("spring.datasource.username"))
                    || environment.containsProperty("spring.flyway.url")
                    || environment.containsProperty("spring.datasource.hikari.jdbc-url")) {
                throw new IllegalStateException("Expected the local Timesheet PostgreSQL database");
            }
            if (environment.getProperty("spring.datasource.password", "").isBlank()) {
                throw new IllegalStateException("Missing PostgreSQL password");
            }
        };
    }
}
