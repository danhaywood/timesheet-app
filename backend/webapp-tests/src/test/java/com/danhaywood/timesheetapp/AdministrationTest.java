package com.danhaywood.timesheetapp;

import java.math.BigDecimal;
import java.net.CookieManager;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.regex.Pattern;

import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.OptimisticLockException;
import org.apache.causeway.applib.services.iactn.InteractionService;
import org.apache.causeway.core.metamodel.specloader.SpecificationLoader;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.*;

@ActiveProfiles("demo")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"eclipselink.session-name=demo-test", "timesheet.password=fixture-test", "spring.datasource.url=jdbc:h2:mem:demo;DATABASE_TO_UPPER=false"})
class AdministrationTest {
    @Autowired InteractionService interactions;
    @Autowired WorkingDays days;
    @Autowired Projects projects;
    @Autowired EntityManagerFactory factory;
    @Autowired SpecificationLoader metamodel;
    @Value("${local.server.port}") int port;

    @Test void validatesWicketModelAndDevelopmentData() {
        assertThat(metamodel.getOrAssessValidationResult().getMessages()).isEmpty();
        interactions.runAnonymous(() -> {
            assertThat(projects.owners()).hasSize(3);
            assertThat(owner("Dan").getBookingIncrement()).isEqualByComparingTo("0.25");
            assertThat(owner("Seb").getBookingIncrement()).isEqualByComparingTo("0.50");
            assertThat(owner("Andi").isWholeMinutes()).isTrue();
            assertThat(projects.clients()).hasSize(4);
            assertThat(projects.listAll()).hasSize(13).extracting(Project::getName)
                    .contains("BA-CM (maint)", "BA-CM (admin)");
            assertThat(projects.clients().stream().filter(Client::isIncluded).map(Client::getName))
                    .containsExactlyInAnyOrder("DSP", "HAL", "ECP");
            assertThat(projects.clients().stream().filter(c -> c.getTicketPolicy() == Client.TicketPolicy.ITEMISED)
                    .map(Client::getName)).containsExactly("DSP");
        });
    }

    private TimesheetOwner owner(String name) {
        return projects.owners().stream().filter(o -> name.equals(o.getName())).findFirst().orElseThrow();
    }

    @Test void reloadsAmountsAndRemovesOrphans() {
        var date = LocalDate.of(2026, 12, 21);
        interactions.runAnonymous(() -> {
            var p = projects.listAll().getFirst();
            days.openDay(owner("Seb"), date).record(p, new BigDecimal("2.50"), null, null);
            var day = days.openDay(owner("Dan"), date);
            day.record(p, BigDecimal.ONE, LocalTime.NOON, "Analysis");
            day.record(p, BigDecimal.ONE, LocalTime.of(13, 0), null);
            var ticket = projects.createTicket(p.getClient(), "WI#001");
            day.getActivities().getFirst().addTicket(ticket, BigDecimal.ONE);
        });
        long revision = interactions.callAnonymous(() -> {
            var day = days.openDay(owner("Dan"), date);
            assertThat(day.getTotalHours()).isEqualByComparingTo("2");
            assertThat(days.openDay(owner("Seb"), date).getTotalHours()).isEqualByComparingTo("2.50");
            var link = day.getActivities().getFirst().getTickets().getFirst();
            long version = day.version();
            link.moveTo(day.getActivities().getLast());
            return version;
        });
        interactions.runAnonymous(() -> {
            var day = days.openDay(owner("Dan"), date);
            assertThat(day.version()).isGreaterThan(revision);
            assertThat(day.getActivities().getFirst().getTickets()).isEmpty();
            var last = day.getActivities().getLast();
            assertThat(last.getExportStatus()).isEqualTo("Ready");
            last.remove();
        });
        interactions.runAnonymous(() -> {
            var day = days.openDay(owner("Dan"), date);
            assertThat(day.getActivities()).hasSize(1);
            assertThat(days.listDays().stream().filter(d -> d.getDate().equals(date))).hasSize(2);
        });
    }

    @Test void conflictingInsertsCannotBothCommit() {
        var date = LocalDate.of(2026, 12, 22);
        String id = interactions.callAnonymous(() -> days.openDay(owner("Dan"), date).getUuid());
        try (var first = factory.createEntityManager(); var second = factory.createEntityManager()) {
            first.getTransaction().begin();
            second.getTransaction().begin();
            for (var em : java.util.List.of(first, second)) {
                var day = em.createQuery("select d from WorkingDay d where d.uuid = :id", WorkingDay.class)
                        .setParameter("id", id).getSingleResult();
                var project = em.createQuery("select p from Project p where p.name = 'TDA1'", Project.class)
                        .getSingleResult();
                day.record(project, BigDecimal.ONE, LocalTime.NOON, null);
            }
            first.getTransaction().commit();
            assertThatThrownBy(() -> second.getTransaction().commit())
                    .hasCauseInstanceOf(OptimisticLockException.class);
        }
        interactions.runAnonymous(() -> assertThat(days.openDay(owner("Dan"), date).getActivities()).hasSize(1));
    }

    @Test void onlyAuthenticatedOperatorCanReachMenus() throws Exception {
        try (var browser = HttpClient.newBuilder().cookieHandler(new CookieManager())
                .followRedirects(HttpClient.Redirect.NORMAL).build()) {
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
            assertThat(home.body()).contains("Open Day", "Create Ticket", "List Days");
        }
    }
}
