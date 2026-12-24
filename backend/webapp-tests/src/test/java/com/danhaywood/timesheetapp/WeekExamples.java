package com.danhaywood.timesheetapp;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Set;
import java.util.UUID;
import jakarta.persistence.EntityManager;
import org.springframework.test.util.ReflectionTestUtils;

import static java.util.stream.Collectors.toUnmodifiableSet;

/** Independent persisted test data. The expected JSON is never used to populate the database. */
final class WeekExamples {
    static String id(int n) { return new UUID(0, n).toString(); }

    private static <T extends RecordBase> T identified(int n, T row) {
        ReflectionTestUtils.setField(row, "uuid", id(n));
        return row;
    }

    private static Set<String> ids(int... numbers) {
        return java.util.Arrays.stream(numbers).mapToObj(WeekExamples::id).collect(toUnmodifiableSet());
    }

    static final WeekGrants.Scope DAN = new WeekGrants.Scope(false, ids(1), ids(2, 10, 32),
            ids(3, 4, 33, 34), ids(5, 35, 36));
    static final WeekGrants.Scope SEB = new WeekGrants.Scope(false, ids(50), ids(2), ids(3, 4), ids(5));
    static final WeekGrants.Scope ANDI = new WeekGrants.Scope(false, ids(40), ids(10), ids(33), ids(36));

    private static Project project(int n, Client client, String name) {
        return identified(n, new Project(client, name, "#4772E8", null, n));
    }

    private static Ticket ticket(int n, Client client, String number) {
        return identified(n, new Ticket(client, number).describe("Review", "Review café rota"));
    }

    static void persist(EntityManager em) { persist(em, null); }

    static void persist(EntityManager em, String login) {
        var dan = identified(1, new TimesheetOwner("Dan", new BigDecimal("0.25"), true));
        dan.assignTailscaleLogin(login);
        var seb = identified(50, new TimesheetOwner("Seb", new BigDecimal("0.50"), false));
        var andi = identified(40, TimesheetOwner.wholeMinutes("Andi", true));
        var dsp = identified(2, new Client("DSP", true, Client.TicketPolicy.ITEMISED));
        var ecp = identified(10, new Client("ECP", true, Client.TicketPolicy.OPTIONAL));
        var unused = identified(32, new Client("Unused", false, Client.TicketPolicy.OPTIONAL));
        var privateClient = identified(80, new Client("Excluded", true, Client.TicketPolicy.OPTIONAL));
        var one = project(3, dsp, "TDA1");
        var two = project(4, dsp, "TDA2");
        var ba = project(33, ecp, "BA-CM");
        var old = project(34, dsp, "OLD").describe("Legacy work").toggleActive();
        // Historical alias duplicates the project code, which today's edit validation disallows.
        ReflectionTestUtils.setField(old, "aliases", "Old, Historic");
        var work = ticket(5, dsp, "WI#001");
        for (var row : new RecordBase[]{dan, seb, andi, dsp, ecp, unused, privateClient, one, two, ba, old,
                work, ticket(35, dsp, "001"), ticket(36, ecp, "PF-001"),
                project(81, privateClient, "EXCLUDED"), ticket(82, privateClient, "PRIVATE")}) em.persist(row);

        var sunday = LocalDate.of(2026, 12, 20);
        var day = identified(21, new WorkingDay(dan, sunday));
        var design = identified(6, day.addEntry(one, 3600, LocalTime.of(10, 0), "Design"));
        design.addTicket(work);
        identified(7, day.addEntry(two, 3600, LocalTime.of(11, 0), "Build"));
        identified(11, day.addEntry(one, 900, LocalTime.of(23, 45), "Done"));
        identified(12, day.addEntry(two, 2700, LocalTime.of(4, 0), null));
        em.persist(day);
        var other = identified(70, new WorkingDay(seb, sunday));
        var entry = identified(51, other.addEntry(two, 1800, null, login == null ? null : "Seb only"));
        entry.addTicket(work);
        em.persist(other);
        var minutes = identified(60, new WorkingDay(andi, sunday));
        identified(41, minutes.addEntry(ba, 1680, LocalTime.of(9, 1), login == null ? null : "Andi only"));
        em.persist(minutes);
    }
}
