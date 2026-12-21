package com.danhaywood.timesheetapp;

import java.net.CookieManager;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.regex.Pattern;

import tools.jackson.databind.JsonNode;
import java.util.Map;
import org.apache.causeway.applib.services.iactn.InteractionService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.*;

@ActiveProfiles("demo")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"eclipselink.session-name=demo-test", "timesheet.password=fixture-test", "spring.datasource.url=jdbc:h2:mem:demo;DATABASE_TO_UPPER=false"})
class EditorTest {
    @Value("${local.server.port}") int port;
    @Autowired WorkingDays days;
    @Autowired InteractionService interactions;
    private String root() { return "http://127.0.0.1:" + port; }

    private HttpClient login() throws Exception {
        var browser = HttpClient.newBuilder().cookieHandler(new CookieManager())
                .followRedirects(HttpClient.Redirect.NORMAL).build();
        var page = browser.send(HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/wicket/"))
                .build(), HttpResponse.BodyHandlers.ofString());
        assertThat(page.body()).contains("signInForm").doesNotContain("Open Day", "Create Ticket");
        var action = Pattern.compile("<form[^>]+action=\"([^\"]+)").matcher(page.body());
        var zone = Pattern.compile("value=\"([0-9]+)\">Europe/London").matcher(page.body());
        assertThat(action.find()).isTrue();
        assertThat(zone.find()).isTrue();
        var request = HttpRequest.newBuilder(page.uri().resolve(action.group(1)))
                .header("Referer", page.uri().toString())
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString("username=owner&password=fixture-test&timezone=" + zone.group(1)));
        var home = browser.send(request.build(), HttpResponse.BodyHandlers.ofString());
        assertThat(home.body()).contains("Open Day");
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
        return WeeklyEditor.JSON.readTree((query.equals(EditorAccess.WEEK)
                ? data.at("/simple/timesheet_WeeklyEditor/week") : data.required("timesheet_WeeklyEditor__submit")).asString());
    }

    @Test void authenticatedWeek() throws Exception {
        String input = "{\"monday\":\"2026-12-14\"}";
        try (var anonymous = HttpClient.newHttpClient(); var client = login()) {
            assertThat(call(anonymous, EditorAccess.WEEK, input, root()).statusCode()).isEqualTo(401);
            for (String other : new String[]{"{rich{__typename}}","{simple{timesheet_WorkingDays{listDays{date}}}}",
                    "{simple{timesheet_Activity(object:{id:\"x\"}){notes}}}"}) {
                assertThat(call(client, other, input, root()).statusCode()).isEqualTo(403);
            }
            assertThat(call(client, EditorAccess.WEEK, input, "https://elsewhere.invalid").statusCode()).isEqualTo(403);
            var count = interactions.callAnonymous(() -> days.listDays().size());
            var view = graph(client, EditorAccess.WEEK, input);
            assertThat(view.required("days").size()).isEqualTo(7);
            assertThat(view.at("/days/0/entries/0/seconds").asInt()).isEqualTo(215 * 60);
            assertThat(view.at("/days/1/id").isNull()).isTrue();
            assertThat(view.toString()).doesNotContain("archived");
            assertThat(interactions.callAnonymous(() -> days.listDays().size())).isEqualTo(count);
            var denied = call(client, EditorAccess.WEEK, "{\"owner\":\"unknown\",\"monday\":\"2026-12-14\"}", root());
            assertThat(denied.body()).doesNotContain("Dan", "Andi", "Seb");
        }
    }
}
