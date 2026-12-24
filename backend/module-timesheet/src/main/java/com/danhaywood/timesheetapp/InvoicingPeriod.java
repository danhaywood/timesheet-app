package com.danhaywood.timesheetapp;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import jakarta.inject.Inject;
import jakarta.inject.Named;
import jakarta.persistence.*;
import org.apache.causeway.applib.annotation.*;

@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"client_id", "period_start"}))
@Named("timesheet.InvoicingPeriod")
@DomainObject
@DomainObjectLayout(cssClassFa = "fa-calendar-days")
public class InvoicingPeriod extends RecordBase {
    @ManyToOne(optional = false) @JoinColumn(name = "client_id", updatable = false)
    private Client client;
    @Column(nullable = false)
    private String label;
    @Column(nullable = false, name = "period_start")
    private LocalDate startDate;
    @Column(nullable = false)
    private LocalDate endDate;

    @Inject @Transient InvoicingPeriods periods;

    protected InvoicingPeriod() {}

    InvoicingPeriod(Client client, String label, LocalDate startDate, LocalDate endDate) {
        this.client = client;
        assign(label, startDate, endDate);
    }

    private void assign(String label, LocalDate startDate, LocalDate endDate) {
        this.label = name(label);
        this.startDate = startDate;
        this.endDate = endDate;
    }

    public String title() {
        return client.getName() + " · " + label + " (" + startDate + " – " + endDate + ")";
    }

    public Client getClient() { return client; }
    public String getLabel() { return label; }
    public LocalDate getStartDate() { return startDate; }
    public LocalDate getEndDate() { return endDate; }

    /** A review keeps the selected boundaries and revision, never a managed entity. */
    record Scope(long version, String clientCode, String label, LocalDate start, LocalDate end) {
        boolean includes(LocalDate date) {
            return !date.isBefore(start) && !date.isAfter(end);
        }
    }

    Scope scope() { return new Scope(version(), client.getCode(), label, startDate, endDate); }

    public List<PeriodWorkingDay> getWorkingDays() { return periods.workingDays(this); }

    /** Re-read the complete selection in the export transaction, including days added since preview. */
    @Programmatic
    public List<DayReport> finalReports() {
        return getWorkingDays().stream().map(row -> DayReport.finalise(row.getDay(),
                a -> client.getUuid().equals(a.getProject().getClient().getUuid()))).toList();
    }

    public List<Activity> getActivities() { return periods.activities(this); }

    @Action(semantics = SemanticsOf.SAFE)
    public InvoicingPeriod changePeriod(InvoicingPeriod period) {
        if (period == null || !period.getClient().getUuid().equals(client.getUuid()))
            throw new IllegalArgumentException("Choose a period for " + client.getName());
        return period;
    }

    public List<InvoicingPeriod> choices0ChangePeriod() { return periods.forClient(client); }
    public InvoicingPeriod default0ChangePeriod() { return this; }

    // The period picker lists the most recent period first.
    private Optional<InvoicingPeriod> adjacentPeriod(int direction) {
        return adjacent(choices0ChangePeriod(), this, -direction);
    }

    @Action
    public InvoicingPeriod previousPeriod() {
        return adjacentPeriod(-1).orElseGet(() -> {
            if (startDate.getDayOfMonth() != 1) throw new IllegalStateException("No earlier period");
            return periods.createMonth(client, YearMonth.from(startDate).minusMonths(1));
        });
    }

    public String disablePreviousPeriod() {
        return startDate.getDayOfMonth() == 1 || adjacentPeriod(-1).isPresent() ? null : "No earlier period";
    }

    @Action
    public InvoicingPeriod nextPeriod() {
        return adjacentPeriod(1).orElseGet(() -> {
            if (endDate.getDayOfMonth() != endDate.lengthOfMonth()) throw new IllegalStateException("No later period");
            return periods.createMonth(client, YearMonth.from(endDate).plusMonths(1));
        });
    }

    public String disableNextPeriod() {
        return endDate.getDayOfMonth() == endDate.lengthOfMonth() || adjacentPeriod(1).isPresent() ? null : "No later period";
    }

    @Action(semantics = SemanticsOf.SAFE)
    public InvoicingPeriod changeClient(Client client) {
        return periods.forClient(client).stream()
                .min(Comparator.comparingLong((InvoicingPeriod p) -> p.distanceTo(startDate))
                        .thenComparing(InvoicingPeriod::getStartDate))
                .orElseThrow(() -> new IllegalArgumentException("Choose a client with invoicing periods"));
    }

    private long distanceTo(LocalDate date) {
        if (date.isBefore(startDate)) return startDate.toEpochDay() - date.toEpochDay();
        if (date.isAfter(endDate)) return date.toEpochDay() - endDate.toEpochDay();
        return 0;
    }

    public List<Client> choices0ChangeClient() { return periods.clientsWithPeriods(); }
    public Client default0ChangeClient() { return client; }

    private Optional<Client> adjacentClient(int direction) {
        return adjacent(choices0ChangeClient(), client, direction);
    }

    @Action(semantics = SemanticsOf.SAFE)
    public InvoicingPeriod previousClient() {
        return changeClient(adjacentClient(-1).orElseThrow(() -> new IllegalStateException("No previous client")));
    }
    public String disablePreviousClient() { return adjacentClient(-1).isEmpty() ? "No previous client" : null; }

    @Action(semantics = SemanticsOf.SAFE)
    public InvoicingPeriod nextClient() {
        return changeClient(adjacentClient(1).orElseThrow(() -> new IllegalStateException("No next client")));
    }
    public String disableNextClient() { return adjacentClient(1).isEmpty() ? "No next client" : null; }

    private static <T extends RecordBase> Optional<T> adjacent(List<T> choices, T current, int offset) {
        for (int i = 0; i < choices.size(); i++) {
            if (choices.get(i).getUuid().equals(current.getUuid())) {
                int target = i + offset;
                if (target >= 0 && target < choices.size()) return Optional.of(choices.get(target));
                break;
            }
        }
        return Optional.empty();
    }

    @Action
    public InvoicingPeriod amend(String label, LocalDate startDate, LocalDate endDate) {
        periods.checkWrite(client, label, startDate, endDate, this);
        assign(label, startDate, endDate);
        return this;
    }

    public String default0Amend() { return label; }
    public LocalDate default1Amend() { return startDate; }
    public LocalDate default2Amend() { return endDate; }
    public String validateAmend(String label, LocalDate startDate, LocalDate endDate) {
        return periods.problem(client, label, startDate, endDate, this);
    }
}
