package com.danhaywood.timesheetapp;

import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.nio.file.Files;
import java.sql.DriverManager;
import java.time.LocalDate;
import java.util.UUID;
import org.apache.causeway.applib.services.iactn.InteractionService;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;

import static org.assertj.core.api.Assertions.assertThat;

class EditorRestartTest {
    static ConfigurableApplicationContext start(Path dir, String... options) {
        var args = new java.util.ArrayList<>(java.util.List.of("--spring.profiles.active=h2-test",
                "--spring.datasource.url=jdbc:h2:file:" + dir.resolve("bookings") + ";DATABASE_TO_UPPER=false", "--timesheet.password=fixture-restart",
                "--spring.datasource.username=sa", "--spring.datasource.password=", "--server.port=0", "--eclipselink.session-name=" + UUID.randomUUID()));
        args.addAll(java.util.List.of(options));
        return SpringApplication.run(TimesheetApplication.class, args.toArray(String[]::new));
    }

    private String readWeek(ConfigurableApplicationContext app, int status) throws Exception {
        String port = app.getEnvironment().getRequiredProperty("local.server.port");
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/graphql"))
                .headers("Content-Type", "application/json", "X-Timesheet-Mobile", "1",
                        "Tailscale-User-Login", "dan@example.org")
                .POST(HttpRequest.BodyPublishers.ofFile(Path.of("../../contract/graphql/samples/mobile.apollo.json")))
                .build();
        try (var client = HttpClient.newHttpClient()) {
            var response = client.send(request, HttpResponse.BodyHandlers.ofString());
            assertThat(response.statusCode()).as(response.body()).isEqualTo(status);
            return response.body();
        }
    }

    @Test void mobileAccessAcrossRestarts(@TempDir Path dir) throws Exception {
        String origin = "--timesheet.serve.origin=https://mini.example.ts.net";
        String expected;
        try (var app = start(dir, origin)) {
            var tx = app.getBean(InteractionService.class);
            var projects = app.getBean(Projects.class);
            tx.runAnonymous(() -> projects.createOwner("Dan", new BigDecimal("0.25"), true));
            readWeek(app, 403);
            tx.runAnonymous(() -> projects.owners().getFirst().assignTailscaleLogin("dan@example.org"));
            var empty = readWeek(app, 200);
            var week = WeeklyEditor.JSON.readTree(empty).at("/data/simple/timesheet_WeeklyEditor/typedWeek");
            assertThat(empty.replace(week.at("/owner/id").asString(), WeekExamples.id(1)))
                    .isEqualTo(Files.readString(Path.of("../../contract/graphql/samples/mobile-empty.response.json")));
            assertThat(week.required("days").size()).isEqualTo(7);
            for (String field : java.util.List.of("clients", "projects", "tickets"))
                assertThat(week.required(field).isEmpty()).isTrue();
            tx.runAnonymous(() -> {
                projects.createClient("DSP", true, Client.TicketPolicy.ITEMISED);
                var ecp = projects.createClient("ECP", false, Client.TicketPolicy.OPTIONAL);
                projects.create(ecp, "Work", "#112233", null).toggleActive();
                projects.createTicket(ecp, "PF-001");
            });
            expected = readWeek(app, 200);
            assertThat(expected).contains("DSP", "ECP", "WORK", "PF-001").doesNotContain("errors");
        }
        for (String list : java.util.List.of("[\"DSP\"]", "malformed")) {
            try (var app = start(dir, origin, "--timesheet.mobile.enabled=false", "--timesheet.mobile.clients=" + list)) {
                assertThat(readWeek(app, 200)).isEqualTo(expected);
            }
        }
        try (var app = start(dir)) {
            readWeek(app, 403);
        }
    }

    @Test void receiptAndDaySurviveUpgradeAndRestart(@TempDir Path dir) throws Exception {
        WeekView.Day before;
        InvoicingPeriod.Scope period;
        int initialCount;
        DayEdits.Command command;
        String receipt;
        try (var app = start(dir)) {
            var projects = app.getBean(Projects.class);
            var tx = app.getBean(InteractionService.class);
            tx.runAnonymous(() -> {
                assertThat(projects.owners()).isEmpty();
                var operator = projects.createOwner("Operator", new BigDecimal("0.25"), true);
                assertThat(operator.getTailscaleLogin()).isNull();
                operator.assignLogin("owner").assignTailscaleLogin("dan@example.org");
                var client = projects.createClient("Private", true, Client.TicketPolicy.OPTIONAL);
                projects.create(client, "Work", "#112233", "Legacy, Historic");
                projects.createTicket(client, "001");
            });
            var history = app.getBean(Flyway.class).info().applied();
            initialCount = history.length;
            assertThat(history[0].getScript()).isEqualTo("V20261224_0657__create_timesheet_schema.sql");
            var periods = app.getBean(InvoicingPeriods.class);
            tx.runAnonymous(() -> periods.createInvoicingPeriod(
                    projects.clients().getFirst(), LocalDate.of(2027, 1, 1), LocalDate.of(2027, 1, 31), "January"));
            period = tx.callAnonymous(() -> periods.invoicingPeriods().getFirst().scope());
            command = tx.callAnonymous(() -> {
                var owner = projects.owners().getFirst();
                var project = projects.listAll().getFirst();
                return new DayEdits.Command(UUID.randomUUID().toString(), owner.getUuid(), "create",
                        WeekView.Day.of(LocalDate.of(2027, 1, 1), null), new WeekView.Palette(project),
                        null, null, null, WeeklyEditor.JSON.readTree("{\"start\":36000,\"seconds\":900}"));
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

        // Keep the migrated file for inspection and recover the original cold copy separately.
        var snapshot = Files.copy(dir.resolve("bookings.mv.db"), dir.resolve("snapshot.mv.db"));
        var extra = Files.createDirectory(dir.resolve("extra"));
        Files.writeString(extra.resolve("V20990101_0001__index_activity_start.sql"),
                "CREATE INDEX TEST_ACTIVITY_START ON ACTIVITY(STARTTIME);");
        for (int attempt = 0; attempt < 3; attempt++) {
            boolean restore = attempt == 2;
            if (restore) {
                Files.move(dir.resolve("bookings.mv.db"), dir.resolve("upgraded.mv.db"));
                Files.copy(snapshot, dir.resolve("bookings.mv.db"));
            }
            String locations = "classpath:db/migration/h2" + (restore ? "" : ",filesystem:" + extra);
            try (var app = start(dir, "--spring.flyway.locations=" + locations)) {
                var info = app.getBean(Flyway.class).info();
                assertThat(info.applied()).hasSize(initialCount + (restore ? 0 : 1));
                assertThat(info.pending()).isEmpty();
                if (!restore) assertThat(info.current().getScript()).endsWith("__index_activity_start.sql");
                assertThat(app.getBean(DayEdits.class).execute(command)).isEqualTo(receipt);
                var projects = app.getBean(Projects.class);
                app.getBean(InteractionService.class).runAnonymous(() -> {
                    var owner = projects.owners().getFirst();
                    assertThat(owner.getUuid()).isEqualTo(command.owner());
                    assertThat(owner.getTailscaleLogin()).isEqualTo("dan@example.org");
                    var days = app.getBean(WorkingDays.class).listDays();
                    assertThat(days).hasSize(1);
                    var day = days.getFirst();
                    assertThat(WeekView.Day.of(day.getDate(), day)).isEqualTo(before);
                    assertThat(day.getActivities()).hasSize(1);
                    var activity = day.getActivities().getFirst();
                    assertThat(activity.getTicketNumbers()).isEqualTo("001");
                    assertThat(activity.getProject().getCode()).isEqualTo("WORK");
                    assertThat(day.getInvoicingPeriod().scope()).isEqualTo(period);
                    if (!restore) projects.createTicket(projects.clients().getFirst(), "NEXT-" + projects.tickets().size());
                });
            }
        }

        // Reconstruct the old columns on disk, including a flagged historical booking.
        String url = "jdbc:h2:file:" + dir.resolve("bookings") + ";DATABASE_TO_UPPER=false;IFEXISTS=TRUE";
        try (var db = DriverManager.getConnection(url, "sa", ""); var sql = db.createStatement()) {
            // The pre-origin fixture also predates the activity journal and its projection views.
            sql.execute("DROP TRIGGER journal_day; DROP TRIGGER journal_entry; DROP TRIGGER journal_ticket");
            sql.execute("DROP VIEW activity_entry_source; DROP VIEW activity_link_source");
            sql.execute("DROP TABLE activity_entry, activity_link, activity_day, activity_clock, activity_cursor, activity_receipt");
            sql.execute("ALTER TABLE TIMESHEETOWNER DROP COLUMN activity_writes");
            sql.execute("DELETE FROM flyway_schema_history WHERE script='V20261224_1730__activity_sync.sql'");
            sql.execute("ALTER TABLE PROJECT DROP COLUMN project_description");
            sql.execute("ALTER TABLE ACTIVITY ADD ARCHIVED BOOLEAN DEFAULT FALSE");
            sql.execute("ALTER TABLE ACTIVITY DROP COLUMN creation_origin");
            sql.execute("ALTER TABLE TIMESHEETOWNER DROP COLUMN records_times");
            assertThat(sql.executeUpdate("UPDATE ACTIVITY SET ARCHIVED = TRUE")).isOne();
        }
        var file = dir.resolve("bookings.mv.db");
        var backup = Files.copy(file, dir.resolve("before.mv.db"));
        try (var db = DriverManager.getConnection(url, "sa", ""); var sql = db.createStatement()) {
            sql.execute(Files.readString(Path.of("../migrations/typed-week.sql")));
            sql.execute(Files.readString(Path.of("../migrations/recording-prepare.sql")));
            var finish = Files.readString(Path.of("../migrations/recording-check.sql"));
            org.junit.jupiter.api.Assertions.assertThrows(java.sql.SQLException.class, () -> sql.execute(finish));
            assertThat(sql.executeUpdate("UPDATE TIMESHEETOWNER SET records_times=TRUE")).isOne();
            assertThat(sql.executeUpdate("UPDATE ACTIVITY SET creation_origin='WEB'")).isOne();
            sql.execute(finish);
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
                assertThat(operator.isRecordsTimes()).isTrue();
                assertThat(day.getActivities().getFirst().getOrigin()).isEqualTo(Activity.Origin.WEB);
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
            assertThat(db.getMetaData().getColumns(null, null, "ACTIVITY", "creation_origin").next()).isFalse();
            assertThat(db.getMetaData().getColumns(null, null, "PROJECT", "project_description").next()).isFalse();
        }
    }
}
