package com.danhaywood.timesheetapp;

import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import org.apache.causeway.applib.services.iactn.InteractionService;
import org.apache.causeway.viewer.graphql.viewer.CausewayModuleViewerGraphqlViewer;
import org.apache.causeway.viewer.restfulobjects.viewer.CausewayModuleViewerRestfulObjectsViewer;
import org.springframework.boot.SpringApplication;
import org.springframework.graphql.execution.GraphQlSource;
import graphql.schema.idl.SchemaPrinter;
import org.junit.jupiter.api.Test;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;

class ViewerTest {
    static final LocalDate DATE = LocalDate.of(2026,12,20);

    @Test void compare() throws Exception {
        for (String mode : List.of("rest","simple","rich")) {
            // M2 generates Rich action arguments even for Simple mutations.
            var style = mode.equals("simple") ? "SIMPLE_AND_RICH" : "RICH_AND_SIMPLE";
            var app = new SpringApplication(TrialConfiguration.class,
                    CausewayModuleViewerGraphqlViewer.class, CausewayModuleViewerRestfulObjectsViewer.class);
            try (var ctx = app.run("--spring.profiles.active=default","--server.port=0",
                    "--timesheet.password=fixture-test","--eclipselink.session-name=" + mode,
                    "--spring.datasource.url=jdbc:h2:mem:" + mode + ";DATABASE_TO_UPPER=false",
                    "--server.address=127.0.0.1",
                    "--causeway.viewer.graphql.authentication.fallback.username=owner",
                    "--causeway.viewer.graphql.authentication.fallback.roles=owner",
                    "--causeway.viewer.graphql.schema-style=" + style,
                    "--causeway.viewer.restfulobjects.base-path=/restful")) {
                var tx = ctx.getBean(InteractionService.class);
                var projects = ctx.getBean(Projects.class);
                var days = ctx.getBean(WorkingDays.class);
                tx.runAnonymous(() -> {
                    // Keep this one-day comparison independent of the multi-owner demo.
                    var owner = projects.createOwner("Dan", new BigDecimal("0.25"), true);
                    var dsp = projects.createClient("DSP", true, Client.TicketPolicy.ITEMISED);
                    var one = projects.create(dsp, "TDA1", "#4772E8", null);
                    var two = projects.create(dsp, "TDA2", "#009579", null);
                    var day = days.openDay(owner, DATE);
                    day.record(one,BigDecimal.ONE,LocalTime.of(10,0),"Design");
                    day.record(two,BigDecimal.ONE,LocalTime.of(11,0),"Build");
                    var ticket = projects.createTicket(one.getClient(),"WI#001");
                    ticket.describe("Review","Review café rota");
                    day.getActivities().getFirst().addTicket(ticket);
                });
                var root = "http://127.0.0.1:" + ctx.getEnvironment().getProperty("local.server.port");
                if (!mode.equals("rest")) {
                    var schema = new SchemaPrinter().print(ctx.getBean(GraphQlSource.class).schema());
                    Files.writeString(Path.of("target",mode+".graphqls"),schema);
                }
                try (var client = HttpClient.newHttpClient()) {
                    var trial = new Session(root,client,mode);
                    var target = mode.equals("rest") ? trial.rest() : trial.graph();
                    trial.report("reads");
                    long initial = revision(tx,days,0);
                    trial.move(target,"move");
                    long moved = revision(tx,days,15);
                    assertThat(moved).isGreaterThan(initial);
                    // The phone missed the reply and a web user has since moved the boundary.
                    tx.runAnonymous(() -> days.listDays().getFirst().getActivities().getFirst()
                            .adjustBoundary(LocalTime.of(11,30)));
                    long web = revision(tx,days,30);
                    trial.move(target,"replay");
                    trial.report("writes");
                    assertThat(Files.readString(Path.of("target",mode+"-replay.request")))
                            .isEqualTo(Files.readString(Path.of("target",mode+"-move.request")));
                    long replayed = revision(tx,days,15);
                    assertThat(replayed).isGreaterThan(web);
                    System.out.printf("REVISIONS %s %d %d %d %d%n",mode,initial,moved,web,replayed);
                }
            }
        }
    }

    static long revision(InteractionService tx, WorkingDays days, int minute) {
        return tx.callAnonymous(() -> {
            var day = days.listDays().getFirst();
            var rows = day.getActivities();
            assertThat(rows).hasSize(2);
            assertThat(rows.getLast().getStartTime()).isEqualTo(LocalTime.of(11,minute));
            assertThat(rows.getFirst().getHours()).isEqualByComparingTo(
                    BigDecimal.valueOf(60+minute).divide(BigDecimal.valueOf(60)));
            assertThat(day.getTotalHours()).isEqualByComparingTo("2");
            assertThat(rows.getFirst().getTicketNumbers()).isEqualTo("WI#001");
            return day.version();
        });
    }

    static final JsonMapper JSON = JsonMapper.builder().build();

    static final class Session {
        final String root;
        final HttpClient client;
        final String mode;
        int count, sent, received;

        Session(String root, HttpClient client, String mode) {
            this.root = root;
            this.client = client;
            this.mode = mode;
        }

        void report(String group) {
            System.out.printf("TOTAL %s %s %d %d %d%n",mode,group,count,sent,received);
            count = sent = received = 0;
        }

        JsonNode send(String step, String path, Object payload) throws Exception {
            var basic = Base64.getEncoder().encodeToString("owner:fixture-test".getBytes(UTF_8));
            var req = HttpRequest.newBuilder(URI.create(root+path)).timeout(Duration.ofSeconds(15))
                    .header("Authorization","Basic "+basic).header("Accept","application/json");
            byte[] bytes = payload == null ? new byte[0] : JSON.writeValueAsBytes(payload);
            if (payload != null) req.header("Content-Type","application/json")
                    .POST(HttpRequest.BodyPublishers.ofByteArray(bytes));
            var r = client.send(req.build(),HttpResponse.BodyHandlers.ofByteArray());
            count++;
            sent += bytes.length;
            received += r.body().length;
            var file = Path.of("target",mode+"-"+step);
            Files.writeString(Path.of(file+".request"),path+"\n"+new String(bytes,UTF_8));
            Files.write(Path.of(file+".json"),r.body());
            System.out.printf("VIEW %s %s %d %d %d%n",mode,step,r.statusCode(),bytes.length,r.body().length);
            assertThat(r.statusCode()).as(step).isEqualTo(200);
            var response = JSON.readTree(r.body());
            assertThat(response.has("errors")).as(response.toString()).isFalse();
            return response;
        }

        String path(JsonNode link) {
            var url = link.required("href").asString();
            assertThat(url).startsWith(root+"/restful/");
            return url.substring(root.length());
        }

        JsonNode follow(String step, JsonNode link) throws Exception {
            return send(step,path(link),null);
        }

        String rest() throws Exception {
            var service = send("days","/restful/services/timesheet.WorkingDays/actions/listDays/invoke"
                    +"?x-causeway-querystring=%7B%7D",null);
            var list = follow("objects",service.at("/members/objects/links/0"));
            assertThat(list.required("value").size()).isEqualTo(1);
            var day = follow("day",list.at("/value/0"));
            assertThat(day.at("/members/date/value").asString()).startsWith(DATE.toString());
            var rows = follow("activities",day.at("/members/activities/links/0")).required("value");
            assertThat(rows.size()).isEqualTo(2);
            String action = null;
            JsonNode detail = null;
            for (int i=0; i<2; i++) {
                var row = follow("activity"+i,rows.get(i)).required("members");
                var project = follow("project"+i,row.at("/project/value"));
                checkRow(i, row.at("/uuid/value"), row.at("/startTime/value"), row.at("/hours/value"),
                        project.at("/members/name/value"),row.at("/notes/value"));
                assertThat(row.at("/ticketNumbers/value").asString()).isEqualTo(i == 0 ? "WI#001" : "");
                if (i == 0) {
                    action = path(row.at("/adjustBoundary/links/0"))+"/invoke";
                    var tickets = send("tickets","/restful/services/timesheet.Projects/actions/tickets/invoke"
                            +"?x-causeway-querystring=%7B%7D",null);
                    var catalogue = follow("catalogue",tickets.at("/members/objects/links/0"));
                    detail = follow("ticket",catalogue.at("/value/0"));
                    assertThat(detail.at("/members/number/value").asString()).isEqualTo("WI#001");
                }
            }
            // Notes and ticket details are already present in these representations.
            checkDetails(detail.at("/members/summary/value"),detail.at("/members/description/value"));
            return action;
        }

        void checkRow(int index, JsonNode uuid, JsonNode time, JsonNode hours, JsonNode name, JsonNode notes) {
            UUID.fromString(uuid.asString());
            assertThat(time.asString()).startsWith(index == 0 ? "10:00" : "11:00");
            assertThat(new BigDecimal(hours.asText())).isEqualByComparingTo("1");
            assertThat(name.asString()).isEqualTo("TDA"+(index+1));
            if (notes != null) assertThat(notes.asString()).isEqualTo(index == 0 ? "Design" : "Build");
        }

        void checkDetails(JsonNode title, JsonNode description) {
            assertThat(title.asString()).isEqualTo("Review");
            assertThat(description.asString()).isEqualTo("Review café rota");
        }

        JsonNode gql(String step, String document) throws Exception {
            return send(step,"/graphql",Map.of("query",document)).required("data");
        }

        JsonNode field(JsonNode parent, String name) {
            var field = parent.required(name);
            return mode.equals("rich") ? field.required("get") : field;
        }

        String graph() throws Exception {
            boolean rich = mode.equals("rich");
            String target = null;
            for (boolean notes : List.of(false,true)) {
                var query = rich
                        ? "{rich{timesheet_WorkingDays{listDays{invoke{results{date{get} activities{get{_meta{id} uuid{get} hours{get} startTime{get} project{get{name{get}}} ticketNumbers{get}"
                            +(notes ? " notes{get}" : "")+"}}}}}}}}"
                        : "{simple{timesheet_WorkingDays{listDays{date activities{_meta{id} uuid hours startTime project{name} ticketNumbers"
                            +(notes ? " notes" : "")+"}}}}}";
                var list = gql(notes ? "notes" : "day",query).required(mode)
                        .at("/timesheet_WorkingDays/listDays");
                var results = rich ? list.at("/invoke/results") : list;
                assertThat(results.size()).isEqualTo(1);
                var day = results.required(0);
                assertThat(field(day,"date").asString()).isEqualTo(DATE.toString());
                var rows = field(day,"activities");
                assertThat(rows.size()).isEqualTo(2);
                for (int i=0; i<2; i++) {
                    var row = rows.get(i);
                    assertThat(row.has("notes")).isEqualTo(notes);
                    checkRow(i,field(row,"uuid"),field(row,"startTime"),field(row,"hours"),
                            field(field(row,"project"),"name"),notes ? field(row,"notes") : null);
                    assertThat(field(row,"ticketNumbers").asString()).isEqualTo(i == 0 ? "WI#001" : "");
                }
                var first = rows.get(0);
                target = first.at("/_meta/id").asString();
                if (!notes) {
                    var lookup = rich
                            ? "{rich{timesheet_Projects{tickets{invoke{results{number{get} summary{get} description{get}}}}}}}"
                            : "{simple{timesheet_Projects{tickets{number summary description}}}}";
                    var tickets = gql("ticket",lookup).required(mode).at("/timesheet_Projects/tickets");
                    var ticket = (rich ? tickets.at("/invoke/results") : tickets).required(0);
                    assertThat(field(ticket,"number").asString()).isEqualTo("WI#001");
                    checkDetails(field(ticket,"summary"),field(ticket,"description"));
                }
            }
            return target;
        }

        void move(String target, String step) throws Exception {
            if (mode.equals("rest")) {
                var day = send(step,target,Map.of("boundary",Map.of("value","11:15:00")));
                assertThat(day.required("domainType").asString()).isEqualTo("timesheet.WorkingDay");
            } else {
                var day = gql(step,"mutation{timesheet_Activity__adjustBoundary(_target:{id:\""+target
                        +"\"},boundary:\"11:15:00\"){_meta{id version}}}");
                assertThat(day.at("/timesheet_Activity__adjustBoundary/_meta/id").asString()).isNotBlank();
            }
        }
    }
}
