package com.danhaywood.timesheetapp;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.*;

import jakarta.persistence.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.*;

@ActiveProfiles("default")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"eclipselink.session-name=import-test", "timesheet.password=fixture-test",
                "spring.datasource.url=jdbc:h2:mem:imports;DATABASE_TO_UPPER=false"})
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class SebImportTest {
    @Autowired SebImport importer;
    @Autowired EntityManagerFactory factory;
    final SebImport.Access access = new SebImport.Access("owner", "first");

    @BeforeAll void catalogue() {
        try (var em = factory.createEntityManager()) {
            em.getTransaction().begin();
            var seb = new TimesheetOwner("Seb", new BigDecimal("0.50"));
            var dan = new TimesheetOwner("Dan", new BigDecimal("0.25"));
            var dsp = new Client("DSP", true, Client.TicketPolicy.ITEMISED);
            var ecp = new Client("ECP", true, Client.TicketPolicy.OPTIONAL);
            var tda = new Project(dsp, "TDA2", "#123456", null, 0);
            var other = new Project(ecp, "OTHER", "#123456", null, 1);
            for (var entity : List.of(seb, dan, dsp, ecp, tda, other, new Ticket(ecp, "001"),
                    new Ticket(dsp, "002").describe("Keep", "Original"))) em.persist(entity);
            var date = LocalDate.of(2027, 1, 1);
            var a = new WorkingDay(seb, date);
            var b = new WorkingDay(dan, date);
            a.addEntry(other, 1800, null, "ECP");
            b.addEntry(tda, 1800, null, "Dan");
            em.persist(a);
            em.persist(b);
            em.getTransaction().commit();
        }
    }

    @Test void decemberTotalsAndRepeatedRowsSurviveReload() {
        var lines = new ArrayList<String>();
        lines.add("07/12/2026\t1389852\tTitle\t2");
        lines.add("07/12/2026\t1389852\tTitle\t6");
        int[] dates = {1, 2, 3, 4, 8, 9, 10, 11, 14};
        for (int i = 0; i < 32; i++) {
            var number = i < 14 ? "1389852" : "SYN-" + i % 9;
            var hours = i == 0 ? "3" : i < 14 ? "2" : i < 19 ? "1" : "2";
            lines.add(dates[i % dates.length] + "/12/2026\t" + number + "\tTitle\t" + hours);
        }
        var source = String.join("\n", lines);
        var review = importer.preview(access, source);
        var plan = review.preview();
        assertThat(plan.errors()).isEmpty();
        assertThat(plan.days()).hasSize(10);
        assertThat(plan.tickets().get("1389852").hours()).isEqualByComparingTo("37");
        assertThat(importer.confirm(access, review, source))
                .isEqualTo(new SebImport.Result(34, 0, 10, new BigDecimal("68.00")));
        assertThat(importer.confirm(access, review, source).added()).isZero();
        assertThat(importer.preview(access, String.join("\n", lines.reversed())).preview().additions()).isEmpty();
        try (var em = factory.createEntityManager()) {
            var day = em.createQuery("select d from WorkingDay d where d.date=:day", WorkingDay.class)
                    .setParameter("day", LocalDate.of(2026, 12, 7)).getSingleResult();
            assertThat(day.getTotalHours()).isEqualByComparingTo("8");
            assertThat(day.getActivities()).hasSize(2).allSatisfy(a -> {
                assertThat(a.getStartTime()).isNull();
                assertThat(a.getEndTime()).isNull();
                assertThat(a.getExportStatus()).isEqualTo("Ready");
                assertThat(a.getTickets()).singleElement().satisfies(link -> {
                    assertThat(link.getAllocatedHours()).isEqualTo(a.getHours());
                    assertThat(link.getTicket().getNumber()).isEqualTo("1389852");
                });
            });
        }
    }

    @Test void preservesOtherWorkAndBlocksDifferentDays() {
        var row = "01/01/2027\t001\tTitle\t1.5";
        var source = row + "\n" + row + "\n01/01/2027\t002\tChanged\t1";
        var review = importer.preview(access, source);
        assertThat(review.preview().newTickets()).isOne();
        assertThat(review.preview().tickets().get("002").summary()).isEqualTo("Keep");
        assertThat(review.preview().additions()).hasSize(3);
        assertThat(importer.preview(access, source).preview()).isEqualTo(review.preview());
        assertThat(importer.confirm(access, review, source).added()).isEqualTo(3);
        assertThat(importer.preview(access, row).preview().errors()).isNotEmpty();
        try (var em = factory.createEntityManager()) {
            em.getTransaction().begin();
            var links = em.createQuery("select l from ActivityTicket l where l.ticket.number='001'", ActivityTicket.class)
                    .getResultList();
            assertThat(links).hasSize(2);
            links.getFirst().allocate(BigDecimal.ONE);
            em.getTransaction().commit();
        }
        assertThat(importer.preview(access, source).preview().errors()).isNotEmpty();
    }

    @Test void rejectsChangedTicketsSessionsExpiryAndDifferentInput() {
        var source = "02/01/2027\tABC\tNew\t1";
        var review = importer.preview(access, source);
        assertThatThrownBy(() -> importer.confirm(new SebImport.Access("owner", "second"), review, source))
                .isInstanceOf(SecurityException.class);
        assertThatThrownBy(() -> importer.confirm(access, review, source + "0")).isInstanceOf(IllegalArgumentException.class);
        var expired = new SebImport.Review(access, Instant.EPOCH, source, review.preview());
        assertThatThrownBy(() -> importer.confirm(access, expired, source)).isInstanceOf(IllegalArgumentException.class);
        String other = source.replace("02/", "03/");
        assertThat(importer.preview(access, source + "\n" + other.replace("New", "Different"))
                .preview().errors()).isNotEmpty();
        importer.confirm(access, importer.preview(access, other), other);
        assertThatThrownBy(() -> importer.confirm(access, review, source)).isInstanceOf(IllegalArgumentException.class);
        assertThat(importer.preview(access, source).preview().additions()).hasSize(1);
    }

    @Test void simultaneousImportsOnlyApplyOnce() throws Exception {
        var source = "04/01/2027\tRACE\tTitle\t1";
        var review = importer.preview(access, source);
        var barrier = new CyclicBarrier(2);
        Callable<Integer> attempt = () -> {
            barrier.await(5, TimeUnit.SECONDS);
            return importer.confirm(access, review, source).added();
        };
        try (var pool = Executors.newFixedThreadPool(2)) {
            var one = pool.submit(attempt);
            var two = pool.submit(attempt);
            assertThat(List.of(one.get(), two.get())).containsExactlyInAnyOrder(0, 1);
        }
    }

    @Test void lateDatabaseFailureRollsBackEntireBatch() {
        try (var em = factory.createEntityManager()) {
            em.getTransaction().begin();
            em.createNativeQuery("ALTER TABLE ACTIVITY ADD CONSTRAINT reject_notes CHECK (NOTES <> 'Fail')").executeUpdate();
            em.getTransaction().commit();
        }
        var source = "05/01/2027\tNEW1\tTitle\t1\n06/01/2027\tNEW2\tFail\t1";
        var review = importer.preview(access, source);
        assertThatThrownBy(() -> importer.confirm(access, review, source)).isInstanceOf(PersistenceException.class);
        assertThat(importer.preview(access, source).preview()).isEqualTo(review.preview());
    }
}
