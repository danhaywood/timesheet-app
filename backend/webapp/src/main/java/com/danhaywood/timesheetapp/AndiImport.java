package com.danhaywood.timesheetapp;

import java.time.*;
import java.util.*;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Service;

import com.danhaywood.timesheetapp.AndiSheet.Row;
import com.danhaywood.timesheetapp.ImportSession.*;

import static com.danhaywood.timesheetapp.ImportSession.Resolution.*;
import static java.util.stream.Collectors.*;

/** Compare immutable snapshots. Only the confirming transaction holds write locks. */
@Service
public class AndiImport {
    private final EntityManagerFactory factory;

    public AndiImport(EntityManagerFactory factory) { this.factory = factory; }

    record Existing(Revision revision, String project, String tickets, boolean eligible,
                    LocalTime start, long seconds, String notes) {
        Existing(Activity a, Project target) {
            this(new Revision(a), a.getProject().getName(),
                    a.numbers().stream().sorted().collect(joining(", ")),
                    a.getStartTime() != null && a.numbers().isEmpty()
                            && target.getUuid().equals(a.getProject().getUuid()),
                    a.getStartTime(), a.durationSeconds(), a.getNotes());
        }

        boolean matches(Row row) {
            return eligible && start.equals(row.start()) && seconds == row.minutes() * 60L;
        }

        boolean overlaps(Row row) {
            return start != null && start.toSecondOfDay() < row.endSecond()
                    && row.start().toSecondOfDay() < start.toSecondOfDay() + seconds;
        }
    }

    record Day(LocalDate date, Revision revision, List<Row> rows, List<Existing> existing) {
        List<Row> missing() {
            return rows.stream().filter(r -> existing.stream().noneMatch(a -> a.matches(r))).toList();
        }

        List<Existing> extra() {
            return existing.stream().filter(Existing::eligible).filter(a -> rows.stream().noneMatch(a::matches)).toList();
        }

        boolean conflict() {
            if (!extra().isEmpty()) return true;
            var missing = missing();
            return !missing.isEmpty() && (missing.size() < rows.size()
                    || existing.stream().anyMatch(a -> missing.stream().anyMatch(a::overlaps)));
        }

        List<Resolution> choices() {
            if (!conflict()) return List.of();
            var missing = missing();
            var occupied = existing.stream().filter(a -> missing.stream().anyMatch(a::overlaps)).toList();
            if (occupied.stream().anyMatch(a -> !a.eligible())) return List.of(SKIP);
            return occupied.isEmpty() ? List.of(REPLACE, APPEND, SKIP) : List.of(REPLACE, SKIP);
        }
    }

    record Preview(InvoicingPeriod.Scope period, Revision owner, Revision client, Revision project,
                   AndiSheet sheet, List<Day> days) {}

    record Review(Access access, Instant expires, String source, Preview preview,
                  Map<LocalDate, Resolution> decisions) implements ImportSession.Review<Review> {
        Review {
            decisions = Map.copyOf(decisions);
            decisions.forEach((date, decision) -> {
                if (preview.days.stream().noneMatch(d -> d.date.equals(date) && d.choices().contains(decision)))
                    throw new IllegalArgumentException("Choose a safe resolution for " + date);
            });
        }

        @Override public Review resolve(LocalDate date, Resolution resolution) {
            var updated = new HashMap<>(decisions);
            updated.put(date, resolution);
            return new Review(access, expires, source, preview, updated);
        }

        List<Day> conflicts() { return preview.days.stream().filter(Day::conflict).toList(); }

        List<Day> unresolved() {
            return conflicts().stream().filter(day -> !decisions.containsKey(day.date)).toList();
        }

        List<Row> additions() {
            return preview.days.stream().filter(day -> !day.conflict() || decisions.get(day.date) == REPLACE
                    || decisions.get(day.date) == APPEND).flatMap(day -> day.missing().stream()).toList();
        }

        List<Existing> removals() {
            return preview.days.stream().filter(day -> decisions.get(day.date) == REPLACE)
                    .flatMap(day -> day.extra().stream()).toList();
        }

        String counts() {
            int skipped = preview.days.stream().filter(d -> decisions.get(d.date) == SKIP)
                    .mapToInt(d -> d.rows.size()).sum();
            int matched = preview.days.stream().filter(d -> decisions.get(d.date) != SKIP)
                    .mapToInt(d -> d.rows.size() - d.missing().size()).sum();
            return matched + " already recorded · " + skipped + " skipped · "
                    + preview.sheet.ignored().size() + " ignored outside period";
        }

        @Override public String blockedReason() {
            if (!preview.sheet.errors().isEmpty()) return "Correct the input errors and review again.";
            if (preview.days.isEmpty()) return "No work falls within this invoicing period.";
            var pending = unresolved();
            if (!pending.isEmpty()) return "Choose Resolve Conflict for " + pending.getFirst().date + ".";
            if (additions().isEmpty() && removals().isEmpty()) return "Nothing to save.";
            return null;
        }
    }

    Review preview(Access access, InvoicingPeriod.Scope period, String source) {
        Objects.requireNonNull(access);
        try (var em = factory.createEntityManager()) {
            var plan = new Batch(em, period, source, LockModeType.NONE).preview;
            return new Review(access, Instant.now().plusSeconds(900), source, plan, Map.of());
        }
    }

    void confirm(Access access, InvoicingPeriod.Scope period, Review review, String source) {
        try (var em = factory.createEntityManager()) {
            var tx = em.getTransaction();
            tx.begin();
            try {
                if (!review.access.equals(access)) throw new SecurityException("Preview unavailable");
                if (!review.preview.period.equals(period) || !review.source.equals(source)
                        || review.blockedReason() != null) throw stale();
                var batch = new Batch(em, period, source, LockModeType.PESSIMISTIC_WRITE);
                if (!batch.preview.equals(review.preview) || !review.expires.isAfter(Instant.now())) throw stale();
                batch.apply(review);
                tx.commit();
            } finally {
                if (tx.isActive()) tx.rollback();
            }
        }
    }

    private static IllegalArgumentException stale() {
        return new IllegalArgumentException("The review changed or expired. Paste the cells again.");
    }

    private static class Batch {
        final EntityManager em;
        final TimesheetOwner owner;
        final Project project;
        final Map<LocalDate, WorkingDay> days = new HashMap<>();
        final Preview preview;

        Batch(EntityManager em, InvoicingPeriod.Scope period, String source, LockModeType mode) {
            this.em = em;
            var sheet = AndiSheet.parse(source, period);
            var byDate = sheet.rows().stream().collect(groupingBy(Row::date, TreeMap::new, toUnmodifiableList()));
            // Same lock order as the weekly editor and Seb's import, including absent days.
            owner = em.createQuery("select o from TimesheetOwner o where o.nameKey='andi'", TimesheetOwner.class)
                    .setLockMode(mode).getResultStream().findFirst()
                    .filter(o -> o.isActive() && o.isWholeMinutes())
                    .orElseThrow(() -> new IllegalArgumentException("Andi must be active and use whole minutes"));
            if (!byDate.isEmpty()) {
                em.createQuery("select d from WorkingDay d where d.owner=:owner and d.date in :dates order by d.date",
                        WorkingDay.class).setParameter("owner", owner).setParameter("dates", List.copyOf(byDate.keySet()))
                        .setLockMode(mode).getResultList().forEach(day -> days.put(day.getDate(), day));
            }
            var client = em.createQuery("select c from Client c where c.code='ECP'", Client.class)
                    .setLockMode(mode).getResultStream().findFirst()
                    .filter(c -> c.getTicketPolicy() == Client.TicketPolicy.OPTIONAL)
                    .orElseThrow(() -> new IllegalArgumentException("ECP must allow activities without tickets"));
            em.createQuery("select p from InvoicingPeriod p where p.startDate=:start and p.client=:client", InvoicingPeriod.class)
                    .setParameter("start", period.start()).setParameter("client", client).setLockMode(mode)
                    .getResultStream().findFirst().filter(p -> p.scope().equals(period))
                    .orElseThrow(() -> new IllegalArgumentException("Reopen Import Andi from a current ECP invoicing period"));
            project = em.createQuery("select p from Project p where p.client=:client and p.code='BA-CM (MNT)'", Project.class)
                    .setParameter("client", client).setLockMode(mode).getResultStream().findFirst()
                    .filter(Project::isActive)
                    .orElseThrow(() -> new IllegalArgumentException("ECP needs an active BA-CM (MAINT) project"));
            var snapshots = new ArrayList<Day>();
            byDate.forEach((date, rows) -> {
                var day = days.get(date);
                var existing = day == null ? List.<Existing>of() : day.getActivities().stream()
                        .map(a -> new Existing(a, project))
                        .sorted(Comparator.comparing(Existing::start, Comparator.nullsLast(Comparator.naturalOrder()))
                                .thenComparing(a -> a.revision.id())).toList();
                snapshots.add(new Day(date, day == null ? null : new Revision(day), rows, existing));
            });
            preview = new Preview(period, new Revision(owner), new Revision(client), new Revision(project),
                    sheet, List.copyOf(snapshots));
        }

        void apply(Review review) {
            var remove = review.removals().stream().map(a -> a.revision.id()).collect(toSet());
            for (var day : days.values()) {
                day.getActivities().stream().filter(a -> remove.contains(a.getUuid())).toList().forEach(Activity::remove);
            }
            for (var row : review.additions()) {
                var day = days.computeIfAbsent(row.date(), date -> {
                    var created = new WorkingDay(owner, date);
                    em.persist(created);
                    return created;
                });
                day.addEntry(project, owner.minuteBooking(row.start(), row.end(), null), row.start(),
                        row.notes(), Activity.Origin.IMPORT);
            }
        }
    }
}
