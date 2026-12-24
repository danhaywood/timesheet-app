package com.danhaywood.timesheetapp;

import java.net.CookieManager;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.util.regex.Pattern;
import org.apache.causeway.applib.clock.VirtualClock;

import tools.jackson.databind.JsonNode;
import java.util.Map;
import org.apache.causeway.applib.services.iactn.InteractionService;
import org.apache.causeway.applib.services.iactn.InteractionContext;
import org.apache.causeway.applib.services.user.UserMemento;
import org.apache.causeway.applib.services.bookmark.BookmarkService;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.*;

@ActiveProfiles("demo")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"eclipselink.session-name=demo-test", "timesheet.password=fixture-test", "spring.datasource.url=${test.url.demo:jdbc:h2:mem:demo;DATABASE_TO_UPPER=false}"})
class EditorTest {
    static final String WEEK = "query Week($input:String!){simple{timesheet_WeeklyEditor{week(request:$input)}}}";
    @Value("${local.server.port}") int port;
    @Autowired WorkingDays days;
    @Autowired InteractionService interactions;
    private String root() { return "http://127.0.0.1:" + port; }

    private HttpClient login() throws Exception { return login(port); }

    static HttpClient login(int port) throws Exception {
        var browser = HttpClient.newBuilder().cookieHandler(new CookieManager())
                .followRedirects(HttpClient.Redirect.NORMAL).build();
        var page = browser.send(HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/wicket/"))
                .build(), HttpResponse.BodyHandlers.ofString());
        assertThat(page.body()).contains("signInForm").doesNotContain("Open Day", "Create Ticket", "Invoicing Periods");
        var action = Pattern.compile("<form[^>]+action=\"([^\"]+)").matcher(page.body());
        var zone = Pattern.compile("value=\"([0-9]+)\">Europe/London").matcher(page.body());
        assertThat(action.find()).isTrue();
        assertThat(zone.find()).isTrue();
        var request = HttpRequest.newBuilder(page.uri().resolve(action.group(1)))
                .header("Referer", page.uri().toString())
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString("username=owner&password=fixture-test&timezone=" + zone.group(1)));
        var home = browser.send(request.build(), HttpResponse.BodyHandlers.ofString());
        assertThat(home.body()).contains("Open Day", "Invoicing Periods").doesNotContain("Import Seb", "Weekly Timesheet");
        return browser;
    }

    private HttpResponse<String> call(HttpClient client, String query, String input, String origin) throws Exception {
        var body = WeeklyEditor.JSON.writeValueAsString(Map.of("query", query, "variables", Map.of("input", input)));
        return client.send(HttpRequest.newBuilder(URI.create(root() + "/graphql"))
                .header("Content-Type", "application/json").header("X-Timesheet","1").header("Origin",origin)
                .POST(HttpRequest.BodyPublishers.ofString(body)).build(), HttpResponse.BodyHandlers.ofString());
    }

    private JsonNode graph(HttpClient client, String query, String input) throws Exception {
        var response = call(client, query, input, root());
        assertThat(response.statusCode()).as(response.body()).isEqualTo(200);
        var result = WeeklyEditor.JSON.readTree(response.body());
        assertThat(result.has("errors")).as(response.body()).isFalse();
        var data = result.required("data");
        return WeeklyEditor.JSON.readTree(data.required("timesheet_WeeklyEditor__submit").asString());
    }

    private HttpResponse<String> get(HttpClient browser, String path) throws Exception {
        return browser.send(HttpRequest.newBuilder(URI.create(root() + path)).build(), HttpResponse.BodyHandlers.ofString());
    }

    @Test void landingPageAndScopedGraphiql() throws Exception {
        try (var anonymous = HttpClient.newHttpClient(); var client = login()) {
            var home = get(anonymous, "/");
            assertThat(home.statusCode()).isEqualTo(200);
            assertThat(home.body()).isEqualTo(get(anonymous, "/index.html").body())
                    .contains("/wicket/", "/graphiql", "POST /graphql",
                            ApplicationPages.editorAvailable() ? "/timesheet/index.html" : "-Peditor");
            assertThat(get(anonymous, "/graphiql").statusCode()).isEqualTo(302);
            assertThat(get(anonymous, "/graphiql/schema").statusCode()).isEqualTo(401);
            var page = get(client, "/graphiql");
            assertThat(page.body()).contains("query Owners", "query TypedWeek", "mutation Save", "2026-12-14");
            assertThat(get(client, "/graphiql/schema").body()).contains("__schema", "timesheet_WeeklyEditor__submit")
                    .doesNotContain("timesheet_WorkingDays", "timesheet_Activity");
            assertThat(call(client, WEEK, "{}", root()).statusCode()).isEqualTo(403);
            assertThat(call(client, "{ __schema { types { name } } }", "{}", root()).statusCode()).isEqualTo(403);
        }
    }

    @Test void serveHeadersCannotEnableMobileOrReplaceBrowserAuthentication() throws Exception {
        var body = WeeklyEditor.JSON.writeValueAsString(Map.of("query", EditorAccess.OWNERS));
        try (var browser = login(); var anonymous = HttpClient.newHttpClient()) {
            var request = HttpRequest.newBuilder(URI.create(root() + "/graphql"))
                    .headers("Content-Type", "application/json", "Tailscale-User-Login", "dan@example.org",
                            "Origin", root(), "X-Timesheet", "1")
                    .POST(HttpRequest.BodyPublishers.ofString(body)).build();
            assertThat(anonymous.send(request, HttpResponse.BodyHandlers.ofString()).statusCode()).isEqualTo(401);
            assertThat(browser.send(request, HttpResponse.BodyHandlers.ofString()).body()).contains("Dan", "Seb");
            var mobile = HttpRequest.newBuilder(request.uri())
                    .headers("Content-Type", "application/json", "Tailscale-User-Login", "dan@example.org",
                            "X-Timesheet-Mobile", "1")
                    .POST(HttpRequest.BodyPublishers.ofFile(java.nio.file.Path.of("../../contract/graphql/samples/mobile.apollo.json")))
                    .build();
            assertThat(anonymous.send(mobile, HttpResponse.BodyHandlers.ofString()).statusCode()).isEqualTo(403);
        }
    }

    @Test void authenticatedWeek() throws Exception {
        String input = "{\"monday\":\"2026-12-14\"}";
        try (var anonymous = HttpClient.newHttpClient(); var client = login()) {
            assertThat(call(anonymous, WEEK, input, root()).statusCode()).isEqualTo(401);
            for (String name : new String[]{"dan", "correct"}) {
                var document = TypedWeekTest.request(name).required("query").asString();
                assertThat(call(client, document, input, root()).statusCode()).isEqualTo(403);
            }
            for (String other : new String[]{"{rich{__typename}}","{simple{timesheet_WorkingDays{listDays{date}}}}",
                    "{simple{timesheet_Activity(object:{id:\"x\"}){notes}}}"}) {
                assertThat(call(client, other, input, root()).statusCode()).isEqualTo(403);
            }
            assertThat(call(client, WEEK, input, "https://elsewhere.invalid").statusCode()).isEqualTo(403);
            var count = interactions.callAnonymous(() -> days.listDays().size());
            var week = week(client, null, "2026-12-14");
            var view = WeeklyEditor.JSON.readTree(WeeklyEditor.JSON.writeValueAsString(week));
            assertThat(week.days()).hasSize(7);
            var dan = week.owners().stream().filter(o -> o.name().equals("Dan")).findFirst().orElseThrow();
            var andi = week.owners().stream().filter(o -> o.name().equals("Andi")).findFirst().orElseThrow();
            assertThat(week.owner()).isEqualTo(dan.id());
            var typed = WeeklyEditor.JSON.createObjectNode().put("query", EditorAccess.TYPED_WEEK);
            typed.putObject("variables").put("owner", dan.id()).put("monday", "2026-12-14");
            var response = client.send(HttpRequest.newBuilder(URI.create(root() + "/graphql"))
                    .header("Content-Type", "application/json").header("X-Timesheet", "1").header("Origin", root())
                    .POST(HttpRequest.BodyPublishers.ofString(typed.toString())).build(), HttpResponse.BodyHandlers.ofString());
            assertThat(response.statusCode()).isEqualTo(200);
            var read = WeeklyEditor.JSON.readTree(response.body());
            assertThat(read.has("errors")).as(response.body()).isFalse();
            var weekData = read.at("/data/simple/timesheet_WeeklyEditor/typedWeek");
            assertThat(weekData.at("/owner/id").asString()).isEqualTo(dan.id());
            assertThat(weekData.has("owners")).isFalse();
            assertThat(weekData.at("/days/0/activities/0/durationSeconds").asInt()).isEqualTo(2700);
            assertThat(view.at("/days/0/entries/0/seconds").asInt()).isEqualTo(45 * 60);
            assertThat(week(client, andi.id(), "2026-12-14").days().getFirst().entries().getFirst().seconds())
                    .isEqualTo(215 * 60);
            assertThat(view.at("/days/1/persisted").asBoolean()).isFalse();
            assertThat(view.toString()).doesNotContain("archived");
            assertThat(interactions.callAnonymous(() -> days.listDays().size())).isEqualTo(count);
            var denied = call(client, WEEK, "{\"owner\":\"unknown\",\"monday\":\"2026-12-14\"}", root());
            assertThat(denied.body()).doesNotContain("Dan", "Andi", "Seb");
        }
    }

    private WeekView week(HttpClient browser, String owner, String monday) throws Exception {
        return read(browser, root(), owner, monday);
    }

    private static JsonNode query(HttpClient browser, String root, String document, Map<String, String> variables)
            throws Exception {
        var json = WeeklyEditor.JSON;
        var body = json.writeValueAsString(Map.of("query", document, "variables", variables));
        var response = browser.send(HttpRequest.newBuilder(URI.create(root + "/graphql"))
                .header("Content-Type", "application/json").header("X-Timesheet", "1").header("Origin", root)
                .POST(HttpRequest.BodyPublishers.ofString(body)).build(), HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).as(response.body()).isEqualTo(200);
        var result = json.readTree(response.body());
        assertThat(result.has("errors")).as(response.body()).isFalse();
        return result.at("/data/simple/timesheet_WeeklyEditor");
    }

    static WeekView read(HttpClient browser, String root, String owner, String monday) throws Exception {
        var json = WeeklyEditor.JSON;
        var choices = json.readTree(query(browser, root, EditorAccess.OWNERS, Map.of()).required("ownerChoices").asString());
        var selected = owner == null ? choices.required("preferred").asString() : owner;
        var result = query(browser, root, EditorAccess.TYPED_WEEK, Map.of("owner", selected, "monday", monday));
        var week = json.treeToValue(result.required("typedWeek"), TypedWeek.class);
        assertThat(week.owner().id()).isEqualTo(selected);
        var owners = json.treeToValue(choices.required("owners"), WeekView.Owner[].class);
        var projects = week.projects().stream().map(p -> {
            var c = week.clients().stream().filter(it -> it.clientCode().equals(p.clientCode())).findFirst().orElseThrow();
            return new WeekView.Palette(p.projectCode(), p.revision(), p.name(), c.clientCode(), c.name(), c.revision(),
                    p.colour(), p.active(), c.ticketPrefix());
        }).toList();
        var tickets = week.tickets().stream().map(it -> new WeekView.WorkItem(it.ticketNumber(), it.revision(),
                it.clientCode(), it.ticketNumber(), it.summary())).toList();
        var days = week.days().stream().map(d -> new WeekView.Day(d.date(), d.persisted(), d.revision(),
                d.activities().stream().map(a -> new WeekView.Entry(a.id(), a.revision(), a.projectCode(),
                        a.startSecond(), a.durationSeconds(), a.notes(), a.ready() ? "Ready" : "Incomplete",
                        a.ticketNumbers().stream().map(TypedWeek.Alias::value).toList())).toList())).toList();
        return new WeekView(java.util.List.of(owners), selected, projects, tickets, days);
    }

    static DayEdits.Command edit(WeekView view, int index, String kind, String id, String patch) {
        return new DayEdits.Command(java.util.UUID.randomUUID().toString(), view.owner(), kind, view.days().get(index),
                view.projects().stream().filter(p -> p.name().equals("TDA1")).findFirst().orElseThrow(), id,
                null, null, WeeklyEditor.JSON.readTree(patch));
    }

    private JsonNode send(HttpClient client, DayEdits.Command cmd) throws Exception {
        return graph(client, EditorAccess.SAVE, WeeklyEditor.JSON.writeValueAsString(cmd));
    }

    @Test void writesThroughGeneratedViewerAndReplaysAfterCorrection() throws Exception {
        try (var client = login()) {
            var monday = "2027-01-04";
            var dan = week(client, null, monday).owners().stream().filter(o -> o.name().equals("Dan")).findFirst().orElseThrow();
            var view = week(client, dan.id(), monday);
            var create = edit(view, 0, "create", null, """
                    {"seconds":3600,"start":36000,"notes":"Build","ticketNumbers":["WI#00426"]}
                    """);
            assertThat(create.project().ticketPrefix()).isEqualTo("WI#");
            var result = send(client, create);
            assertThat(result.path("status").asString()).as(result.toString()).isEqualTo("accepted");
            var conflict = edit(view, 0, "create", null, "{\"start\":37800,\"seconds\":3600}");
            assertThat(send(client, conflict).path("status").asString()).isEqualTo("conflict");
            var saved = week(client, dan.id(), monday);
            assertThat(saved.days().getFirst().revision()).isEqualTo(result.path("revision").longValue());
            var entry = saved.days().getFirst().entries().getFirst();
            assertThat(entry.ticketNumbers()).hasSize(1);
            assertThat(saved.tickets()).extracting(WeekView.WorkItem::number).contains("WI#00426");
            for (var invalid : new String[]{"{\"origin\":\"ANDROID\"}", "{\"start\":null}"}) {
                var rejected = edit(saved, 0, "correct", entry.id(), invalid);
                assertThat(send(client, rejected).path("status").asString()).isEqualTo("invalid");
            }
            var notes = edit(saved, 0, "correct", entry.id(), "{\"notes\":\"Review\"}");
            assertThat(send(client, notes).path("status").asString()).isEqualTo("accepted");
            var current = week(client, dan.id(), monday);
            assertThat(current.days().getFirst().entries().getFirst().ticketNumbers()).isEqualTo(entry.ticketNumbers());
            assertThat(send(client, create)).isEqualTo(result);
            assertThat(send(client, edit(saved, 0, "delete", entry.id(), "{}")).path("status").asString())
                    .isEqualTo("conflict");
            assertThat(send(client, edit(current, 0, "correct", entry.id(), "{\"ticketNumbers\":[]}"))
                    .path("status").asString()).isEqualTo("accepted");
            var cleared = week(client, dan.id(), monday);
            assertThat(cleared.days().getFirst().entries().getFirst().ticketNumbers()).isEmpty();
            assertThat(send(client, edit(cleared, 0, "delete", entry.id(), "{}")).path("status").asString())
                    .isEqualTo("accepted");
            assertThat(week(client, dan.id(), monday).days().getFirst().entries()).isEmpty();
        }
    }

    @Test void concurrentFirstWritesAndBoundaryReplay() throws Exception {
        try (var client = login(); var pool = java.util.concurrent.Executors.newFixedThreadPool(2)) {
            var monday = "2027-02-01";
            var dan = week(client, null, monday).owners().stream().filter(o -> o.name().equals("Dan")).findFirst().orElseThrow();
            var view = week(client, dan.id(), monday);
            var first = edit(view, 0, "create", null, "{\"start\":36000,\"seconds\":3600}");
            var second = edit(view, 0, "create", null, "{\"start\":36000,\"seconds\":3600}");
            var a = pool.submit(() -> send(client, first));
            var b = pool.submit(() -> send(client, second));
            assertThat(java.util.List.of(a.get().get("status").asString(), b.get().get("status").asString()))
                    .containsExactlyInAnyOrder("accepted", "conflict");
            var next = edit(view, 0, "create", null, "{\"start\":39600,\"seconds\":3600}");
            assertThat(send(client, next).get("status").asString()).isEqualTo("accepted");
            var both = week(client, dan.id(), monday);
            var base = both.days().getFirst();
            var left = base.entries().getFirst();
            var right = base.entries().getLast();
            var operation = java.util.UUID.randomUUID().toString();
            var move = new DayEdits.Command(operation, dan.id(), "boundary", base, next.project(),
                    left.id(), right.id(), 40500, null);
            var receipt = send(client, move);
            assertThat(receipt.required("revision").longValue()).isEqualTo(base.revision() + 1);
            interactions.runAnonymous(() -> days.listDays().stream()
                    .filter(d -> d.getDate().toString().equals(monday)).findFirst().orElseThrow()
                    .getActivities().getFirst().adjustBoundary(java.time.LocalTime.of(11, 30)));
            assertThat(send(client, move)).isEqualTo(receipt);
            var changed = new DayEdits.Command(operation, dan.id(), "boundary", base, next.project(),
                    left.id(), right.id(), 39600, null);
            assertThat(send(client, changed).get("status").asString()).isEqualTo("invalid");
            var later = week(client, dan.id(), monday);
            assertThat(later.days().getFirst().entries().getLast().start()).isEqualTo(41400);
            var morning = edit(later, 0, "correct", left.id(), "{\"notes\":\"Morning\"}");
            var afternoon = edit(later, 0, "correct", right.id(), "{\"notes\":\"Independent\"}");
            assertThat(send(client, morning).get("status").asString()).isEqualTo("accepted");
            assertThat(send(client, afternoon).get("status").asString()).isEqualTo("accepted");
            assertThat(week(client, dan.id(), monday).days().getFirst().entries())
                    .extracting(WeekView.Entry::notes).containsExactly("Morning", "Independent");
        }
    }

    private DayEdits.Command correction(WeekView week, WeekView.Entry entry, WeekView.Palette target,
                                        DayEdits.Transfer transfer, long revision) {
        var source = week.projects().stream().filter(p -> p.id().equals(entry.project())).findFirst().orElseThrow();
        return new DayEdits.Command(java.util.UUID.randomUUID().toString(), week.owner(), "correct",
                week.days().getFirst(), source, entry.id(), null, null, WeeklyEditor.JSON.createObjectNode(),
                target, transfer, Map.of(entry.ticketNumbers().getFirst(), revision));
    }

    @Test void correctAndTransfer() throws Exception {
        try (var client = login()) {
            String monday = "2027-04-05";
            var initial = week(client, null, monday);
            var second = initial.projects().stream().filter(p -> p.name().equals("TDA2")).findFirst().orElseThrow();
            var foreign = initial.projects().stream().filter(p -> !p.client().equals(second.client())).findFirst().orElseThrow();
            var first = edit(initial, 0, "create", null, """
                    {"seconds":900,"start":36000,"ticketNumbers":["DEMO-101"]}
                    """);
            assertThat(send(client, first).required("status").asString()).isEqualTo("accepted");
            var saved = week(client, initial.owner(), monday);
            assertThat(send(client, edit(saved, 0, "create", null, """
                    {"seconds":900,"start":36900}
                    """)).required("status").asString()).isEqualTo("accepted");
            var base = week(client, initial.owner(), monday);
            var day = base.days().getFirst();
            var entry = day.entries().getFirst();
            var link = entry.ticketNumbers().getFirst();
            long version = base.tickets().stream().filter(it -> it.id().equals(link)).findFirst().orElseThrow().version();
            assertThat(send(client, correction(base, entry, foreign, null, version)).required("status").asString())
                    .isEqualTo("invalid");
            assertThat(send(client, correction(base, entry, second, null, version + 1)).required("status").asString())
                    .isEqualTo("conflict");
            assertThat(week(client, initial.owner(), monday)).isEqualTo(base);
            var change = correction(base, entry, second, null, version);
            var receipt = send(client, change);
            assertThat(receipt.required("revision").asLong()).isEqualTo(day.revision() + 1);
            var corrected = week(client, initial.owner(), monday);
            var source = corrected.days().getFirst().entries().getFirst();
            assertThat(source.project()).isEqualTo(second.id());
            assertThat(source.id()).isEqualTo(entry.id());
            assertThat(source.ticketNumbers()).containsExactly(link);
            var transfer = new DayEdits.Transfer(link, day.entries().getLast().id());
            var move = correction(corrected, source, first.project(), transfer, version);
            var moved = send(client, move);
            assertThat(moved.required("revision").asLong()).isEqualTo(day.revision() + 2);
            assertThat(send(client, move)).isEqualTo(moved);
            assertThat(send(client, change)).isEqualTo(receipt);
            assertThat(send(client, correction(corrected, source, first.project(), transfer, version))
                    .required("status").asString()).isEqualTo("conflict");
            var result = week(client, initial.owner(), monday).days().getFirst();
            assertThat(result.entries().getFirst().ticketNumbers()).isEmpty();
            assertThat(result.entries().getLast().ticketNumbers().getFirst()).isEqualTo(link);
        }
    }

    @Test void ticketScopeAndAtomicRejection() throws Exception {
        try (var client = login()) {
            var monday = "2027-03-01";
            var dan = week(client, null, monday).owners().stream().filter(o -> o.name().equals("Dan")).findFirst().orElseThrow();
            var view = week(client, dan.id(), monday);
            var ecp = view.tickets().stream().filter(t -> t.number().equals("DEMO-103")).findFirst().orElseThrow();
            var bad = edit(view, 0, "create", null, """
                    {"seconds":3600,"start":36000,"ticketNumbers":["NeverSaved",%s]}
                    """.formatted(WeeklyEditor.JSON.writeValueAsString(ecp.number())));
            var response = send(client, bad);
            assertThat(response.required("status").asString()).isEqualTo("conflict");
            var unchanged = week(client, dan.id(), monday);
            assertThat(unchanged.days().getFirst().persisted()).isFalse();
            assertThat(unchanged.tickets()).extracting(WeekView.WorkItem::number).doesNotContain("NeverSaved");
            var good = edit(view, 0, "create", null, """
                    {"seconds":3600,"start":36000,"ticketNumbers":[" demo-101 ","DSP-NEW"]}
                    """);
            assertThat(call(client, EditorAccess.SAVE, WeeklyEditor.JSON.writeValueAsString(good),
                    "https://elsewhere.invalid").statusCode()).isEqualTo(403);
            assertThat(week(client, dan.id(), monday).days().getFirst().persisted()).isFalse();
            assertThat(send(client, good).required("status").asString()).isEqualTo("accepted");
            var saved = week(client, dan.id(), monday);
            var old = view.tickets().stream().filter(t -> t.number().equals("DEMO-101")).findFirst().orElseThrow();
            var links = saved.days().getFirst().entries().getFirst().ticketNumbers();
            assertThat(links).hasSize(2).contains(old.id());
            assertThat(links).containsExactly("DEMO-101", "DSP-NEW");
            var captured = saved.days().getFirst().entries().getFirst();
            assertThat(captured.seconds()).isEqualTo(3600);
            assertThat(captured.status()).isEqualTo("Incomplete");
            var reconcile = edit(saved, 0, "correct", captured.id(), """
                    {"ticketNumbers":["DEMO-101"]}
                    """);
            assertThat(send(client, reconcile).required("status").asString()).isEqualTo("accepted");
            var ready = week(client, dan.id(), monday).days().getFirst().entries().getFirst();
            assertThat(ready.status()).isEqualTo("Ready");
            assertThat(ready.seconds()).isEqualTo(3600);
            assertThat(send(client, bad)).isEqualTo(response);
            var denied = new DayEdits.Command(good.operation(), "unknown", good.kind(), good.base(),
                    good.project(), null, null, null, good.patch());
            var rejected = call(client, EditorAccess.SAVE, WeeklyEditor.JSON.writeValueAsString(denied), root());
            assertThat(rejected.body()).doesNotContain("accepted", "DSP-NEW", "DEMO-101");
        }
    }

    @Test void logoutEndsEditorAccess() throws Exception {
        try (var client = login()) {
            var logout = HttpRequest.newBuilder(URI.create(root() + "/timesheet/logout"))
                    .header("X-Timesheet", "1").header("Origin", root())
                    .POST(HttpRequest.BodyPublishers.noBody()).build();
            assertThat(client.send(logout, HttpResponse.BodyHandlers.discarding()).statusCode()).isEqualTo(204);
            assertThat(call(client, EditorAccess.SAVE, "{}", root()).statusCode()).isEqualTo(401);
            assertThat(((CookieManager)client.cookieHandler().orElseThrow()).getCookieStore().getCookies())
                    .extracting(java.net.HttpCookie::getName).doesNotContain("causewayWicketRememberMe");
            var landing = HttpRequest.newBuilder(URI.create(root() + "/wicket/")).build();
            assertThat(client.send(landing, HttpResponse.BodyHandlers.ofString()).body()).contains("signInForm");
        }
    }

    @Autowired InvoicingPeriods periods;
    @Autowired org.apache.causeway.applib.services.factory.FactoryService factory;

    private InvoicingPeriod_importSeb launch(String label) {
        var selected = periods.invoicingPeriods().stream().filter(p -> p.getLabel().equals(label)).findFirst().orElseThrow();
        return factory.mixin(InvoicingPeriod_importSeb.class, selected);
    }
    @Autowired BookmarkService bookmarks;

    @Test void workingDaysCalendarGetsItsRangeFromThePeriodEvenWithoutActivities() throws Exception {
        var operator = InteractionContext.ofUserWithSystemDefaults(UserMemento.ofName("owner"));
        try (var client = login()) {
            for (var part : new String[]{"December 2026 Part 1", "December 2026 Part 2"}) {
                var bookmark = interactions.call(operator, () -> {
                    var selected = periods.invoicingPeriods().stream().filter(p -> p.getLabel().equals(part))
                            .findFirst().orElseThrow();
                    return bookmarks.bookmarkForElseFail(selected).stringify();
                });
                var html = get(client, "/wicket/object/" + bookmark).body();
                var start = part.endsWith("1") ? "2026-12-01" : "2026-12-12";
                var until = part.endsWith("1") ? "2026-12-12" : "2027-01-01";
                assertThat(html.contains("data-period-start=\"" + start + "\"")).as(part).isTrue();
                assertThat(html.contains("data-period-end=\"" + until + "\"")).as(part).isTrue();
            }
        }
    }

    @Test void weeklyLinkOpensTodayOrTheFirstDayOfTheSelectedPeriod() {
        var operator = InteractionContext.ofUserWithSystemDefaults(UserMemento.ofName("owner"))
                .withClock(VirtualClock.frozenAt(Instant.parse("2026-12-21T12:00:00Z")))
                .withTimeZone(java.time.ZoneOffset.UTC);
        var previous = RequestContextHolder.getRequestAttributes();
        var request = new MockHttpServletRequest();
        request.setContextPath("/app");
        try {
            RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
            interactions.run(operator, () -> {
                for (var period : periods.invoicingPeriods()) {
                    var action = factory.mixin(InvoicingPeriod_weeklyTimesheet.class, period);
                    assertThat(action.hideAct()).isEqualTo(!ApplicationPages.editorAvailable());
                    var date = period.getLabel().equals("December 2026 Part 1") ? "2026-12-01" : "2026-12-21";
                    assertThatCode(() -> assertThat(action.act().toString())
                            .isEqualTo("http://localhost/app/timesheet/index.html?date=" + date))
                            .doesNotThrowAnyException();
                }
            });
        } finally {
            RequestContextHolder.setRequestAttributes(previous);
        }
    }

    @Test void privateImportViewSurvivesBookmarkAndUpdatesTheWeeklyEditor() throws Exception {
        var operator = InteractionContext.ofUserWithSystemDefaults(UserMemento.ofName("owner"));
        var request = new MockHttpServletRequest();
        String cells = "07/12/2026\tNEW-1\tTitle\t2\t0.25\t<Planning>\r\n07/12/2026\tNEW-1\tTitle\t6\t0.75\t";
        request.addParameter("form:cells", cells);
        var previous = RequestContextHolder.getRequestAttributes();
        try (var client = login()) {
            RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
            assertThatThrownBy(() -> interactions.runAnonymous(() -> launch("December 2026 Part 1").act()))
                    .isInstanceOf(SecurityException.class);
            var bookmark = interactions.call(operator, () -> {
                assertThat(launch("December 2026").hideAct()).isTrue();
                assertThatIllegalArgumentException().isThrownBy(() -> launch("December 2026").act());
                var start = launch("December 2026 Part 2").act();
                assertThat(start.getInvoicingPeriod().getLabel()).isEqualTo("December 2026 Part 2");
                assertThat(start.getSpreadsheetCells()).contains("A–D", "A–F");
                assertThat(start.default0Preview()).isNull();
                assertThat(start.disableConfirm()).isNotNull();
                var conflict = start.preview(cells.replace("07/", "14/"));
                assertThat(conflict.getSummary()).contains("Resolve Conflict", "2026-12-14");
                assertThat(conflict.choices0ResolveConflict()).containsExactly("2026-12-14");
                assertThat(conflict.getConflicts()).contains("1.50 h recorded", "8.00 h pasted");
                assertThat(conflict.getExistingWork()).contains("DEMO-102");
                assertThat(conflict.disableConfirm()).isNotNull();
                var skipped = conflict.resolveConflict("2026-12-14", ImportSession.Resolution.SKIP);
                assertThat(skipped.disableConfirm()).contains("Nothing to save");
                var appended = skipped.resolveConflict("2026-12-14", ImportSession.Resolution.APPEND);
                assertThat(appended.getConflicts()).contains("9.50 h total");
                assertThat(appended.disableConfirm()).isNull();
                var replaced = appended.resolveConflict("2026-12-14", ImportSession.Resolution.REPLACE);
                assertThat(replaced.getConflicts()).contains("Replace");
                assertThat(replaced.disableConfirm()).isNull();
                assertThat(appended.disableConfirm()).isNotNull();
                var partOne = launch("December 2026 Part 1").act();
                assertThat(replaced.disableConfirm()).isNotNull();
                assertThat(replaced.disablePreview()).isNotNull();
                var excluded = partOne.preview("14/12/2026\tBAD\tExcluded\tbroken");
                assertThat(excluded.getIgnoredRows()).contains("incomplete subtotal", "Line 1", "2026-12-14");
                assertThat(excluded.disableConfirm()).contains("No work falls within");
                var preview = excluded.preview(cells.trim());
                assertThat(preview.getInvoicingPeriod().getLabel()).isEqualTo("December 2026 Part 1");
                assertThat(preview.getSpreadsheetCells()).isEqualTo(cells.replace("\r\n", "\n"));
                assertThat(preview.getSummary()).contains("8.00 h");
                assertThat(preview.getTickets()).contains("Create NEW-1");
                assertThat(preview.getProposedActivities()).contains("<Planning>", "6.00 h · Title");
                assertThat(preview.viewModelMemento()).doesNotContain("Planning", "NEW-1");
                assertThat(preview.disableConfirm()).isNull();
                return bookmarks.bookmarkForElseFail(preview);
            });
            RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(new MockHttpServletRequest()));
            interactions.run(operator, () -> {
                var other = bookmarks.lookup(bookmark, SebImportView.class).orElseThrow();
                assertThat(other.getInvoicingPeriod()).isNull();
                assertThat(other.disableConfirm()).isNotNull();
                assertThat(other.getSpreadsheetCells()).isNull();
                assertThat(other.confirm().getSummary()).doesNotContain("Saved", "Planning");
            });
            RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
            interactions.run(operator, () -> {
                var restored = bookmarks.lookup(bookmark, SebImportView.class).orElseThrow();
                assertThat(restored.getInvoicingPeriod().getLabel()).isEqualTo("December 2026 Part 1");
                assertThat(restored.default0Preview()).isEqualTo(cells.replace("\r\n", "\n"));
                assertThat(restored.cancel().getSummary()).contains("Cancelled");
                assertThat(restored.disableConfirm()).isNotNull();
            });
            String monday = "2026-12-07";
            var seb = week(client, null, monday).owners().stream().filter(o -> o.name().equals("Seb")).findFirst().orElseThrow();
            assertThat(week(client, seb.id(), monday).days().getFirst().persisted()).isFalse();
            interactions.run(operator, () -> {
                var first = launch("December 2026 Part 1").act().preview(cells);
                var edited = first.preview(cells.replace("Planning", "Edited"));
                assertThat(first.confirm().getSummary()).doesNotContain("Saved");
                var saved = edited.confirm();
                assertThat(saved.getInvoicingPeriod().getLabel()).isEqualTo("December 2026 Part 1");
                assertThat(saved.getSummary()).contains("Saved 2 activities", "Created 1 ticket");
                assertThat(saved.getSpreadsheetCells()).doesNotContain("Edited");
                assertThat(saved.default0Preview()).isNull();
                var repeat = saved.preview(cells.replace("Planning", "Edited"));
                assertThat(repeat.getSummary()).contains("0 to add");
                assertThat(repeat.disableConfirm()).isNotNull();
            });
            var view = week(client, seb.id(), monday);
            assertThat(view.days().getFirst().entries()).extracting(WeekView.Entry::seconds)
                    .containsExactlyInAnyOrder(7200L, 21600L);
            assertThat(view.days().getFirst().entries()).allMatch(e -> "Ready".equals(e.status()));
        } finally {
            RequestContextHolder.setRequestAttributes(previous);
        }
    }

    private InvoicingPeriod_importAndi andi(String label) {
        var period = periods.invoicingPeriods().stream().filter(p -> p.getLabel().equals(label)).findFirst().orElseThrow();
        return factory.mixin(InvoicingPeriod_importAndi.class, period);
    }

    @Test void andiReviewsArePrivateAndConfirmedMinutesAppearInBothViews() throws Exception {
        var operator = InteractionContext.ofUserWithSystemDefaults(UserMemento.ofName("owner"));
        var request = new MockHttpServletRequest();
        var previous = RequestContextHolder.getRequestAttributes();
        String source = "2026-12-28\t09:50\t11:59\t02:09" + "\t".repeat(12) + "ESPCWY-43\n"
                + "2026-12-28\t05:55\t09:30\t03:34" + "\t".repeat(12);
        request.addParameter("form:cells", source);
        try (var client = login()) {
            RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
            assertThatThrownBy(() -> interactions.runAnonymous(() -> andi("December 2026").act()))
                    .isInstanceOf(SecurityException.class);
            var bookmark = interactions.call(operator, () -> {
                assertThat(andi("December 2026 Part 1").hideAct()).isTrue();
                assertThatIllegalArgumentException().isThrownBy(() -> andi("December 2026 Part 1").act());
                var start = andi("December 2026").act();
                assertThat(start.getSpreadsheetCells()).contains("A–P", "A–D");
                assertThat(start.disableConfirm()).isNotNull();
                var conflict = start.preview("2026-12-14\t05:55\t09:30\t03:35\n2027-01-01\tbad");
                assertThat(conflict.getIgnoredRows()).contains("Line 2", "2027-01-01");
                assertThat(conflict.getExistingWork()).contains("Protected", "DEMO-103");
                assertThat(conflict.choices1ResolveConflict("2026-12-14")).containsExactly(ImportSession.Resolution.SKIP);
                var skipped = conflict.resolveConflict("2026-12-14", ImportSession.Resolution.SKIP);
                assertThat(skipped.disableConfirm()).contains("Nothing");
                var revised = skipped.preview("2026-12-14\t05:55\t09:30\t03:35");
                assertThat(revised.disableConfirm()).contains("Resolve Conflict");
                var preview = revised.preview(source.trim());
                assertThat(preview.default0Preview()).isEqualTo(source);
                assertThat(preview.getWarnings()).contains("03:34", "03:35");
                assertThat(preview.getSummary()).contains("344 min (5.73 h)");
                assertThat(preview.getProposedActivities()).contains("ESPCWY-43");
                assertThat(preview.disableConfirm()).isNull();
                assertThat(preview.viewModelMemento()).doesNotContain("ESPCWY", "2026");
                return bookmarks.bookmarkForElseFail(preview);
            });
            RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(new MockHttpServletRequest()));
            interactions.run(operator, () -> {
                var other = bookmarks.lookup(bookmark, AndiImportView.class).orElseThrow();
                assertThat(other.getSpreadsheetCells()).isNull();
                assertThat(other.confirm().getSummary()).doesNotContain("Saved", "ESPCWY");
            });
            RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
            interactions.run(operator, () -> {
                var restored = bookmarks.lookup(bookmark, AndiImportView.class).orElseThrow();
                assertThat(restored.getInvoicingPeriod().getLabel()).isEqualTo("December 2026");
                assertThat(restored.cancel().getSummary()).contains("Cancelled");
                assertThat(restored.disableConfirm()).isNotNull();
                var expired = andi("December 2026").act().preview(source);
                var session = request.getSession();
                var key = AndiImports.class.getName();
                var state = (ImportSession.State<?>) session.getAttribute(key);
                var review = (AndiImport.Review) state.review();
                session.setAttribute(key, new ImportSession.State<>(state.id(), state.access(), state.period(),
                        new AndiImport.Review(review.access(), Instant.EPOCH, source, review.preview(), Map.of()), null));
                assertThat(expired.getSpreadsheetCells()).isNull();
                assertThat(expired.confirm().getSummary()).contains("expired");
                var saved = andi("December 2026").act().preview(source).confirm();
                assertThat(saved.getSummary()).contains("Saved 2 activities", "344 min");
                var repeat = saved.preview(source.replace("ESPCWY-43", "changed"));
                assertThat(repeat.getProposedActivities()).contains("keeping different recorded notes");
                assertThat(repeat.disableConfirm()).contains("Nothing");
            });
            interactions.run(operator, () -> {
                var period = andi("December 2026").act().getInvoicingPeriod();
                assertThat(period.getWorkingDays()).anyMatch(d -> d.getDay().getDate().toString().equals("2026-12-28")
                        && d.getActivityCount() == 2 && d.getDay().getTotalHours().toString().equals("5.73"));
            });
            var id = week(client, null, "2026-12-28").owners().stream().filter(o -> o.name().equals("Andi"))
                    .findFirst().orElseThrow().id();
            var entries = week(client, id, "2026-12-28").days().getFirst().entries();
            assertThat(entries).extracting(WeekView.Entry::seconds).containsExactly(215 * 60L, 129 * 60L);
            assertThat(entries).allMatch(e -> e.ticketNumbers().isEmpty());
            assertThat(entries.getLast().notes()).isEqualTo("ESPCWY-43");
        } finally {
            RequestContextHolder.setRequestAttributes(previous);
        }
    }
}
