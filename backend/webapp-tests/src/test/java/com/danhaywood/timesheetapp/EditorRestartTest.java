package com.danhaywood.timesheetapp;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.nio.file.Files;
import java.sql.DriverManager;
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
                "--spring.datasource.username=sa", "--spring.datasource.password=", "--server.port=0", "--eclipselink.session-name=" + UUID.randomUUID());
    }

    @Test void receiptAndDaySurviveUpgradeAndRestart(@TempDir Path dir) throws Exception {
        WeekView.Day before;
        DayEdits.Command command;
        String receipt;
        try (var app = start(dir)) {
            var projects = app.getBean(Projects.class);
            var tx = app.getBean(InteractionService.class);
            tx.runAnonymous(() -> {
                assertThat(projects.owners()).isEmpty();
                var operator = projects.createOwner("Operator", new BigDecimal("0.25"));
                assertThat(operator.getTailscaleLogin()).isNull();
                operator.assignLogin("owner").assignTailscaleLogin("dan@example.org");
                var client = projects.createClient("Private", true, Client.TicketPolicy.OPTIONAL);
                projects.create(client, "Work", "#112233", "Legacy, Historic");
                projects.createTicket(client, "001");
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
            var days = app.getBean(WorkingDays.class);
            tx.runAnonymous(() -> {
                var activity = days.listDays().getFirst().getActivities().getFirst();
                activity.addTicket(projects.tickets().getFirst());
                activity.getProject().toggleActive();
            });
            before = tx.callAnonymous(() -> {
                var day = days.listDays().getFirst();
                return WeekView.Day.of(day.getDate(), day);
            });
        }

        // Reconstruct the old columns on disk, including a flagged historical booking.
        String url = "jdbc:h2:file:" + dir.resolve("bookings") + ";DATABASE_TO_UPPER=false;IFEXISTS=TRUE";
        try (var db = DriverManager.getConnection(url, "sa", ""); var sql = db.createStatement()) {
            sql.execute("ALTER TABLE PROJECT DROP COLUMN project_description");
            sql.execute("ALTER TABLE ACTIVITY ADD ARCHIVED BOOLEAN DEFAULT FALSE");
            assertThat(sql.executeUpdate("UPDATE ACTIVITY SET ARCHIVED = TRUE")).isOne();
        }
        var file = dir.resolve("bookings.mv.db");
        var backup = Files.copy(file, dir.resolve("before.mv.db"));
        try (var db = DriverManager.getConnection(url, "sa", ""); var sql = db.createStatement()) {
            sql.execute(Files.readString(Path.of("../migrations/typed-week.sql")));
        }
        try (var app = start(dir)) {
            assertThat(app.getBean(DayEdits.class).execute(command)).isEqualTo(receipt);
            app.getBean(InteractionService.class).runAnonymous(() -> {
                var operator = app.getBean(Projects.class).owners().getFirst();
                assertThat(operator.getUuid()).isEqualTo(command.owner());
                assertThat(operator.getLogin()).isEqualTo("owner");
                assertThat(operator.getTailscaleLogin()).isEqualTo("dan@example.org");
                operator.assignTailscaleLogin(null);
                var days = app.getBean(WorkingDays.class).listDays();
                assertThat(days).hasSize(1);
                var day = days.getFirst();
                assertThat(WeekView.Day.of(day.getDate(), day)).isEqualTo(before);
                var project = day.getActivities().getFirst().getProject();
                assertThat(project.isActive()).isFalse();
                assertThat(project.getDescription()).isNull();
                project.describe("Historic work");
                assertThat(days.getFirst().getTotalHours()).isEqualByComparingTo("0.25");
            });
        }
        try (var app = start(dir)) {
            app.getBean(InteractionService.class).runAnonymous(() -> {
                assertThat(app.getBean(Projects.class).owners().getFirst().getTailscaleLogin()).isNull();
                var project = app.getBean(Projects.class).listAll().getFirst();
                assertThat(project.getAliases()).isEqualTo("Legacy, Historic");
                assertThat(project.getDescription()).isEqualTo("Historic work");
                project.describe(null);
            });
        }
        Files.copy(backup, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        try (var db = DriverManager.getConnection(url, "sa", ""); var sql = db.createStatement();
             var rows = sql.executeQuery("SELECT ARCHIVED FROM ACTIVITY")) {
            assertThat(rows.next()).isTrue();
            assertThat(rows.getBoolean(1)).isTrue();
            assertThat(db.getMetaData().getColumns(null, null, "PROJECT", "project_description").next()).isFalse();
        }
    }
}
