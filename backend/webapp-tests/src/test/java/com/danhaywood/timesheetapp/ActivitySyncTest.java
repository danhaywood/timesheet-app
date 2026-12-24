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
        properties = {"eclipselink.session-name=activity", "timesheet.password=fixture-test",
                "spring.datasource.url=${test.url.activity:jdbc:h2:mem:activity;DATABASE_TO_UPPER=false}",
                "server.forward-headers-strategy=framework",
                "timesheet.serve.origin=https://mini.example.ts.net"})
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class ActivitySyncTest {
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
    private String envelope(String name, Map<String,String> vars) throws Exception {
        return JSON.writeValueAsString(Map.of("query", Files.readString(SAMPLES.getParent().resolve(name + ".graphql")),
                "operationName", name, "variables", vars));
    }
    private static void capture(String file, String content) throws Exception {
        if (Boolean.getBoolean("exportActivity")) Files.writeString(SAMPLES.resolve(file), content);
        else assertThat(JSON.readTree(content)).isEqualTo(JSON.readTree(SAMPLES.resolve(file).toFile()));
    }

    private static String id(int i) { return WeekExamples.id(i); }

    private String query(String body, String field) throws Exception {
        var result = send(phone(body));
        assertThat(result.statusCode()).as(result.body()).isEqualTo(200);
        assertThat(result.body()).doesNotContain("errors", "Seb only", "Andi only");
        return JSON.readTree(result.body()).at("/data/" + field).asString();
    }

    private void grant() {
        factory.runInTransaction(em -> em.createQuery("select o from TimesheetOwner o where o.name='Dan'", TimesheetOwner.class)
                .getSingleResult().grantActivityWrites());
    }

    private String principal() { return mobile.resolve(EMAIL).principal(); }

    private static String command(int operation, int activity, String day, String project) {
        var root = JSON.createObjectNode().put("datasetId",id(901)).put("restoreId",id(902))
                .put("ownerId",id(1)).put("activityId",id(activity));
        root.putObject("generations").put("P/TDA1",id(3));
        var edit = root.putObject("edit").put("operation",id(operation)).put("owner",id(1)).put("kind","create");
        edit.putObject("base").put("date",day).put("persisted",false).put("revision",0).putArray("entries");
        edit.set("project", JSON.readTree(project));
        edit.putObject("patch").put("start",36900).put("seconds",900).put("notes","Phone").putArray("ticketNumbers");
        edit.putObject("ticketVersions");
        return root.toString();
    }

    private String project() {
        return factory.callInTransaction(em -> JSON.writeValueAsString(new WeekView.Palette(
                em.createQuery("select p from Project p where p.code='TDA1'",Project.class).getSingleResult())));
    }

    @Test @Order(1) void exchange() throws Exception {
        factory.runInTransaction(em -> em.createNativeQuery("UPDATE catalogue_identity SET dataset_id=?,restore_id=?")
                .setParameter(1,id(901)).setParameter(2,id(902)).executeUpdate());
        String read = envelope("MyActivitySnapshot",Map.of());
        var snapshot = query(read,"simple/timesheet_WeeklyEditor/myActivitySnapshot");
        var cursor = JSON.readTree(snapshot).get("cursor").asString();
        assertThat(snapshot).contains("WI#001",id(5),"Design").doesNotContain(id(51),id(41));
        capture("activity-snapshot.request.json",read);
        capture("activity-snapshot.response.json",snapshot.replace(cursor,id(950)));
        var cmd = command(910,911,"2026-12-20",project());
        var write = envelope("ApplyActivityChange",Map.of("input",cmd));
        assertThat(send(phone(write)).statusCode()).isEqualTo(403);
        grant();
        assertThat(mobile.resolve(EMAIL).writable()).isFalse();
        assertThat(send(phone(write).header("Origin",ORIGIN)).statusCode()).isEqualTo(403);
        assertThat(send(phone(write.replace("applyActivityChange","submit"))).statusCode()).isEqualTo(403);
        String result;
        try (var pool = java.util.concurrent.Executors.newFixedThreadPool(2)) {
            var first = pool.submit(() -> query(write,"timesheet_WeeklyEditor__applyActivityChange"));
            var second = pool.submit(() -> query(write,"timesheet_WeeklyEditor__applyActivityChange"));
            result = first.get();
            assertThat(second.get()).isEqualTo(result);
        }
        assertThat(result).contains("accepted","Phone",id(911),"Design");
        capture("activity-write.request.json",write);
        capture("activity-write.response.json",result);
        String changes = envelope("MyActivityChanges",Map.of("cursor",cursor));
        var page = query(changes,"simple/timesheet_WeeklyEditor/myActivityChanges");
        assertThat(page).contains("ANDROID",id(911),"WEB");
        var next = JSON.readTree(page).get("cursor").asString();
        capture("activity-changes.request.json",changes.replace(cursor,id(950)));
        capture("activity-changes.response.json",page.replace(cursor,id(950)).replace(next,id(951)));
        factory.runInTransaction(em -> {
            var a = em.createQuery("select a from Activity a where a.uuid=:id",Activity.class).setParameter("id",id(911)).getSingleResult();
            a.getDay().correct(a,900,java.time.LocalTime.of(10,15),"Web correction");
        });
        assertThat(ActivityChanges.execute(factory,principal(),cmd)).isEqualTo(result);
        assertThat(ActivityFeed.read(factory,principal(),cursor)).doesNotContain("Web correction");
        assertThat(ActivityFeed.read(factory,principal(),next)).contains("Web correction");
        assertThatThrownBy(() -> ActivityChanges.execute(factory,principal(),cmd.replace("Phone","New")))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> ActivityChanges.execute(factory,principal(),cmd.replace(id(902),id(903))))
                .isInstanceOf(SecurityException.class);
        factory.runInTransaction(em -> em.createQuery("select o from TimesheetOwner o where o.name='Dan'",TimesheetOwner.class)
                .getSingleResult().revokeActivityWrites());
        assertThat(send(phone(write)).statusCode()).isEqualTo(403);
        assertThatThrownBy(() -> ActivityChanges.execute(factory,principal(),cmd)).isInstanceOf(SecurityException.class);
    }
    private ActivityFeed.Page page(String token) {
        var principal = principal();
        return factory.callInTransaction(em -> ActivityFeed.page(em,ActivityFeed.scope(em,principal),token,1));
    }

    private void sql(String text) {
        factory.runInTransaction(em -> em.createNativeQuery(text).executeUpdate());
    }

    @Test @Order(2) void pagingAndRecovery() {
        grant();
        var principal = principal();
        String project = project();
        String before = page(null).cursor();
        for (int i = 0; i < 2; i++) {
            var create = command(920+i,930+i,"2026-12-2"+(i+1),project);
            assertThat(ActivityChanges.execute(factory,principal,create)).contains("accepted");
        }
        var first = page(before);
        assertThat(first.more()).isTrue();
        assertThat(first.days()).hasSize(1);
        var deleted = id(931);
        factory.runInTransaction(em -> em.createQuery("select a from Activity a where a.uuid=:id", Activity.class)
                .setParameter("id",deleted).getSingleResult().remove());
        var pinned = page(first.cursor());
        assertThat(pinned.more()).isFalse();
        assertThat(pinned.days().getFirst().entries().getFirst().id()).isEqualTo(deleted);
        assertThat(page(first.cursor()).days()).isEqualTo(pinned.days());
        var change = page(pinned.cursor());
        assertThat(change.days().getFirst().deleted()).containsExactly(deleted);
        assertThat(change.days().getFirst().entries()).isEmpty();
        assertThat(page(change.cursor()).days()).isEmpty();
        assertThat(ActivityChanges.execute(factory,principal,command(925,931,"2026-12-22",project))).contains("conflict");
        sql("UPDATE activity_cursor SET expires_at=0");
        assertThatThrownBy(() -> page(before)).isInstanceOf(IllegalArgumentException.class);
        assertThat(page(null).days()).anyMatch(d -> d.deleted().contains(deleted));
    }

    @Test @Order(3) void atomicBoundaryAndMembership() {
        var principal = principal();
        var root = (tools.jackson.databind.node.ObjectNode) JSON.readTree(command(960,6,"2026-12-20",project()));
        var edit = (tools.jackson.databind.node.ObjectNode)root.get("edit");
        edit.remove("patch");
        edit.put("kind","boundary").put("activity",id(6)).put("right",id(7)).put("boundary",38700);
        var base = factory.callInTransaction(em -> {
            var day = em.createQuery("select d from WorkingDay d where d.uuid=:id",WorkingDay.class)
                    .setParameter("id",id(21)).getSingleResult();
            return WeekView.Day.of(day.getDate(),day);
        });
        edit.set("base",JSON.valueToTree(base));
        edit.putObject("ticketVersions").put("WI#001",1);
        root.putObject("generations").put("P/TDA1",id(3)).put("P/TDA2",id(4)).put("T/WI#001",id(5));
        var cursor = page(null).cursor();
        var missing = root.deepCopy();
        ((tools.jackson.databind.node.ObjectNode) missing.get("edit")).put("operation",id(965));
        assertThat(ActivityChanges.execute(factory,principal,missing.toString())).contains("invalid");
        WeekView.Palette target = factory.callInTransaction(em -> new WeekView.Palette(
                em.createQuery("select p from Project p where p.code='TDA2'",Project.class).getSingleResult()));
        edit.set("target", JSON.valueToTree(target));
        var stale = root.deepCopy();
        var staleEdit = (tools.jackson.databind.node.ObjectNode) stale.get("edit");
        staleEdit.put("operation",id(966));
        ((tools.jackson.databind.node.ObjectNode) staleEdit.get("target")).put("version",target.version()-1);
        assertThat(ActivityChanges.execute(factory,principal,stale.toString())).contains("conflict");
        var unchanged = page(cursor);
        assertThat(unchanged.days()).isEmpty();
        cursor = unchanged.cursor();
        var receipt = JSON.readTree(ActivityChanges.execute(factory,principal,root.toString()));
        assertThat(receipt.get("status").asString()).isEqualTo("accepted");
        var days = page(cursor).days();
        assertThat(days).hasSize(1);
        var day = days.getFirst();
        assertThat(day.revision()).isEqualTo(base.revision()+1);
        assertThat(day.entries()).anyMatch(a -> a.id().equals(id(6)) && a.seconds()==2700)
                .anyMatch(a -> a.id().equals(id(7)) && a.start()==38700 && a.seconds()==4500);
        edit.put("operation",id(961));
        assertThat(ActivityChanges.execute(factory,principal,root.toString())).contains("conflict");
        edit.remove("target");
        edit.remove("right");
        edit.remove("boundary");
        edit.put("operation",id(962)).put("kind","correct");
        edit.set("base",receipt.get("current"));
        var patch = edit.putObject("patch").put("notes","Keep tags");
        var updated = JSON.readTree(ActivityChanges.execute(factory,principal,root.toString()));
        assertThat(updated.get("status").asString()).isEqualTo("accepted");
        assertThat(updated.toString()).contains("WI#001");
        edit.set("base",updated.get("current"));
        edit.put("operation",id(963));
        patch.putNull("ticketNumbers");
        assertThat(ActivityChanges.execute(factory,principal,root.toString())).contains("invalid");
        edit.put("operation",id(964));
        patch.putArray("ticketNumbers");
        assertThat(ActivityChanges.execute(factory,principal,root.toString())).contains("accepted").doesNotContain("WI#001");
    }

    @Test @Order(4) void rollbackAndFrozenOutcomes() {
        var principal = principal();
        var create = command(940,941,"2026-12-23",project());
        var before = page(null).cursor();
        sql("ALTER TABLE activity_receipt ADD CONSTRAINT fail_receipt CHECK (operation_id <> '"+id(940)+"')");
        try {
            assertThatThrownBy(() -> ActivityChanges.execute(factory,principal,create))
                    .isInstanceOf(jakarta.persistence.PersistenceException.class);
        } finally {
            sql("ALTER TABLE activity_receipt DROP CONSTRAINT fail_receipt");
        }
        assertThat(page(before).days()).isEmpty();
        assertThat(ActivityChanges.execute(factory,principal,create)).contains("accepted");
        var duplicate = create.replace(id(940),id(942));
        var result = ActivityChanges.execute(factory,principal,duplicate);
        assertThat(result).contains("conflict");
        assertThat(ActivityChanges.execute(factory,principal,duplicate)).isEqualTo(result);
        var stale = command(943,944,"2026-12-24",project()).replace(id(3),id(911));
        assertThat(ActivityChanges.execute(factory,principal,stale)).contains("conflict");
        var invalid = command(945,946,"2026-12-24",project()).replace("36900","36901");
        assertThat(ActivityChanges.execute(factory,principal,invalid)).contains("invalid");
        assertThatThrownBy(() -> ActivityChanges.execute(factory,principal,create.replace(id(1),id(50))))
                .isInstanceOf(SecurityException.class);
        var cursor = page(null).cursor();
        sql("UPDATE catalogue_identity SET restore_id='"+id(999)+"'");
        assertThatThrownBy(() -> page(cursor)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> ActivityChanges.execute(factory,principal,create)).isInstanceOf(SecurityException.class);
        factory.runInTransaction(em -> em.createQuery("select o from TimesheetOwner o where o.name='Dan'",TimesheetOwner.class)
                .getSingleResult().assignTailscaleLogin("new@example.org"));
        assertThat(mobile.resolve("new@example.org").activityWritable()).isFalse();
        assertThatThrownBy(() -> ActivityFeed.read(factory,principal,null)).isInstanceOf(SecurityException.class);
    }
}
