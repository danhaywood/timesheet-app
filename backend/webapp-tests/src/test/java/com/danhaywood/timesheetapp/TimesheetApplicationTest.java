package com.danhaywood.timesheetapp;

import org.apache.causeway.applib.services.iactn.InteractionService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@ActiveProfiles({"demo", "prod"})
@SpringBootTest(properties = {"timesheet.password=test-only", "spring.datasource.url=jdbc:h2:mem:empty;DATABASE_TO_UPPER=false"})
class TimesheetApplicationTest {
    @Autowired InteractionService interactions;
    @Autowired Projects projects;

    @Test
    void projectsSurviveBetweenInteractions() {
        interactions.runAnonymous(() -> {
            assertThat(projects.clients()).isEmpty();
            var home = projects.createClient("Home", false, Client.TicketPolicy.OPTIONAL);
            assertThat(projects.validateCreate(home, " ", "#123456", null)).isNotNull();
            assertThat(projects.validateCreate(home, "Domestic", "#123456", null)).isNull();
            projects.create(home, " Domestic ", "#123456", null);
        });
        interactions.runAnonymous(() -> {
            assertThat(projects.listAll()).extracting(Project::getName).containsExactly("DOMESTIC");
            assertThat(projects.validateCreate(projects.clients().getFirst(), " domestic ", "#123456", null)).isNotNull();
        });
    }
}
