package com.danhaywood.timesheetapp;

import org.apache.causeway.applib.services.iactn.InteractionService;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.env.Environment;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {"timesheet.password=test-only", "eclipselink.session-name=packaged-test",
        "spring.datasource.url=jdbc:h2:mem:packaged;DATABASE_TO_UPPER=false"})
class PackagedProfileTest {
    @Autowired Environment environment;
    @Autowired Flyway flyway;
    @Autowired InteractionService interactions;
    @Autowired Projects projects;
    @Autowired WorkingDays days;
    @Autowired InvoicingPeriods periods;

    @Test void startsUsingThePackagedDefaultWithoutAnActiveProfile() {
        assertThat(flyway.info().applied()).isNotEmpty();
        assertThat(flyway.info().pending()).isEmpty();
        assertThat(environment.getProperty("eclipselink.ddl-generation")).isEqualTo("none");
        assertThat(environment.getActiveProfiles()).isEmpty();
        var profile = environment.getProperty("spring.profiles.default", "default");
        assertThat(profile).isIn("default", "demo");
        interactions.runAnonymous(() -> {
            if (profile.equals("demo")) {
                assertThat(periods.invoicingPeriods()).hasSize(3);
                assertThat(projects.owners()).hasSize(3);
                assertThat(projects.tickets()).hasSize(3);
                assertThat(days.listDays()).hasSize(3);
            } else {
                assertThat(periods.invoicingPeriods()).isEmpty();
                assertThat(projects.clients()).isEmpty();
                assertThat(projects.owners()).isEmpty();
                assertThat(days.listDays()).isEmpty();
            }
        });
    }
}
