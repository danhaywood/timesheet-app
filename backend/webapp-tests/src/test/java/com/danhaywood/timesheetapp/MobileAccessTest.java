package com.danhaywood.timesheetapp;

import java.net.URI;
import java.net.http.*;
import java.nio.file.*;
import java.util.Map;
import jakarta.persistence.EntityManagerFactory;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.*;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import static com.danhaywood.timesheetapp.WeeklyEditor.JSON;
import static org.assertj.core.api.Assertions.*;

@ActiveProfiles("default")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"eclipselink.session-name=mobile", "timesheet.password=fixture-test",
                "spring.datasource.url=jdbc:h2:mem:mobile;DATABASE_TO_UPPER=false",
                "server.forward-headers-strategy=framework",
                "timesheet.mobile.enabled=true", "timesheet.mobile.clients=[\" dsp \",\"unused\"]",
                "timesheet.serve.origin=https://mini.example.ts.net"})
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class MobileAccessTest {
    static final String EMAIL = "dan@example.org";
    static final String LOGIN = "Tailscale-User-Login";
    static final String MARKER = "X-Timesheet-Mobile";
    static final String ORIGIN = "https://mini.example.ts.net";
    static final Path SAMPLES = Path.of("../../contract/graphql/samples");
    @Value("${local.server.port}") int port;
    @Autowired EntityManagerFactory factory;
    @Autowired MobileAccess mobile;

    @BeforeAll static void seed(@Autowired EntityManagerFactory factory) {
        factory.runInTransaction(em -> WeekExamples.persist(em, EMAIL));
    }

    private String sample() throws Exception { return Files.readString(SAMPLES.resolve("mobile.apollo.json")); }

    private HttpRequest.Builder post(String body) {
        return HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/graphql"))
                .header("Content-Type","application/json").POST(HttpRequest.BodyPublishers.ofString(body));
    }

    private HttpResponse<String> send(HttpRequest.Builder builder) throws Exception {
        try (var client = HttpClient.newHttpClient()) {
            var result = client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
            assertThat(result.headers().allValues("Set-Cookie")).isEmpty();
            assertThat(result.headers().firstValue("Cache-Control")).contains("no-store");
            return result;
        }
    }

    private HttpRequest.Builder phone(String body) {
        return post(body).headers(MARKER, "1", LOGIN, EMAIL);
    }

    @Test @Order(1) void authenticatedRead() throws Exception {
        var before = counts();
        var response = send(phone(sample()).header("X-Forwarded-For", "100.64.0.7"));
        assertThat(response.statusCode()).as(response.body()).isEqualTo(200);
        assertThat(response.body()).doesNotContain("errors", EMAIL, "EXCLUDED", "ECP", "Seb", WeekExamples.id(51))
                .contains("DSP", "UNUSED", "OLD", "WI#001", "Design", WeekExamples.id(1));
        assertThat(send(phone(Files.readString(SAMPLES.resolve("mobile.request.json")))).body()).isEqualTo(response.body());
        assertThat(response.body()).isEqualTo(Files.readString(SAMPLES.resolve("mobile.response.json")));
        var empty = send(phone(sample().replace("2026-12-14", "2026-12-21")));
        var days = JSON.readTree(empty.body()).at("/data/simple/timesheet_WeeklyEditor/typedWeek/days");
        assertThat(days.size()).isEqualTo(7);
        for (var day : days) assertThat(day.required("persisted").asBoolean()).isFalse();
        assertThat(counts()).isEqualTo(before);
    }

    @Test void denyMixedOrUnknown() throws Exception {
        assertThat(send(post(sample()).header(MARKER,"1")).statusCode()).isEqualTo(401);
        for (String rejected : new String[]{"owner", "seb@example.org","dan@example.org,seb@example.org"})
            assertThat(send(post(sample()).headers(MARKER,"1", LOGIN,rejected)).statusCode()).isEqualTo(403);
        for (String header : new String[]{MARKER, LOGIN, "X-Timesheet", "Cookie", "Origin", "Authorization"})
            assertThat(send(phone(sample()).header(header, "1")).statusCode()).as(header).isEqualTo(403);
        assertThat(send(post(sample()).headers(MARKER,"0", LOGIN,EMAIL)).statusCode()).isEqualTo(403);
    }

    @Test void denyOtherOperations() throws Exception {
        var counts = counts();
        for (String bad : new String[]{Files.readString(SAMPLES.resolve("dan.apollo.json")),
                sample().replace("\"variables\":{", "\"email\":\"dan@example.org\",\"variables\":{"),
                sample().replace("\"variables\":{", "\"owner\":\"Dan\",\"variables\":{"),
                sample().replace("myWeek(", "receipt("),
                sample().replace("2026-12-14","2026-12-15"), sample().replace("notes","id"),
                sample().replace("\"variables\":{","\"variables\":{\"owner\":\""+ WeekExamples.id(50)+"\","),
                sample().replace("\"variables\":{","\"variables\":{\"email\":\""+EMAIL+"\","),
                JSON.writeValueAsString(Map.of("operationName","Owners","query",EditorAccess.OWNERS)),
                JSON.writeValueAsString(Map.of("operationName","Save","query",EditorAccess.SAVE,"variables",Map.of("input","{}"))),
                JSON.writeValueAsString(Map.of("operationName","MyWeek","query","query MyWeek { __schema { types { name } } }"))}) {
            var result = send(phone(bad));
            assertThat(result.statusCode()).as(bad).isEqualTo(403);
            assertThat(result.body()).doesNotContain("Design", "Dan", "Seb", "receipt");
        }
        assertThat(counts()).isEqualTo(counts);
    }

    private java.util.List<Long> counts() {
        try (var em = factory.createEntityManager()) {
            return java.util.List.of(em.createQuery("select count(d) from WorkingDay d", Long.class).getSingleResult(),
                    em.createQuery("select count(r) from EditorReceipt r", Long.class).getSingleResult());
        }
    }

    @Test void allowOneCodeContainingAComma() {
        var id = factory.callInTransaction(em -> {
            var combined = new Client("Combined", true, Client.TicketPolicy.OPTIONAL, "DSP,UNUSED");
            em.persist(combined);
            return combined.getUuid();
        });
        var selected = new MobileAccess(factory, true, "[\"DSP,UNUSED\"]", ORIGIN);
        assertThat(selected.resolve(EMAIL).scope().clients()).containsExactly(id);
    }

    @Test void denyInvalidConfiguration() {
        for (String codes : new String[]{"", "DSP,UNUSED", "[]", "[1]", "[\"DSP\",\" dsp\"]",
                "[\"DSP\",\"unknown\"]", "[\" \",\"DSP\"]", "[\"DSP\"] true"})
            assertThatThrownBy(() -> new MobileAccess(factory, true, codes, ORIGIN).resolve(EMAIL))
                    .isInstanceOf(SecurityException.class);
        assertThatThrownBy(() -> new MobileAccess(factory, false, "[\"DSP\"]", "").resolve(EMAIL))
                .isInstanceOf(SecurityException.class);
    }

    @Test @Order(2) void accessTracksLiveRecords() throws Exception {
        var before = mobile.resolve(EMAIL);
        assertThat(before.scope().administrator()).isFalse();
        factory.runInTransaction(em -> em.createQuery("select c from Client c where c.code='DSP'", Client.class)
                .getSingleResult().rename("Renamed client"));
        assertThat(send(phone(sample())).body()).contains("Renamed client", "WI#001").doesNotContain("PRIVATE");
        factory.runInTransaction(em -> em.createQuery("select o from TimesheetOwner o where o.name='Dan'", TimesheetOwner.class)
                .getSingleResult().toggleActive());
        assertThat(send(phone(sample())).statusCode()).isEqualTo(403);
        factory.runInTransaction(em -> em.createQuery("select o from TimesheetOwner o where o.name='Dan'", TimesheetOwner.class)
                .getSingleResult().toggleActive().assignTailscaleLogin("changed@example.org"));
        assertThat(send(phone(sample())).statusCode()).isEqualTo(403);
        assertThatThrownBy(() -> mobile.recheck(before.principal())).isInstanceOf(SecurityException.class);
        factory.runInTransaction(em -> em.createQuery("select o from TimesheetOwner o where o.name='Dan'", TimesheetOwner.class)
                .getSingleResult().assignTailscaleLogin(EMAIL));
    }

    @Test void uniqueBinding() {
        assertThatThrownBy(() -> factory.runInTransaction(em ->
                em.createQuery("select o from TimesheetOwner o where o.name='Seb'", TimesheetOwner.class)
                        .getSingleResult().assignTailscaleLogin(EMAIL))).isInstanceOf(jakarta.persistence.PersistenceException.class);
        assertThat(mobile.resolve(EMAIL).scope().owners()).containsExactly(WeekExamples.id(1));
    }

    private HttpResponse<String> browser(HttpClient client, String path, String origin, String body) throws Exception {
        var builder = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
                .headers(LOGIN, EMAIL, "X-Timesheet","1", "Origin", origin, "Content-Type","application/json",
                        "X-Forwarded-Host", "attacker.invalid", "X-Forwarded-Proto", "https");
        if (body != null) builder.POST(HttpRequest.BodyPublishers.ofString(body));
        return client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    @Test void browserStillNeedsWicketAndPrivateOrigin() throws Exception {
        var owners = JSON.writeValueAsString(Map.of("query", EditorAccess.OWNERS));
        try (var anonymous = HttpClient.newHttpClient(); var client = EditorTest.login(port)) {
            assertThat(browser(anonymous, "/graphql", ORIGIN, owners).statusCode()).isEqualTo(401);
            assertThat(browser(client, "/graphiql", ORIGIN, null).body()).contains("query TypedWeek");
            assertThat(browser(client, "/graphql", "https://attacker.invalid", owners).statusCode()).isEqualTo(403);
            assertThat(browser(client, "/graphql", ORIGIN, owners).body()).contains("Dan", "Seb", "Andi");
            assertThat(browser(client, "/graphql", ORIGIN, sample()).statusCode()).isEqualTo(403);
            var request = Files.readString(SAMPLES.resolve("seb.apollo.json"));
            assertThat(browser(client, "/graphql", ORIGIN, request).body()).contains("Seb");
            var view = factory.callInTransaction(em -> {
                var project = em.createQuery("select p from Project p where p.code='TDA1'", Project.class).getSingleResult();
                return new WeekView(java.util.List.of(), WeekExamples.id(1), java.util.List.of(new WeekView.Palette(project)),
                        java.util.List.of(), java.util.List.of(WeekView.Day.of(java.time.LocalDate.of(2028,1,3),null)));
            });
            var command = EditorTest.edit(view,0,"create",null,"{\"seconds\":900}");
            var write = JSON.writeValueAsString(Map.of("query",EditorAccess.SAVE,
                    "variables",Map.of("input",JSON.writeValueAsString(command))));
            assertThat(send(phone(write)).statusCode()).isEqualTo(403);
            assertThat(browser(client, "/graphql", "https://attacker.invalid", write).statusCode()).isEqualTo(403);
            assertThat(browser(client, "/graphql", ORIGIN, write).body()).contains("accepted");
            assertThat(browser(client, "/timesheet/logout", ORIGIN, "").statusCode()).isEqualTo(204);
            assertThat(browser(client, "/graphql", ORIGIN, owners).statusCode()).isEqualTo(401);
            assertThat(send(phone(sample())).statusCode()).isEqualTo(200);
        }
    }
}
