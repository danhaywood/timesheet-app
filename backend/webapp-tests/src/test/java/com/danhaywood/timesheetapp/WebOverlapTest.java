package com.danhaywood.timesheetapp;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.*;

// Restart this test for a fresh MT-6 database. Set -Doverlap.minutes=15 for manual inspection.
@ActiveProfiles("demo")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "server.address=127.0.0.1", "timesheet.password=local-demo",
        "spring.datasource.url=jdbc:h2:mem:overlap;DATABASE_TO_UPPER=false"})
class WebOverlapTest {
    static final LocalDate DATE = LocalDate.of(2026, 12, 20);
    static final String PHONE = "00000000-0000-4000-8000-000000000001";
    static final String WEB = "00000000-0000-4000-8000-000000000002";
    @Autowired EntityManagerFactory factory;
    @Value("${local.server.port}") int port;

    private Project project(EntityManager em, String name) {
        return em.createQuery("select p from Project p where p.name=:name", Project.class)
                .setParameter("name", name).getSingleResult();
    }

    private WorkingDay day(EntityManager em) {
        return em.createQuery("select d from WorkingDay d where d.date=:date and d.owner.name='Dan'", WorkingDay.class)
                .setParameter("date", DATE).getSingleResult();
    }

    @Test void crossClientCorrection() throws InterruptedException {
        factory.runInTransaction(em -> {
            var owner = em.createQuery("select o from TimesheetOwner o where o.name='Dan'", TimesheetOwner.class)
                    .getSingleResult();
            var day = new WorkingDay(owner, DATE);
            day.replicate(project(em, "TDA1"), 3600, LocalTime.of(10, 0), "Capture",
                    UUID.fromString(PHONE), Activity.Origin.ANDROID);
            day.replicate(project(em, "DP-CP-UPGDT"), 3600, LocalTime.of(10, 30), "Correction",
                    UUID.fromString(WEB), Activity.Origin.WEB);
            em.persist(day);

            var andi = em.createQuery("select o from TimesheetOwner o where o.name='Andi'", TimesheetOwner.class)
                    .getSingleResult();
            var minutes = new WorkingDay(andi, DATE);
            var project = project(em, "DP-CP-UPGDT");
            for (int i = 3; i <= 5; i++) {
                minutes.replicate(project, i == 5 ? 3600 : 60, LocalTime.of(10, i == 5 ? 0 : 15),
                        "Maintenance", UUID.fromString("00000000-0000-4000-8000-00000000000" + i), Activity.Origin.WEB);
            }
            em.persist(minutes);
        });
        factory.runInTransaction(em -> {
            var day = day(em);
            var report = DayReport.preview(day, a -> true);
            assertThat(report.bookedSeconds()).isEqualTo(7200);
            assertThat(report.distinctSeconds()).isEqualTo(5400);
            assertThat(report.excessSeconds()).isEqualTo(1800);
            assertThat(report.overlapping()).containsExactlyInAnyOrder(PHONE, WEB);
            assertThatIllegalStateException().isThrownBy(() -> DayReport.finalise(day, a -> a.getUuid().equals(WEB)));
        });
        int minutes = Integer.getInteger("overlap.minutes", 0);
        if (minutes > 0) {
            System.out.println("MT-6 http://127.0.0.1:" + port + "/timesheet/index.html");
            Thread.sleep(minutes * 60000L);
            return;
        }
        factory.runInTransaction(em -> {
            var day = day(em);
            day.correct(day.getActivities().getLast(), 3600, LocalTime.of(11, 0), "Correction");
        });
        factory.runInTransaction(em -> {
            var day = day(em);
            assertThat(DayReport.preview(day, a -> true).missingAllocation()).containsExactly(PHONE);
            assertThatIllegalStateException().isThrownBy(() -> DayReport.finalise(day, a -> true));
            assertThat(DayReport.finalise(day, a -> a.getUuid().equals(WEB)).bookedSeconds()).isEqualTo(3600);
            day.getActivities().getFirst().addTicket(em.createQuery(
                    "select t from Ticket t where t.number='DEMO-101'", Ticket.class).getSingleResult());
        });
        factory.runInTransaction(em -> assertThat(DayReport.finalise(day(em), a -> true).distinctSeconds()).isEqualTo(7200));
    }
}
