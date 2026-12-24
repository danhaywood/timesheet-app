package com.danhaywood.timesheetapp;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static com.danhaywood.timesheetapp.EditorRestartTest.start;
import static org.assertj.core.api.Assertions.*;

class MigrationTest {
    @TempDir Path dir;

    private Connection database() throws Exception {
        return DriverManager.getConnection("jdbc:h2:file:" + dir.resolve("bookings")
                + ";DATABASE_TO_UPPER=false", "sa", "");
    }

    private void refuses(String message, String... args) {
        assertThatThrownBy(() -> {
            try (var ignored = start(dir, args)) {
                fail("Unsafe database opened");
            }
        }).hasStackTraceContaining(message);
    }

    @Test void existingDayIsJournalledOnceOnUpgrade() throws Exception {
        String url = "jdbc:h2:file:" + dir.resolve("upgrade") + ";DATABASE_TO_UPPER=false";
        var source = new org.springframework.jdbc.datasource.DriverManagerDataSource(url,"sa","");
        Flyway.configure().dataSource(source).locations("classpath:db/migration/h2").target("20261224.1401").load().migrate();
        try (var db = source.getConnection(); var sql = db.createStatement()) {
            sql.execute("""
                    INSERT INTO TIMESHEETOWNER(ID,UUID,NAME,NAMEKEY,ACTIVE,records_times,tailscale_login)
                    VALUES(1,RANDOM_UUID(),'Dan','dan',TRUE,TRUE,'dan@example.org')""");
            sql.execute("INSERT INTO WORKINGDAY VALUES (2,0,DATE '2026-12-24',RANDOM_UUID(),7,1)");
        }
        for (int i = 0; i < 2; i++) {
            Flyway.configure().dataSource(source).locations("classpath:db/migration/h2").load().migrate();
            try (var db = source.getConnection(); var sql = db.createStatement();
                 var rows = sql.executeQuery("""
                         SELECT revision,activity_writes FROM activity_day h
                         JOIN TIMESHEETOWNER o ON o.ID=h.owner_key""")) {
                assertThat(rows.next()).isTrue();
                assertThat(rows.getLong(1)).isEqualTo(7);
                assertThat(rows.getBoolean(2)).isFalse();
                assertThat(rows.next()).isFalse();
            }
        }
    }

    @Test void emptyCatalogueRetainsIdentityAcrossStartup() throws Exception {
        String url = "jdbc:h2:file:" + dir.resolve("empty") + ";DATABASE_TO_UPPER=false";
        var source = new org.springframework.jdbc.datasource.DriverManagerDataSource(url, "sa", "");
        var flyway = Flyway.configure().dataSource(source).locations("classpath:db/migration/h2").load();
        flyway.migrate();
        var owner = WeekExamples.id(999);
        try (var db = source.getConnection(); var statement = db.createStatement()) {
            statement.execute("INSERT INTO TIMESHEETOWNER(ID,UUID,NAME,NAMEKEY,ACTIVE,records_times,tailscale_login) "
                    + "VALUES(1,'" + owner + "','Dan','dan',TRUE,TRUE,'dan@example.org')");
        }
        String principal = "mobile:" + owner + ":dan@example.org";
        var first = Catalogue.read(source, principal);
        assertThat(first.complete()).isTrue();
        assertThat(first.writable()).isFalse();
        assertThat(first.clients()).isEmpty();
        assertThat(first.projects()).isEmpty();
        assertThat(first.tickets()).isEmpty();
        assertThat(first.deletions()).isEmpty();
        flyway.migrate();
        assertThat(Catalogue.read(source, principal)).isEqualTo(first);
    }

    @Test void unmanagedTablesAreNeverAdopted() throws Exception {
        try (var db = database(); var sql = db.createStatement()) {
            sql.execute("CREATE TABLE CLIENT (ID INT PRIMARY KEY)");
        }
        refuses("non-empty schema");
        try (var db = database(); var sql = db.createStatement()) {
            sql.execute("INSERT INTO CLIENT VALUES (42)");
        }
        refuses("non-empty schema");
        try (var db = database(); var sql = db.createStatement();
             var rows = sql.executeQuery("SELECT ID FROM CLIENT")) {
            assertThat(rows.next()).isTrue();
            assertThat(rows.getInt(1)).isEqualTo(42);
            assertThat(db.getMetaData().getTables(null, "PUBLIC", "flyway_schema_history", null).next()).isFalse();
        }
    }

    @Test void rejectChangedMissingAndFutureMigrations() throws Exception {
        var extra = Files.createDirectory(dir.resolve("extra"));
        String locations = "--spring.flyway.locations=classpath:db/migration/h2,filesystem:" + extra;
        var first = extra.resolve("V20990101_0001__first.sql");
        Files.writeString(first, "CREATE TABLE FIRST_CHANGE (ID INT);");
        Files.writeString(extra.resolve("V20990101_0002__second.sql"), "CREATE TABLE SECOND_CHANGE (ID INT);");
        try (var app = start(dir, locations)) {
            assertThat(app.getBean(Flyway.class).info().current().getScript()).endsWith("__second.sql");
        }
        refuses("not resolved locally");
        Files.writeString(first, "CREATE TABLE DIFFERENT (ID INT);");
        refuses("checksum mismatch", locations);
        Files.delete(first);
        refuses("not resolved locally", locations);
        try (var db = database(); var sql = db.createStatement();
             var rows = sql.executeQuery("SELECT COUNT(*) FROM flyway_schema_history WHERE success AND version LIKE '2099%'")) {
            rows.next();
            assertThat(rows.getInt(1)).isEqualTo(2);
        }
    }

    @Test void failedSqlAbortsStartup() throws Exception {
        var extra = Files.createDirectory(dir.resolve("extra"));
        Files.writeString(extra.resolve("V20990101_0001__broken.sql"), "INSERT INTO NO_SUCH_TABLE VALUES (1);");
        refuses("NO_SUCH_TABLE", "--spring.flyway.locations=classpath:db/migration/h2,filesystem:" + extra);
    }
}
