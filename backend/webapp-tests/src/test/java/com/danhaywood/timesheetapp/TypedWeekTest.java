package com.danhaywood.timesheetapp;

import java.net.URI;
import java.net.http.*;
import java.util.Map;
import java.util.Set;
import java.nio.file.Files;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.graphql.server.WebGraphQlRequest;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

import static com.danhaywood.timesheetapp.WeeklyEditor.JSON;
import static org.mockito.Mockito.*;
import java.nio.file.Path;
import graphql.schema.idl.SchemaPrinter;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.graphql.execution.GraphQlSource;
import org.springframework.test.context.ActiveProfiles;
import static org.assertj.core.api.Assertions.*;

@ActiveProfiles({"demo", "typed-week"})
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"eclipselink.session-name=typed-week", "timesheet.password=fixture-test",
                "spring.datasource.url=jdbc:h2:mem:typed;DATABASE_TO_UPPER=false"})
class TypedWeekTest {
    static final Path TRIAL = TrialWeeks.CONTRACT.resolve("graphql-trial");

    @Test void schema(@Autowired GraphQlSource source) throws Exception {
        var schema = new SchemaPrinter().print(source.schema());
        Files.writeString(Path.of("target/trial.graphqls"), schema);
        assertThat(schema).isEqualTo(Files.readString(TRIAL.resolve("src/main/graphql/schema.graphqls")));
    }

    @Value("${local.server.port}") int port;
    @Autowired TrialWeeks weeks;
    @Autowired WorkingDays days;
    @Autowired org.apache.causeway.applib.services.bookmark.BookmarkService bookmarks;
    @Autowired org.apache.causeway.applib.services.iactn.InteractionService interactions;
    @MockitoSpyBean EditorAccess access;

    static ObjectNode request(String name) {
        return (ObjectNode) JSON.readTree(TRIAL.resolve("samples/" + name + ".request.json").toFile());
    }

    private boolean allowControlRead;

    @BeforeEach void registerDocuments() {
        var read = request("dan").required("query").asString();
        var write = request("correct").required("query").asString();
        // Replace only the operation policy on this test instance, preserving the HTTP and identity checks.
        doAnswer(call -> {
            WebGraphQlRequest graph = call.getArgument(0);
            var vars = graph.getVariables();
            if (read.equals(graph.getDocument())) {
                return vars.keySet().equals(Set.of("owner", "monday"))
                        && vars.get("owner") instanceof String id && id.length() == 36
                        && "2026-12-14".equals(vars.get("monday"));
            }
            if (write.equals(graph.getDocument())) {
                return vars.size() == 1 && vars.get("correction") instanceof Map<?,?> input
                        && input.size() == 1 && input.get("id") instanceof String id && id.length() <= 250000;
            }
            return allowControlRead && EditorAccess.WEEK.equals(graph.getDocument()) && (boolean) call.callRealMethod();
        }).when(access).permittedOperation(any());
    }

    String origin() { return "http://127.0.0.1:" + port; }

    HttpResponse<String> send(HttpClient client, ObjectNode body, String origin, boolean header, boolean post)
            throws Exception {
        var req = HttpRequest.newBuilder(URI.create(origin() + "/graphql"))
                .header("Content-Type", "application/json").header("Origin", origin);
        if (header) req.header("X-Timesheet", "1");
        var json = HttpRequest.BodyPublishers.ofString(body.toString());
        return client.send(req.method(post ? "POST" : "GET", json).build(), HttpResponse.BodyHandlers.ofString());
    }

    JsonNode execute(HttpClient client, ObjectNode body) throws Exception {
        var response = send(client, body, origin(), true, true);
        assertThat(response.statusCode()).as(response.body()).isEqualTo(200);
        var result = JSON.readTree(response.body());
        assertThat(result.has("errors")).as(response.body()).isFalse();
        return result;
    }

    private void snapshot(String name, JsonNode result) throws Exception {
        var sample = TRIAL.resolve("samples/" + name + ".response.json");
        var json = JSON.writerWithDefaultPrettyPrinter().writeValueAsString(result) + "\n";
        if (Boolean.getBoolean("updateTrialResponses")) Files.writeString(sample, json);
        assertThat(json).isEqualTo(Files.readString(sample));
    }

    @Test void authorisedWeeks() throws Exception {
        var before = interactions.callAnonymous(() -> days.listDays().size());
        try (var client = EditorTest.login(port)) {
            for (var name : new String[]{"dan", "seb", "andi", "precision"}) {
                weeks.precisionProbe = name.equals("precision");
                var fixture = weeks.precisionProbe ? "dan" : name;
                var expected = (ObjectNode) TrialWeeks.fixture(fixture);
                assertThat(expected.has("schemaVersion")).isFalse();
                weeks.permit(expected.at("/owner/id").asString());
                if (weeks.precisionProbe)
                    ((ObjectNode) expected.required("owner")).put("revision", 9007199254740993L);
                for (var project : expected.required("projects")) {
                    var aliases = project.required("aliases");
                    var rows = ((ObjectNode) project).putArray("aliases");
                    for (var alias : aliases) rows.addObject().put("value", alias.asString());
                }
                var result = execute(client, request(fixture));
                assertThat(result.at("/data/simple/trial_Weeks/week").toString())
                        .isEqualTo(expected.toString());
                snapshot(name, result);
            }
        } finally {
            weeks.precisionProbe = false;
        }
        assertThat(interactions.callAnonymous(() -> days.listDays().size())).isEqualTo(before);
    }

    @Test void denyUnapprovedReads() throws Exception {
        var body = request("dan");
        weeks.permit(body.at("/variables/owner").asString());
        try (var client = EditorTest.login(port); var anonymous = HttpClient.newHttpClient()) {
            assertThat(send(anonymous, body, origin(), true, true).statusCode()).isEqualTo(401);
            assertThat(send(client, body, "https://elsewhere.invalid", true, true).statusCode()).isEqualTo(403);
            assertThat(send(client, body, origin(), false, true).statusCode()).isEqualTo(403);
            assertThat(send(client, body, origin(), true, false).statusCode()).isIn(403, 404, 405);
            var denied = send(client, request("seb"), origin(), true, true);
            assertThat(JSON.readTree(denied.body()).at("/data/simple/trial_Weeks/week").isObject()).isFalse();
            assertThat(denied.body()).contains("errors").doesNotContain("Seb", "TDA1", "WI#001");
            var extra = request("dan").put("query", body.required("query").asString().replace("name active", "name active _meta { id }"));
            var raw = request("dan").put("query", "{simple{timesheet_WorkingDays{listDays{date}}}}");
            var invalid = request("dan");
            ((ObjectNode) invalid.required("variables")).put("owner", 1);
            for (var bad : new ObjectNode[]{extra, raw, invalid})
                assertThat(send(client, bad, origin(), true, true).statusCode()).isEqualTo(403);
        }
    }

    private WeekView current(HttpClient client) throws Exception {
        var body = JSON.createObjectNode().put("query", EditorAccess.WEEK);
        body.putObject("variables").put("input", "{\"monday\":\"2026-12-14\"}");
        var json = execute(client, body).at("/data/simple/timesheet_WeeklyEditor/week").asString();
        return JSON.readValue(json, WeekView.class);
    }

    private JsonNode correct(HttpClient client, DayEdits.Command command, String status) throws Exception {
        var body = request("correct");
        var input = new TrialWeeks.Correction(JSON.writeValueAsString(command));
        var memento = interactions.callAnonymous(() -> bookmarks.bookmarkForElseFail(input).identifier());
        ((ObjectNode) body.at("/variables/correction")).put("id", memento);
        var result = execute(client, body);
        var receipt = result.at("/data/trial_Weeks__correct");
        if ("accepted".equals(status) && command.operation().equals(REPLACE)) snapshot("correct", result);
        assertThat(receipt.at("/operation/get").asString()).isEqualTo(command.operation());
        assertThat(receipt.at("/status/get").asString()).as(receipt.toString()).isEqualTo(status);
        return receipt;
    }

    private static WeekView.Entry first(WeekView view) {
        return view.days().getFirst().entries().getFirst();
    }

    private static final String REPLACE = "00000000-0000-4000-8000-000000000001";

    @Test void correctAndReplay() throws Exception {
        allowControlRead = true;
        try (var client = EditorTest.login(port)) {
            var base = current(client);
            weeks.permit(base.owner());
            var id = first(base).id();
            var retained = first(base).links().getFirst();
            assertThat(retained.seconds()).isEqualTo(2700L);
            var draft = EditorTest.edit(base, 0, "correct", id, """
                    {"tickets":[{"number":"DEMO-101"},{"number":"DSP-TRIAL"}]}
                    """);
            var replace = new DayEdits.Command(REPLACE, base.owner(), "correct", draft.base(),
                    draft.project(), id, null, null, draft.patch());
            var receipt = correct(client, replace, "accepted");
            assertThat(receipt.at("/revision/get").longValue()).isEqualTo(base.days().getFirst().revision() + 1);
            var after = current(client);
            assertThat(first(after).links()).hasSize(2).contains(retained);
            assertThat(first(after).notes()).isEqualTo(first(base).notes());
            correct(client, EditorTest.edit(base, 0, "correct", id, "{\"notes\":\"stale\"}"), "conflict");
            var invalid = EditorTest.edit(after, 0, "correct", id, """
                    {"notes":"rollback","tickets":[{"number":"NEW"},{"number":"NEW"}]}
                    """);
            correct(client, invalid, "invalid");
            assertThat(current(client)).isEqualTo(after);
            correct(client, EditorTest.edit(after, 0, "correct", id, "{\"notes\":null}"), "accepted");
            var cleared = current(client);
            assertThat(first(cleared).notes()).isNull();
            assertThat(first(cleared).links()).isEqualTo(first(after).links());
            assertThat(correct(client, replace, "accepted")).isEqualTo(receipt);
            var changed = new DayEdits.Command(replace.operation(), base.owner(), "correct", replace.base(),
                    replace.project(), id, null, null, JSON.readTree("{\"tickets\":[]}"));
            correct(client, changed, "invalid");
            assertThat(current(client)).isEqualTo(cleared);
            correct(client, EditorTest.edit(cleared, 0, "correct", id, "{\"tickets\":[]}"), "accepted");
            assertThat(first(current(client)).links()).isEmpty();
        }
    }
}
