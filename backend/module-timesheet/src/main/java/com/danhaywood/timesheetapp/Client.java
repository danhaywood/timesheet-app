package com.danhaywood.timesheetapp;

import java.time.LocalDate;
import java.util.List;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import jakarta.persistence.*;
import org.apache.causeway.applib.annotation.*;

@Entity
@DomainObjectLayout(cssClassFa = "fa-building")
@Named("timesheet.Client")
@DomainObject(bounding = Bounding.BOUNDED)
public class Client extends RecordBase {
    public enum TicketPolicy { OPTIONAL, ITEMISED }

    @Column(nullable = false)
    private String name;
    @Column(nullable = false, unique = true)
    private String nameKey;
    private boolean included;
    @Enumerated(EnumType.STRING) @Column(nullable = false)
    private TicketPolicy ticketPolicy;

    @Inject @Transient InvoicingPeriods periods;

    public List<InvoicingPeriod> getInvoicingPeriods() { return periods.forClient(this); }

    @Action
    public InvoicingPeriod createInvoicingPeriod(String label, LocalDate startDate, LocalDate endDate) {
        return periods.createInvoicingPeriod(this, label, startDate, endDate);
    }

    public LocalDate default1CreateInvoicingPeriod() { return periods.default2CreateInvoicingPeriod(); }
    public LocalDate default2CreateInvoicingPeriod() { return periods.default3CreateInvoicingPeriod(); }

    public String validateCreateInvoicingPeriod(String label, LocalDate startDate, LocalDate endDate) {
        return periods.validateCreateInvoicingPeriod(this, label, startDate, endDate);
    }

    protected Client() {}

    Client(String name, boolean included, TicketPolicy policy) {
        rename(name);
        configure(included, policy);
    }

    @Title public String getName() { return name; }
    public boolean isIncluded() { return included; }
    public TicketPolicy getTicketPolicy() { return ticketPolicy; }

    @Action
    public Client rename(String name) {
        this.name = name(name);
        nameKey = key(name);
        return this;
    }

    @Action
    public Client configure(boolean includeInClientTotals, TicketPolicy policy) {
        ticketPolicy = java.util.Objects.requireNonNull(policy);
        included = includeInClientTotals;
        return this;
    }
    public boolean default0Configure() { return included; }
    public TicketPolicy default1Configure() { return ticketPolicy; }
}
