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
                "spring.datasource.url=${test.url.mobile:jdbc:h2:mem:mobile;DATABASE_TO_UPPER=false}",
                "server.forward-headers-strategy=framework",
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
    @Autowired Projects projects;
    @Autowired org.apache.causeway.applib.services.iactn.InteractionService interactions;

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
        assertThat(response.body()).doesNotContain("errors", EMAIL, "Seb", "Andi", WeekExamples.id(51), WeekExamples.id(41))
                .contains("DSP", "UNUSED", "ECP", "PF-001", "EXCLUDED", "PRIVATE", "OLD", "WI#001", "Design", WeekExamples.id(1));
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

    @Test @Order(2) void accessTracksLiveRecords() throws Exception {
        var before = mobile.resolve(EMAIL);
        assertThat(before.scope().administrator()).isFalse();
        factory.runInTransaction(em -> em.createQuery("select c from Client c where c.code='DSP'", Client.class)
                .getSingleResult().rename("Renamed client"));
        assertThat(send(phone(sample())).body()).contains("Renamed client", "WI#001", "PRIVATE");
        factory.runInTransaction(em -> em.createQuery("select o from TimesheetOwner o where o.name='Dan'", TimesheetOwner.class)
                .getSingleResult().toggleActive());
        assertThat(send(phone(sample())).statusCode()).isEqualTo(403);
        factory.runInTransaction(em -> em.createQuery("select o from TimesheetOwner o where o.name='Dan'", TimesheetOwner.class)
                .getSingleResult().toggleActive().assignTailscaleLogin("changed@example.org"));
        assertThat(send(phone(sample())).statusCode()).isEqualTo(403);
        factory.runInTransaction(em -> em.createQuery("select o from TimesheetOwner o where o.name='Seb'", TimesheetOwner.class)
                .getSingleResult().assignTailscaleLogin(EMAIL));
        assertThat(mobile.resolve(EMAIL).scope().owners()).containsExactly(WeekExamples.id(50));
        assertThatThrownBy(() -> mobile.recheck(before.principal())).isInstanceOf(SecurityException.class);
        factory.runInTransaction(em -> em.createQuery("select o from TimesheetOwner o where o.name='Seb'", TimesheetOwner.class)
                .getSingleResult().assignTailscaleLogin(null));
        assertThat(send(phone(sample())).statusCode()).isEqualTo(403);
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
            var command = EditorTest.edit(view,0,"create",null,"{\"seconds\":900,\"start\":36000}");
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

    private String envelope(String name, Map<String,String> vars) throws Exception {
        return JSON.writeValueAsString(Map.of("query", Files.readString(SAMPLES.getParent().resolve(name + ".graphql")),
                "operationName", name, "variables", vars));
    }

    private void permission(boolean grant) {
        factory.runInTransaction(em -> {
            var owner = em.createQuery("select o from TimesheetOwner o where o.name='Dan'", TimesheetOwner.class)
                    .getSingleResult();
            if (grant) owner.grantCatalogueWrites();
            else owner.revokeCatalogueWrites();
        });
    }

    private String change(String body) throws Exception {
        var response = send(phone(body));
        assertThat(response.body()).doesNotContain("errors");
        return JSON.readTree(response.body()).at("/data/timesheet_WeeklyEditor__applyCatalogueChange").asString();
    }

    private static void capture(String file, String content) throws Exception {
        if (Boolean.getBoolean("exportCatalogue")) Files.writeString(SAMPLES.resolve(file), content);
        else assertThat(JSON.readTree(content)).isEqualTo(JSON.readTree(SAMPLES.resolve(file).toFile()));
    }

    @Test @Order(3) void catalogue() throws Exception {
        factory.runInTransaction(em -> em.createNativeQuery("UPDATE catalogue_identity SET dataset_id=?,restore_id=?")
                .setParameter(1, WeekExamples.id(901)).setParameter(2, WeekExamples.id(902)).executeUpdate());
        var query = envelope("MyCatalogue", Map.of());
        var response = send(phone(query));
        assertThat(response.body()).doesNotContain("errors", "Seb", "Dan", "activities").contains("ALL_CATALOGUE");
        capture("catalogue.request.json", query);
        capture("catalogue.response.json", response.body());
        var snapshot = JSON.readTree(response.body()).at("/data/simple/timesheet_WeeklyEditor/myCatalogue");
        assertThat(snapshot.get("writable").asBoolean()).isFalse();
        var dsp = snapshot.get("clients").get(0);
        var cmd = JSON.createObjectNode().put("datasetId", WeekExamples.id(901)).put("restoreId", WeekExamples.id(902))
                .put("ownerId", WeekExamples.id(1)).put("operation", WeekExamples.id(903))
                .put("kind", "TICKET").put("action", "CREATE").put("key", "002")
                .putNull("generation").putNull("revision");
        cmd.putObject("parent").put("clientCode", "DSP").put("generation", WeekExamples.id(2))
                .put("revision", dsp.get("revision").asLong());
        cmd.putObject("values").putNull("summary").put("description", "Offline");
        var write = envelope("ApplyCatalogueChange", Map.of("input", cmd.toString()));
        assertThat(send(phone(write)).statusCode()).isEqualTo(403);
        permission(true);
        try {
            capture("catalogue-write.request.json", write);
            String result;
            try (var pool = java.util.concurrent.Executors.newFixedThreadPool(2)) {
                var a = pool.submit(() -> change(write));
                var b = pool.submit(() -> change(write));
                result = a.get();
                assertThat(b.get()).isEqualTo(result);
            }
            assertThat(result).contains("ACCEPTED");
            var receipt = JSON.readTree(result);
            var canonical = (tools.jackson.databind.node.ObjectNode) receipt.deepCopy();
            canonical.put("generation", WeekExamples.id(904));
            capture("catalogue-write.response.json", JSON.writeValueAsString(Map.of("data",
                    Map.of("timesheet_WeeklyEditor__applyCatalogueChange", canonical.toString()))));
            var principal = mobile.resolve(EMAIL).principal();
            factory.runInTransaction(em -> em.createQuery("select t from Ticket t where t.number='002'", Ticket.class)
                    .getSingleResult().describe("Web", null));
            assertThat(change(write)).isEqualTo(result);
            var stale = cmd.deepCopy().put("operation", WeekExamples.id(905)).put("action", "UPDATE")
                    .put("generation", receipt.get("generation").asString()).put("revision", receipt.get("revision").asLong());
            var conflict = CatalogueChanges.execute(factory, principal, stale.toString());
            assertThat(conflict).contains("CONFLICT");
            assertThat(CatalogueChanges.execute(factory, principal, stale.toString())).isEqualTo(conflict);
            assertThatThrownBy(() -> CatalogueChanges.execute(factory, principal, stale.put("key","003").toString()))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> CatalogueChanges.execute(factory, principal,
                    cmd.deepCopy().put("restoreId", WeekExamples.id(999)).toString())).isInstanceOf(SecurityException.class);
            var linked = factory.callInTransaction(em -> em.createQuery("select t from Ticket t where t.number='WI#001'",
                    Ticket.class).getSingleResult());
            var delete = cmd.deepCopy().put("operation", WeekExamples.id(906)).put("action", "DELETE")
                    .put("key", linked.getNumber()).put("generation", linked.getUuid())
                    .put("revision", linked.version()).putNull("values");
            assertThat(CatalogueChanges.execute(factory, principal, delete.toString())).contains("IN_USE");
            var current = factory.callInTransaction(em -> em.createQuery("select t from Ticket t where t.number='002'",
                    Ticket.class).getSingleResult());
            assertThat(current.getSummary()).isEqualTo("Web");
            delete.put("operation", WeekExamples.id(907)).put("key","002").put("generation", current.getUuid())
                    .put("revision",current.version());
            assertThat(CatalogueChanges.execute(factory, principal, delete.toString())).contains("ACCEPTED");
            assertThat(send(phone(query)).body()).contains(current.getUuid());
            cmd.put("operation", WeekExamples.id(908));
            assertThat(CatalogueChanges.execute(factory, principal, cmd.toString())).contains("CONFLICT");
            cmd.put("operation", WeekExamples.id(909)).put("generation", current.getUuid());
            assertThat(CatalogueChanges.execute(factory, principal, cmd.toString())).contains("ACCEPTED")
                    .doesNotContain(current.getUuid());
            assertThat(change(write)).isEqualTo(result);
        } finally {
            permission(false);
        }
        assertThat(send(phone(write)).statusCode()).isEqualTo(403);
    }

    @Test @Order(4) void clientAndProjectLifecycle() throws Exception {
        var principal = mobile.resolve(EMAIL).principal();
        permission(true);
        try {
            var cmd = JSON.createObjectNode().put("datasetId", WeekExamples.id(901)).put("restoreId", WeekExamples.id(902))
                    .put("ownerId", WeekExamples.id(1)).put("operation", WeekExamples.id(920))
                    .put("kind", "CLIENT").put("action", "CREATE").put("key", "NEW")
                    .putNull("generation").putNull("revision").putNull("parent");
            cmd.putObject("values").put("name","New client").put("included",true)
                    .put("ticketPolicy","OPTIONAL").putNull("ticketPrefix");
            for (var invalid : java.util.List.of(cmd.toString().replace("\"included\":true", "\"included\":1"),
                    cmd.toString().replace("\"name\":", "\"name\":null,\"name\":"),
                    cmd.toString().replace(",\"ticketPrefix\":null",""), cmd + "{}")) {
                assertThatThrownBy(() -> CatalogueCommand.decode(invalid)).isInstanceOf(RuntimeException.class);
            }
            // Force a failure after the client flush and verify that the client and receipt both roll back.
            factory.runInTransaction(em -> em.createNativeQuery(
                    "ALTER TABLE catalogue_receipt ADD CONSTRAINT reject_operation CHECK(operation_id <> '"
                    + WeekExamples.id(920) + "')").executeUpdate());
            try {
                assertThatThrownBy(() -> CatalogueChanges.execute(factory, principal, cmd.toString()))
                        .isInstanceOf(jakarta.persistence.PersistenceException.class);
            } finally {
                factory.runInTransaction(em -> em.createNativeQuery(
                        "ALTER TABLE catalogue_receipt DROP CONSTRAINT reject_operation").executeUpdate());
            }
            var client = JSON.readTree(CatalogueChanges.execute(factory, principal, cmd.toString()));
            assertThat(client.get("status").asString()).isEqualTo("ACCEPTED");
            var del = cmd.deepCopy().put("operation", WeekExamples.id(921)).put("action","DELETE")
                    .put("generation",client.get("generation").asString()).put("revision",client.get("revision").asLong())
                    .putNull("values");
            cmd.put("kind","PROJECT").put("key","TDA3").put("operation",WeekExamples.id(922));
            cmd.putObject("parent").put("clientCode","NEW").put("generation",client.get("generation").asString())
                    .put("revision",client.get("revision").asLong());
            cmd.putObject("values").put("name","TDA3").put("colour","#4772E8").put("palettePosition",Integer.MAX_VALUE)
                    .put("active",true).put("description","Offline").putArray("aliases").add("Alias");
            var recreate = cmd.deepCopy();
            var created = JSON.readTree(CatalogueChanges.execute(factory, principal, cmd.toString()));
            assertThat(created.get("status").asString()).isEqualTo("ACCEPTED");
            interactions.runAnonymous(() -> {
                var ecp = projects.clients().stream().filter(c -> c.getCode().equals("ECP")).findFirst().orElseThrow();
                var next = projects.create(ecp, "AFTER-MAX", "#4772E8", null);
                assertThat(next.getPalettePosition()).isEqualTo(Integer.MAX_VALUE);
            });
            assertThat(CatalogueChanges.execute(factory, principal, del.toString())).contains("IN_USE");
            cmd.put("action","UPDATE").put("operation",WeekExamples.id(923))
                    .put("generation",created.get("generation").asString()).put("revision",created.get("revision").asLong());
            ((tools.jackson.databind.node.ObjectNode) cmd.get("values")).putNull("description").put("active",false);
            var updated = JSON.readTree(CatalogueChanges.execute(factory, principal, cmd.toString()));
            assertThat(updated.get("revision").asLong()).isGreaterThan(created.get("revision").asLong());
            cmd.put("action","DELETE").put("operation",WeekExamples.id(924))
                    .put("revision",updated.get("revision").asLong()).putNull("values");
            assertThat(CatalogueChanges.execute(factory, principal, cmd.toString())).contains("ACCEPTED");
            assertThat(CatalogueChanges.execute(factory, principal, del.toString())).contains("IN_USE");
            var updatedParent = factory.callInTransaction(em -> em.createQuery(
                    "select c from Client c where c.code='NEW'", Client.class).getSingleResult());
            del.put("operation", WeekExamples.id(925)).put("revision", updatedParent.version());
            assertThat(CatalogueChanges.execute(factory, principal, del.toString())).contains("IN_USE");
            var other = factory.callInTransaction(em -> em.createQuery(
                    "select c from Client c where c.code='ECP'", Client.class).getSingleResult());
            recreate.put("operation", WeekExamples.id(926)).put("generation", created.get("generation").asString());
            recreate.putObject("parent").put("clientCode", "ECP").put("generation", other.getUuid())
                    .put("revision", other.version());
            assertThat(CatalogueChanges.execute(factory, principal, recreate.toString())).contains("REJECTED");
            factory.runInTransaction(em -> em.createQuery("select o from TimesheetOwner o where o.name='Dan'", TimesheetOwner.class)
                    .getSingleResult().assignTailscaleLogin(null).assignTailscaleLogin(EMAIL));
            assertThat(mobile.resolve(EMAIL).writable()).isFalse();
            assertThatThrownBy(() -> CatalogueChanges.execute(factory, principal, cmd.toString()))
                    .isInstanceOf(SecurityException.class);
        } finally {
            permission(false);
        }
    }

    @Test @Order(5) void consistentReadAndCompetingCreate() throws Exception {
        permission(true);
        var principal = mobile.resolve(EMAIL).principal();
        try (var pool = java.util.concurrent.Executors.newFixedThreadPool(2);
             var web = factory.createEntityManager()) {
            var parent = web.createQuery("select c from Client c where c.code='DSP'", Client.class).getSingleResult();
            var cmd = JSON.createObjectNode().put("datasetId", WeekExamples.id(901)).put("restoreId", WeekExamples.id(902))
                    .put("ownerId", WeekExamples.id(1)).put("operation", WeekExamples.id(950))
                    .put("kind", "TICKET").put("action", "CREATE").put("key", "RACE-24")
                    .putNull("generation").putNull("revision");
            cmd.putObject("parent").put("clientCode", parent.getCode()).put("generation", parent.getUuid())
                    .put("revision", parent.version());
            cmd.putObject("values").putNull("summary").putNull("description");
            var first = cmd.toString();
            var second = cmd.put("operation", WeekExamples.id(951)).toString();
            var a = pool.submit(() -> CatalogueChanges.execute(factory, principal, first));
            var b = pool.submit(() -> CatalogueChanges.execute(factory, principal, second));
            assertThat(java.util.List.of(JSON.readTree(a.get()).get("status").asString(),
                    JSON.readTree(b.get()).get("status").asString())).containsExactlyInAnyOrder("CONFLICT", "ACCEPTED");

            web.getTransaction().begin();
            try {
                parent.rename("Uncommitted web edit");
                web.flush();
                var response = send(phone(envelope("MyCatalogue", Map.of())));
                assertThat(response.body()).contains("Renamed client").doesNotContain("Uncommitted web edit");
                var pending = pool.submit(() -> CatalogueChanges.execute(factory, principal,
                        cmd.put("operation", WeekExamples.id(952)).put("key", "RACE-25").toString()));
                web.getTransaction().commit();
                assertThat(pending.get()).contains("CONFLICT", "PARENT");
            } finally {
                if (web.getTransaction().isActive()) web.getTransaction().rollback();
            }
        } finally {
            permission(false);
        }
    }
}
