package com.danhaywood.timesheetapp;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;
import java.util.function.Function;

import jakarta.persistence.*;
import org.springframework.stereotype.Service;

import static jakarta.persistence.LockModeType.PESSIMISTIC_WRITE;
import static java.util.stream.Collectors.*;

/** Plans contain values only. No managed entity survives the preview request. */
@Service
public class SebImport {
    private final EntityManagerFactory factory;

    public SebImport(EntityManagerFactory factory) { this.factory = factory; }

    record Access(String operator, String session) {
        Access {
            if (!"owner".equals(operator) || session == null || session.isBlank())
                throw new SecurityException("Sign in as the timesheet operator");
        }
    }

    record Revision(String id, long version) {
        Revision(RecordBase record) { this(record.getUuid(), record.version()); }
    }

    public enum Resolution { REPLACE, APPEND, SKIP }

    enum Status { NEW, MATCHED, DIFFERENT }

    record Existing(String project, String tickets, String notes, BigDecimal hours,
                    String start, boolean archived) {
        Existing(Activity a) {
            this(a.getProject().getName(), a.getTickets().stream()
                    .map(t -> t.getTicket().getNumber() + " (" + Objects.toString(t.getAllocatedHours(), "unallocated") + ")")
                    .sorted().collect(joining(", ")), Objects.toString(a.getNotes(), "").strip(),
                    a.getHours(), Objects.toString(a.getStartTime(), ""), a.isArchived());
        }
    }

    record Day(Revision revision, Status status, List<Existing> existing) {}
    record WorkItem(Revision revision, String summary, BigDecimal hours) {}
    record Preview(InvoicingPeriod.Scope period, Revision owner, Revision client, Revision project,
                   List<SebSheet.Row> rows, List<SebSheet.Ignored> ignored,
                   Map<LocalDate, Day> days, Map<String, WorkItem> tickets, List<String> errors) {
        List<LocalDate> conflicts() {
            return days.keySet().stream().filter(date -> days.get(date).status == Status.DIFFERENT).sorted().toList();
        }

        Map<LocalDate, BigDecimal> totals() {
            return rows.stream().collect(groupingBy(SebSheet.Row::date, TreeMap::new,
                    reducing(BigDecimal.ZERO, SebSheet.Row::hours, BigDecimal::add)));
        }
    }

    record Review(Access access, Instant expires, String source, Preview preview, Map<LocalDate, Resolution> decisions) {
        Review {
            decisions = Map.copyOf(decisions);
            if (!preview.conflicts().containsAll(decisions.keySet()))
                throw new IllegalArgumentException("Choose a conflicting DSP date");
        }

        Review resolve(LocalDate date, Resolution resolution) {
            var updated = new HashMap<>(decisions);
            updated.put(date, Objects.requireNonNull(resolution));
            return new Review(access, expires, source, preview, updated);
        }

        List<LocalDate> unresolved() {
            return preview.conflicts().stream().filter(date -> !decisions.containsKey(date)).toList();
        }

        List<SebSheet.Row> additions() {
            return preview.rows.stream().filter(row -> {
                var decision = decisions.get(row.date());
                return preview.days.get(row.date()).status == Status.NEW
                        || decision == Resolution.REPLACE || decision == Resolution.APPEND;
            }).toList();
        }

        Map<String, WorkItem> plannedTickets() {
            var items = new TreeMap<String, WorkItem>();
            additions().stream().collect(groupingBy(SebSheet.Row::number)).forEach((number, rows) -> {
                var ticket = preview.tickets.get(number);
                if (ticket != null) items.put(number, new WorkItem(ticket.revision, ticket.summary, hours(rows)));
            });
            return items;
        }

        long newTickets() {
            return plannedTickets().values().stream().filter(t -> t.revision == null).count();
        }

        String blockedReason() {
            if (!preview.errors.isEmpty()) return "Correct the input errors and preview again.";
            if (preview.rows.isEmpty()) return "No work falls within this invoicing period.";
            var pending = unresolved();
            if (!pending.isEmpty()) return "Choose Resolve Conflict for " + pending.getFirst()
                    + (pending.size() == 1 ? "." : " and " + (pending.size() - 1) + " more days.");
            if (additions().isEmpty()) return "All dates already match or were skipped. Nothing to save.";
            return null;
        }
    }

    record Result(int added, int skipped, long tickets, BigDecimal hours) {}

    static BigDecimal hours(List<SebSheet.Row> rows) {
        return rows.stream().map(SebSheet.Row::hours).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    Review preview(Access access, InvoicingPeriod.Scope period, String source) {
        Objects.requireNonNull(access);
        try (var em = factory.createEntityManager()) {
            var plan = new Batch(em, period, source, false).plan();
            return new Review(access, Instant.now().plusSeconds(900), source, plan, Map.of());
        }
    }

    Result confirm(Access access, InvoicingPeriod.Scope period, Review review, String source) {
        if (!review.access.equals(access)) throw new SecurityException("Preview unavailable");
        if (!review.preview.period.equals(period) || !review.expires.isAfter(Instant.now()) || !review.source.equals(source)
                || review.blockedReason() != null) throw stale();
        try (var em = factory.createEntityManager()) {
            var tx = em.getTransaction();
            tx.begin();
            try {
                var batch = new Batch(em, period, source, true);
                var current = batch.plan();
                if (!current.equals(review.preview)) {
                    // A retry after a successful import may find every row already recorded.
                    if (current.errors.isEmpty() && current.days.values().stream().allMatch(d -> d.status == Status.MATCHED))
                        return new Result(0, current.rows.size(), 0, BigDecimal.ZERO);
                    throw stale();
                }
                var additions = review.additions();
                review.decisions.forEach((date, decision) -> {
                    if (decision == Resolution.REPLACE) batch.dspActivities(date).forEach(Activity::remove);
                });
                for (var row : additions) batch.record(row);
                tx.commit();
                return new Result(additions.size(), current.rows.size() - additions.size(),
                        review.newTickets(), hours(additions));
            } finally {
                if (tx.isActive()) tx.rollback();
            }
        }
    }

    private static IllegalArgumentException stale() {
        return new IllegalArgumentException("The preview has changed or expired. Preview the cells again.");
    }

    private static class Batch {
        final EntityManager em;
        final TimesheetOwner owner;
        final Project project;
        final Client client;
        final SebSheet sheet;
        final InvoicingPeriod.Scope period;
        final Map<LocalDate, WorkingDay> days = new HashMap<>();
        final Map<String, List<Ticket>> tickets;
        final List<String> errors;

        Batch(EntityManager em, InvoicingPeriod.Scope period, String source, boolean lock) {
            this.em = em;
            this.period = Objects.requireNonNull(period);
            var mode = lock ? PESSIMISTIC_WRITE : LockModeType.NONE;
            owner = em.createQuery("select o from TimesheetOwner o where o.nameKey='seb'", TimesheetOwner.class)
                    .setLockMode(mode).getResultStream().findFirst()
                    .filter(o -> o.isActive() && o.incrementSeconds() == 1800)
                    .orElseThrow(() -> new IllegalArgumentException("Seb must be active with a 0.50 hour increment"));
            sheet = SebSheet.parse(source, owner, period);
            errors = new ArrayList<>(sheet.errors());
            var dates = sheet.rows().stream().map(SebSheet.Row::date).distinct().toList();
            // Use the editor's owner, day, client lock order, including when no day exists yet.
            if (!dates.isEmpty()) {
                em.createQuery("select d from WorkingDay d where d.owner=:owner and d.date in :dates order by d.date",
                        WorkingDay.class).setParameter("owner", owner).setParameter("dates", dates)
                        .setLockMode(mode).getResultList().forEach(day -> days.put(day.getDate(), day));
            }
            client = em.createQuery("select c from Client c where c.nameKey='dsp'", Client.class)
                    .setLockMode(mode).getResultStream().findFirst()
                    .filter(c -> c.getTicketPolicy() == Client.TicketPolicy.ITEMISED)
                    .orElseThrow(() -> new IllegalArgumentException("DSP must use itemised tickets"));
            // Reload under the client lock before any replay check, removal or insertion.
            var current = em.createQuery("select p from InvoicingPeriod p where p.uuid=:id and p.client=:client",
                            InvoicingPeriod.class)
                    .setParameter("id", period.id()).setParameter("client", client)
                    .setLockMode(mode).getResultStream().findFirst();
            if (current.isEmpty() || !current.get().scope().equals(period))
                throw new IllegalArgumentException("The invoicing period changed or is unavailable. Reopen Import Seb from the period.");
            project = em.createQuery("select p from Project p where p.nameKey='tda2' and p.client=:client", Project.class)
                    .setParameter("client", client).setLockMode(mode).getResultStream().findFirst()
                    .filter(Project::isActive)
                    .orElseThrow(() -> new IllegalArgumentException("DSP needs an active TDA2 project"));
            tickets = em.createQuery("select t from Ticket t where t.client=:client", Ticket.class)
                    .setParameter("client", client).getResultStream().collect(groupingBy(Ticket::getNumber));
        }

        List<Activity> dspActivities(LocalDate date) {
            var day = days.get(date);
            return day == null ? List.of() : day.getActivities().stream()
                    .filter(a -> a.getProject().getClient().getUuid().equals(client.getUuid())).toList();
        }

        Preview plan() {
            var items = new TreeMap<String, WorkItem>();
            sheet.rows().stream().collect(groupingBy(SebSheet.Row::number)).forEach((number, rows) -> {
                var matches = tickets.getOrDefault(number, List.of());
                var summary = rows.getFirst().summary();
                if (matches.size() > 1) {
                    errors.add("Multiple DSP tickets match " + number);
                } else if (matches.isEmpty()) {
                    if (rows.stream().anyMatch(row -> !summary.equals(row.summary()) || row.summary().length() > 255))
                        errors.add("Use one WI Description of at most 255 characters for " + number
                                + " on lines " + rows.stream().map(SebSheet.Row::line).toList());
                    items.put(number, new WorkItem(null, summary, hours(rows)));
                } else {
                    var ticket = matches.getFirst();
                    items.put(number, new WorkItem(new Revision(ticket), ticket.getSummary(), hours(rows)));
                }
            });
            var results = new TreeMap<LocalDate, Day>();
            sheet.rows().stream().collect(groupingBy(SebSheet.Row::date)).forEach((date, rows) -> {
                var day = days.get(date);
                var existing = dspActivities(date);
                Status status = existing.isEmpty() ? Status.NEW : matches(existing, rows) ? Status.MATCHED : Status.DIFFERENT;
                // Unscheduled activities can reload in any order under a write lock.
                var snapshot = existing.stream().sorted(Comparator.comparing(Activity::getUuid))
                        .map(Existing::new).toList();
                results.put(date, new Day(day == null ? null : new Revision(day), status, snapshot));
            });
            return new Preview(period, new Revision(owner), new Revision(client), new Revision(project),
                    sheet.rows(), sheet.ignored(), Map.copyOf(results), Map.copyOf(items), List.copyOf(errors));
        }

        record Entry(String number, String notes, BigDecimal hours) {}

        boolean matches(List<Activity> activities, List<SebSheet.Row> rows) {
            var counts = rows.stream().map(r -> new Entry(r.number(), r.notes(), r.hours()))
                    .collect(groupingBy(Function.identity(), counting()));
            for (var a : activities) {
                if (!a.getProject().getUuid().equals(project.getUuid()) || a.isArchived()
                        || a.getStartTime() != null || a.getTickets().size() != 1) return false;
                var link = a.getTickets().getFirst();
                if (!Objects.equals(link.allocatedSeconds(), a.durationSeconds())) return false;
                var key = new Entry(link.getTicket().getNumber(), Objects.toString(a.getNotes(), "").strip(), a.getHours());
                if (counts.merge(key, -1L, Long::sum) < 0) return false;
            }
            return activities.size() == rows.size();
        }

        void record(SebSheet.Row row) {
            var ticket = tickets.computeIfAbsent(row.number(), number -> {
                var created = new Ticket(client, number).describe(row.summary(), null);
                em.persist(created);
                return List.of(created);
            }).getFirst();
            var day = days.computeIfAbsent(row.date(), date -> {
                var created = new WorkingDay(owner, date);
                em.persist(created);
                return created;
            });
            day.addEntry(project, owner.decimalSeconds(row.hours()), null, row.notes()).addTicket(ticket, row.hours());
        }
    }
}
