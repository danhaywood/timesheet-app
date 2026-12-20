package com.danhaywood.timesheetapp;

import org.apache.causeway.applib.services.iactn.InteractionService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = "timesheet.password=test-only")
class TimesheetApplicationTest {
    @Autowired InteractionService interactions;
    @Autowired Projects projects;

    @Test
    void projectsSurviveBetweenInteractions() {
        interactions.runAnonymous(() -> {
            assertThat(projects.validateCreate(" ")).isNotNull();
            assertThat(projects.validateCreate("Domestic")).isNull();
            projects.create(" Domestic ");
        });
        interactions.runAnonymous(() -> {
            assertThat(projects.listAll()).extracting(Project::getName).containsExactly("Domestic");
            assertThat(projects.validateCreate(" Domestic ")).isNotNull();
        });
    }
}
