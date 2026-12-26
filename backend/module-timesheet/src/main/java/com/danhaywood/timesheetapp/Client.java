package com.danhaywood.timesheetapp;

import java.time.LocalDate;
import java.util.List;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import jakarta.persistence.*;
import org.apache.causeway.applib.annotation.*;
import org.apache.causeway.applib.annotation.Parameter;

@Entity
@DomainObjectLayout(cssClassFa = "fa-building")
@Named("timesheet.Client")
@DomainObject(bounding = Bounding.BOUNDED)
public class Client extends RecordBase {
    public enum TicketPolicy { OPTIONAL, ITEMISED }

    @Column(nullable = false)
    private String name;
    @Column(nullable = false, unique = true, updatable = false, length = 100)
    private String code;

    public String getCode() { return code; }
    @Column(nullable = false, unique = true)
    private String nameKey;
    private boolean included;
    @Enumerated(EnumType.STRING) @Column(nullable = false)
    private TicketPolicy ticketPolicy;
    @Column(name = "ticket_prefix", length = 254)
    private String ticketPrefix;

    @ElementCollection
    @CollectionTable(name = "retired_project_codes")
    @Column(name = "project_code", unique = true, nullable = false)
    private java.util.Set<String> retiredCodes = new java.util.HashSet<>();

    void reserve(String code) { retiredCodes.add(code); }
    boolean hasReservedCodes() { return !retiredCodes.isEmpty(); }
    boolean reserved(String code) { return retiredCodes.contains(code); }

    @Inject @Transient Projects catalogue;
    @Inject @Transient InvoicingPeriods periods;

    public List<Project> getProjects() { return catalogue.projectsFor(this); }
    public List<Ticket> getTickets() { return catalogue.ticketsFor(this); }

    @Action
    public Client createProject(String name, String colour,
            @Parameter(optionality = Optionality.OPTIONAL, maxLength = 1000) String aliases,
            @Parameter(optionality = Optionality.OPTIONAL) String code) {
        catalogue.create(this, name, colour, aliases, code);
        return this;
    }

    public String default1CreateProject() { return catalogue.default2Create(); }

    public String validateCreateProject(String name, String colour, String aliases, String code) {
        return catalogue.validateCreate(this, name, colour, aliases, code);
    }

    @Action(semantics = SemanticsOf.NON_IDEMPOTENT_ARE_YOU_SURE)
    public Client deleteProject(Project project) {
        catalogue.removeProject(this, project);
        return this;
    }

    public List<Project> choices0DeleteProject() { return getProjects(); }

    public String validateDeleteProject(Project project) {
        return project.getClient().getUuid().equals(getUuid())
                ? catalogue.projectDeletionProblem(project) : "Choose a project belonging to this client.";
    }

    @Action
    public Client createTicket(String number) {
        catalogue.createTicket(this, number);
        return this;
    }

    public String validateCreateTicket(String number) { return catalogue.validateCreateTicket(this, number); }

    @Action(semantics = SemanticsOf.NON_IDEMPOTENT_ARE_YOU_SURE)
    public Client deleteTicket(Ticket ticket) {
        catalogue.removeTicket(this, ticket);
        return this;
    }

    public List<Ticket> choices0DeleteTicket() { return getTickets(); }

    public String validateDeleteTicket(Ticket ticket) {
        return ticket.getClient().getUuid().equals(getUuid())
                ? catalogue.validateDeleteTicket(ticket) : "Choose a ticket belonging to this client.";
    }

    public List<InvoicingPeriod> getInvoicingPeriods() { return periods.forClient(this); }

    @Action
    public InvoicingPeriod createInvoicingPeriod(LocalDate startDate, LocalDate endDate, String label) {
        return periods.createInvoicingPeriod(this, startDate, endDate, label);
    }

    public LocalDate default0CreateInvoicingPeriod() { return periods.default1CreateInvoicingPeriod(); }

    public LocalDate default1CreateInvoicingPeriod(LocalDate startDate) {
        return periods.default2CreateInvoicingPeriod(this, startDate);
    }

    public String default2CreateInvoicingPeriod(LocalDate startDate, LocalDate endDate) {
        return periods.default3CreateInvoicingPeriod(this, startDate, endDate);
    }

    public String validateCreateInvoicingPeriod(LocalDate startDate, LocalDate endDate, String label) {
        return periods.validateCreateInvoicingPeriod(this, startDate, endDate, label);
    }

    protected Client() {}

    Client(String name, boolean included, TicketPolicy policy) {
        this(name, included, policy, null);
    }

    Client(String name, boolean included, TicketPolicy policy, String requestedCode) {
        code = requestedCode == null ? BusinessKeys.code(name) : BusinessKeys.code(requestedCode);
        rename(name);
        if ("dsp".equals(nameKey)) ticketPrefix = "WI#";
        configure(included, policy);
    }

    @Title public String getName() { return name; }
    public boolean isIncluded() { return included; }
    public TicketPolicy getTicketPolicy() { return ticketPolicy; }

    public String getTicketPrefix() { return ticketPrefix; }

    @Action
    public Client changeTicketPrefix(@Parameter(optionality = Optionality.OPTIONAL, maxLength = 254) String prefix) {
        var value = prefix == null || prefix.isBlank() ? null : Ticket.normalizedNumber(prefix);
        if (value != null && value.length() > 254) throw new IllegalArgumentException("Use at most 254 characters");
        ticketPrefix = value;
        return this;
    }
    public String default0ChangeTicketPrefix() { return ticketPrefix; }

    String enteredNumber(String input) {
        var code = Ticket.normalizedNumber(input);
        if (ticketPrefix != null && code.matches("[0-9]+") && !code.startsWith(ticketPrefix))
            return Ticket.normalizedNumber(ticketPrefix + code);
        return code;
    }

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
