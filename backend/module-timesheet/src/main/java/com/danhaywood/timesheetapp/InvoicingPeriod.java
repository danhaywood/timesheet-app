package com.danhaywood.timesheetapp;

import java.time.LocalDate;
import java.util.List;

import jakarta.inject.Inject;
import jakarta.inject.Named;
import jakarta.persistence.*;
import org.apache.causeway.applib.annotation.*;

@Entity
@Named("timesheet.InvoicingPeriod")
@DomainObject
@DomainObjectLayout(cssClassFa = "fa-calendar-days")
public class InvoicingPeriod extends RecordBase {
    @ManyToOne(optional = false) @JoinColumn(name = "client_id", updatable = false)
    private Client client;
    @Column(nullable = false)
    private String label;
    @Column(nullable = false)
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
    record Scope(String id, long version, String clientId, String label, LocalDate start, LocalDate end) {
        boolean includes(LocalDate date) {
            return !date.isBefore(start) && !date.isAfter(end);
        }
    }

    Scope scope() { return new Scope(getUuid(), version(), client.getUuid(), label, startDate, endDate); }

    public List<PeriodWorkingDay> getWorkingDays() { return periods.workingDays(this); }

    public List<Activity> getActivities() { return periods.activities(this); }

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
