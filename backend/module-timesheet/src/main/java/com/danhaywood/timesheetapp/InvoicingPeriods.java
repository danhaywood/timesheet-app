package com.danhaywood.timesheetapp;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import jakarta.inject.Named;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import org.apache.causeway.applib.annotation.*;
import org.apache.causeway.applib.services.iactn.InteractionProvider;
import org.apache.causeway.applib.services.repository.RepositoryService;

@Named("timesheet.InvoicingPeriods")
@DomainService
public class InvoicingPeriods {
    @PersistenceContext EntityManager em;
    private final InteractionProvider interactions;
    private final WorkingDays days;
    private final RepositoryService repository;

    public InvoicingPeriods(WorkingDays days, RepositoryService repository, InteractionProvider interactions) {
        this.interactions = interactions;
        this.days = days;
        this.repository = repository;
    }

    @Action(semantics = SemanticsOf.SAFE)
    public List<InvoicingPeriod> invoicingPeriods() {
        return repository.allInstances(InvoicingPeriod.class).stream()
                .sorted(Comparator.comparing(InvoicingPeriod::getStartDate).reversed()
                        .thenComparing(p -> p.getClient().getName())).toList();
    }

    @Action
    public InvoicingPeriod createInvoicingPeriod(Client client, LocalDate startDate, LocalDate endDate, String label) {
        checkWrite(client, label, startDate, endDate, null);
        return repository.persist(new InvoicingPeriod(client, label, startDate, endDate));
    }

    InvoicingPeriod createMonth(Client client, YearMonth month) {
        var start = month.atDay(1);
        return createInvoicingPeriod(client, start, month.atEndOfMonth(), monthLabel(start));
    }

    private static String monthLabel(LocalDate startDate) {
        return startDate.format(DateTimeFormatter.ofPattern("MMMM uuuu", Locale.ENGLISH));
    }

    public LocalDate default1CreateInvoicingPeriod() { return days.default1OpenDay().withDayOfMonth(1); }

    public LocalDate default2CreateInvoicingPeriod(Client client, LocalDate startDate) {
        return startDate == null ? null : YearMonth.from(startDate).atEndOfMonth();
    }

    public String default3CreateInvoicingPeriod(Client client, LocalDate startDate, LocalDate endDate) {
        return startDate == null ? null : monthLabel(startDate);
    }

    public String validateCreateInvoicingPeriod(Client client, LocalDate startDate, LocalDate endDate, String label) {
        return problem(client, label, startDate, endDate, null);
    }

    void checkWrite(Client client, String label, LocalDate start, LocalDate end, InvoicingPeriod self) {
        if (client == null) throw new IllegalArgumentException("Choose a client");
        // Lock the parent even for the first range, when there are no periods to lock.
        em.lock(client, LockModeType.PESSIMISTIC_WRITE);
        var error = problem(client, label, start, end, self);
        if (error != null) throw new IllegalArgumentException(error);
    }

    String problem(Client client, String label, LocalDate start, LocalDate end, InvoicingPeriod self) {
        if (client == null) return "Choose a client";
        if (label == null || label.isBlank()) return "Enter a period label";
        try {
            RecordBase.name(label);
        } catch (IllegalArgumentException invalid) {
            return invalid.getMessage();
        }
        if (start == null || end == null) return "Enter both dates";
        if (end.isBefore(start)) return "End date must be on or after start date";
        var query = em.createQuery("""
                select p from InvoicingPeriod p
                where p.client = :client and p.startDate <= :until and p.endDate >= :since
                """ + (self == null ? "" : " and p.uuid <> :id"), InvoicingPeriod.class)
                .setParameter("client", client).setParameter("since", start).setParameter("until", end);
        if (self != null) query.setParameter("id", self.getUuid());
        return query.setMaxResults(1).getResultStream().findFirst()
                .map(p -> "Overlaps " + p.title()).orElse(null);
    }

    List<InvoicingPeriod> forClient(Client client) {
        return invoicingPeriods().stream().filter(p -> p.getClient().getUuid().equals(client.getUuid())).toList();
    }

    List<InvoicingPeriod> covering(LocalDate date, List<String> clientIds) {
        return em.createQuery("""
                select p from InvoicingPeriod p where p.client.uuid in :clients
                and :date between p.startDate and p.endDate order by p.client.nameKey
                """, InvoicingPeriod.class)
                .setParameter("clients", clientIds).setParameter("date", date).getResultList();
    }

    List<Client> clientsWithPeriods() {
        return em.createQuery("""
                select c from Client c where exists
                (select p from InvoicingPeriod p where p.client = c)
                order by c.nameKey
                """, Client.class).getResultList();
    }

    PeriodWorkingDay restoreWorkingDay(String memento) {
        var ids = memento.split(":");
        var period = em.createQuery("select p from InvoicingPeriod p where p.uuid=:id", InvoicingPeriod.class)
                .setParameter("id", ids[0]).getSingleResult();
        var day = em.createQuery("select d from WorkingDay d where d.uuid=:id", WorkingDay.class)
                .setParameter("id", ids[1]).getSingleResult();
        // A saved summary can outlive the day's membership in the period.
        var scope = period.scope();
        long count = scope.includes(day.getDate()) ? day.getActivities().stream()
                .filter(a -> a.getProject().getClient().getCode().equals(scope.clientCode())).count() : 0;
        return new PeriodWorkingDay(period, day, count, interactions.currentInteractionContextElseFail().getTimeZone());
    }

    List<PeriodWorkingDay> workingDays(InvoicingPeriod period) {
        var zone = interactions.currentInteractionContextElseFail().getTimeZone();
        return em.createQuery("""
                select a.day, count(a) from Activity a where a.project.client=:client
                and a.day.date between :since and :until
                group by a.day, a.day.date, a.day.owner.name order by a.day.date, a.day.owner.name
                """, Object[].class).setParameter("client", period.getClient())
                .setParameter("since", period.getStartDate()).setParameter("until", period.getEndDate())
                .getResultStream().map(row -> new PeriodWorkingDay(period, (WorkingDay) row[0], (Long) row[1], zone)).toList();
    }

    List<Activity> activities(InvoicingPeriod period) {
        return em.createQuery("""
                select a from Activity a where a.project.client=:client
                and a.day.date between :since and :until order by a.day.date, a.day.owner.name, a.startTime
                """, Activity.class).setParameter("client", period.getClient())
                .setParameter("since", period.getStartDate()).setParameter("until", period.getEndDate()).getResultList();
    }
}
