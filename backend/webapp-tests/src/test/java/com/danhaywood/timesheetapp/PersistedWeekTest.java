package com.danhaywood.timesheetapp;

import java.net.URI;
import java.net.http.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import jakarta.persistence.EntityManagerFactory;
import graphql.schema.idl.SchemaPrinter;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.graphql.execution.GraphQlSource;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

import static com.danhaywood.timesheetapp.WeeklyEditor.JSON;
import static com.danhaywood.timesheetapp.WeekExamples.*;
import static org.assertj.core.api.Assertions.*;

@ActiveProfiles("default")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"eclipselink.session-name=persisted-week", "timesheet.password=fixture-test",
                "spring.datasource.url=jdbc:h2:mem:persistedWeek;DATABASE_TO_UPPER=false"})
class PersistedWeekTest {
    private static final Path CONTRACT = Path.of("../../contract");
    private static final Path EXPORT = CONTRACT.resolve("graphql");
    private static final String MONDAY = "2026-12-14";
    private static final String WEEK = "/data/simple/timesheet_WeeklyEditor/typedWeek";

    // Vary only server-side grants. Login, operation checks, action and repository are the real ones.
    static class Restricted implements WeekGrants {
        volatile Scope scope = DAN;
        public Scope forUser(String login) {
            if (!"owner".equals(login)) throw new SecurityException("Unknown operator");
            return scope;
        }
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class Grants {
        @Bean @Primary Restricted restricted() { return new Restricted(); }
    }

    @Value("${local.server.port}") int port;
    @Autowired Restricted grants;
    @Autowired EntityManagerFactory factory;

    @BeforeAll static void seed(@Autowired EntityManagerFactory factory) {
        factory.runInTransaction(WeekExamples::persist);
    }

    private long dayCount() {
        try (var em = factory.createEntityManager()) {
            return em.createQuery("select count(d) from WorkingDay d", Long.class).getSingleResult();
        }
    }

    private static void snapshot(String file, String value) throws Exception {
        var output = Path.of("target/graphql").resolve(file);
        Files.createDirectories(output.getParent());
        Files.writeString(output, value);
        if (!Boolean.getBoolean("exportWeek"))
            assertThat(output).hasSameTextualContentAs(EXPORT.resolve(file));
    }

    @Test void applicationSchema(@Autowired GraphQlSource source) throws Exception {
        var schema = new SchemaPrinter().print(source.schema());
        assertThat(schema).contains("typedWeek(monday: String!, owner: String!)").doesNotContain("trial_", "week(request: String!");
        snapshot("schema.graphqls", schema);
        snapshot("TypedWeek.graphql", EditorAccess.TYPED_WEEK);
        snapshot("MyWeek.graphql", EditorAccess.MY_WEEK);
    }

    private ObjectNode request(String owner, String monday) {
        var body = JSON.createObjectNode().put("operationName", "TypedWeek").put("query", EditorAccess.TYPED_WEEK);
        body.putObject("variables").put("owner", owner).put("monday", monday);
        return body;
    }

    private String origin() { return "http://127.0.0.1:" + port; }

    private HttpResponse<String> send(HttpClient client, ObjectNode body, String origin, boolean header, String method)
            throws Exception {
        var http = HttpRequest.newBuilder(URI.create(origin() + "/graphql"))
                .header("Content-Type", "application/json").header("Origin", origin);
        if (header) http.header("X-Timesheet", "1");
        return client.send(http.method(method, HttpRequest.BodyPublishers.ofString(body.toString())).build(),
                HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> post(HttpClient client, ObjectNode body) throws Exception {
        return send(client, body, origin(), true, "POST");
    }

    private ObjectNode week(HttpResponse<String> response) {
        assertThat(response.statusCode()).as(response.body()).isEqualTo(200);
        var json = JSON.readTree(response.body());
        assertThat(json.has("errors")).as(response.body()).isFalse();
        return (ObjectNode) json.at(WEEK);
    }

    private void compare(HttpClient client, String name, WeekGrants.Scope scope) throws Exception {
        grants.scope = scope;
        var request = request(scope.owners().iterator().next(), MONDAY);
        var response = post(client, request);
        var actual = week(response);
        var apollo = JSON.readTree(EXPORT.resolve("samples/" + name + ".apollo.json").toFile());
        assertThat(week(post(client, (ObjectNode) apollo))).isEqualTo(actual);
        var expected = JSON.readTree(CONTRACT.resolve("src/test/resources/" + name + ".json").toFile());
        for (var project : actual.required("projects")) {
            var rows = project.required("aliases");
            assertThat(rows.isArray()).isTrue();
            var aliases = ((ObjectNode) project).putArray("aliases");
            for (var row : rows) aliases.add(row.required("value").asString());
        }
        for (var day : actual.required("days")) for (var entry : day.required("activities")) {
            var rows = entry.required("ticketNumbers");
            var numbers = ((ObjectNode) entry).putArray("ticketNumbers");
            for (var row : rows) numbers.add(row.required("value").asString());
        }
        assertThat(actual).isEqualTo(expected);
        snapshot("samples/" + name + ".request.json", request + "\n");
        snapshot("samples/" + name + ".response.json", response.body());
    }

    @Test void compareCanonicalWeeks() throws Exception {
        var before = dayCount();
        try (var browser = EditorTest.login(port)) {
            compare(browser, "dan", DAN);
            compare(browser, "seb", SEB);
            compare(browser, "andi", ANDI);
        }
        assertThat(dayCount()).isEqualTo(before);
    }

    @Test void emptyWeek() throws Exception {
        grants.scope = DAN;
        var before = dayCount();
        try (var browser = EditorTest.login(port)) {
            var result = week(post(browser, request(id(1), "2026-12-21")));
            assertThat(result.required("clients").size()).isEqualTo(3);
            var days = result.required("days");
            assertThat(days.size()).isEqualTo(7);
            for (int i = 0; i < 7; i++) {
                var day = days.get(i);
                assertThat(day.required("date").asString()).isEqualTo("2026-12-" + (21 + i));
                assertThat(day.required("persisted").asBoolean()).isFalse();
                assertThat(day.required("revision").asLong()).isZero();
                assertThat(day.required("activities").size()).isZero();
            }
        }
        assertThat(dayCount()).isEqualTo(before);
    }

    @Test void restrictEvenWithinOneOwner() throws Exception {
        grants.scope = new WeekGrants.Scope(false, DAN.owners(), Set.of(id(2)), Set.of(id(3), id(33)), DAN.tickets());
        try (var browser = EditorTest.login(port)) {
            var result = week(post(browser, request(id(1), MONDAY)));
            assertThat(result.required("clients").size()).isOne();
            assertThat(result.required("projects").size()).isOne();
            assertThat(result.at("/projects/0/name").asString()).isEqualTo("TDA1");
            assertThat(result.at("/days/6/activities").size()).isEqualTo(2);
            assertThat(result.toString()).doesNotContain("TDA2", "Build", "BA-CM", "ECP", id(36));
        }
    }

    @Test void scopedChoices() throws Exception {
        var body = JSON.createObjectNode().put("query", EditorAccess.OWNERS);
        try (var browser = EditorTest.login(port)) {
            grants.scope = DAN;
            var path = "/data/simple/timesheet_WeeklyEditor/ownerChoices";
            var choices = JSON.readTree(JSON.readTree(post(browser, body).body()).at(path).asString());
            assertThat(choices.required("owners").size()).isOne();
            assertThat(choices.at("/owners/0/id").asString()).isEqualTo(id(1));
            assertThat(choices.required("preferred").asString()).isEqualTo(id(1));
            grants.scope = new WeekGrants.Scope(false, Set.of(), Set.of(), Set.of(), Set.of());
            assertThat(JSON.readTree(post(browser, body).body()).at(path).asString()).isEqualTo("{\"owners\":[]}");
        }
    }

    @Test void rejectOutsideScope() throws Exception {
        grants.scope = DAN;
        try (var browser = EditorTest.login(port)) {
            var save = JSON.createObjectNode().put("query", EditorAccess.SAVE);
            save.putObject("variables").put("input", JSON.createObjectNode().put("owner", id(1))
                    .put("operation", id(83)).toString());
            assertThat(post(browser, save).body()).contains("errors").doesNotContain("accepted", "TDA1");
            var denied = post(browser, request(id(50), MONDAY));
            assertThat(denied.body()).contains("errors").doesNotContain("Seb", "TDA1", "WI#001");
            var legacy = JSON.createObjectNode().put("query", EditorTest.WEEK);
            legacy.putObject("variables").put("input", "{\"monday\":\"2026-12-14\"}");
            assertThat(post(browser, legacy).statusCode()).isEqualTo(403);
            grants.scope = new WeekGrants.Scope(false, DAN.owners(), DAN.clients(), DAN.projects(), Set.of());
            assertThat(post(browser, request(id(1), MONDAY)).body()).contains("errors").doesNotContain("Design", "TDA1");
        }
    }

    @Test void protectOperation() throws Exception {
        grants.scope = DAN;
        var body = request(id(1), MONDAY);
        var query = EditorAccess.TYPED_WEEK;
        try (var browser = EditorTest.login(port); var anonymous = HttpClient.newHttpClient()) {
            assertThat(post(anonymous, body).statusCode()).isEqualTo(401);
            assertThat(send(browser, body, "https://elsewhere.invalid", true, "POST").statusCode()).isEqualTo(403);
            assertThat(send(browser, body, origin(), false, "POST").statusCode()).isEqualTo(403);
            assertThat(send(browser, body, origin(), true, "GET").statusCode()).isIn(403, 404, 405);
            var extra = body.deepCopy();
            ((ObjectNode) extra.required("variables")).put("client", "DSP");
            var missing = body.deepCopy();
            ((ObjectNode) missing.required("variables")).remove("monday");
            var wrong = body.deepCopy();
            ((ObjectNode) wrong.required("variables")).put("owner", 1);
            for (var bad : new ObjectNode[]{extra, missing, wrong, request("bad", MONDAY), request(id(1), "2026-12-15"),
                    request(id(1), "2026-02-30"), body.deepCopy().put("operationName", "Other"),
                    body.deepCopy().put("query", query.replace("name active", "name _meta { id } active")),
                    body.deepCopy().put("query", query + " query Other { simple { __typename } }"),
                    body.deepCopy().put("query", "{simple{timesheet_WorkingDays{listDays{date}}}}")})
                assertThat(post(browser, bad).statusCode()).as(bad.toString()).isEqualTo(403);
            assertThat(week(post(browser, body.put("query", "# Apollo\n" + query.replaceAll("\\s+", " "))))
                    .at("/owner/id").asString()).isEqualTo(id(1));
        }
    }
}
