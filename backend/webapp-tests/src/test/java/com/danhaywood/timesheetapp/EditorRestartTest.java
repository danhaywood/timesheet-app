package com.danhaywood.timesheetapp;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.UUID;
import org.apache.causeway.applib.services.iactn.InteractionService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;

import static org.assertj.core.api.Assertions.assertThat;

class EditorRestartTest {
    private ConfigurableApplicationContext start(Path dir) {
        return SpringApplication.run(TimesheetApplication.class, "--spring.profiles.active=production",
                "--TIMESHEET_DATABASE=" + dir.resolve("bookings"), "--timesheet.password=fixture-restart",
                "--server.port=0", "--eclipselink.session-name=" + UUID.randomUUID());
    }

    @Test void receiptAndDaySurviveRestart(@TempDir Path dir) {
        DayEdits.Command command;
        String receipt;
        try (var app = start(dir)) {
            var projects = app.getBean(Projects.class);
            var tx = app.getBean(InteractionService.class);
            tx.runAnonymous(() -> {
                assertThat(projects.owners()).isEmpty();
                projects.createOwner("Operator", new BigDecimal("0.25"));
                var client = projects.createClient("Private", true, Client.TicketPolicy.OPTIONAL);
                projects.create(client, "Work", "#112233", null);
            });
            command = tx.callAnonymous(() -> {
                var owner = projects.owners().getFirst();
                var project = projects.listAll().getFirst();
                return new DayEdits.Command(UUID.randomUUID().toString(), owner.getUuid(), "create",
                        WeekView.Day.of(LocalDate.of(2027, 1, 1), null), new WeekView.Palette(project),
                        null, null, null, WeeklyEditor.JSON.readTree("{\"seconds\":900}"));
            });
            receipt = app.getBean(DayEdits.class).execute(command);
            assertThat(receipt).contains("accepted");
        }
        try (var app = start(dir)) {
            assertThat(app.getBean(DayEdits.class).execute(command)).isEqualTo(receipt);
            app.getBean(InteractionService.class).runAnonymous(() -> {
                var days = app.getBean(WorkingDays.class).listDays();
                assertThat(days).hasSize(1);
                assertThat(days.getFirst().getTotalHours()).isEqualByComparingTo("0.25");
            });
        }
    }
}
