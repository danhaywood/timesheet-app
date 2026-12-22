package com.danhaywood.timesheetapp;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;

import jakarta.inject.Named;
import org.apache.causeway.applib.annotation.*;
import org.apache.causeway.applib.services.repository.RepositoryService;

@Named("timesheet.Projects")
@DomainService
public class Projects {
    private final RepositoryService repository;
    @jakarta.persistence.PersistenceContext jakarta.persistence.EntityManager em;

    public String validateDeleteTicket(Ticket ticket) {
        return em.createQuery("select count(l) from ActivityTicket l where l.ticket = :ticket", Long.class)
                .setParameter("ticket", ticket).getSingleResult() > 0 ? "This ticket is linked to a booking." : null;
    }

    @Action(semantics = SemanticsOf.NON_IDEMPOTENT_ARE_YOU_SURE)
    public void deleteTicket(Ticket ticket) {
        em.lock(ticket, jakarta.persistence.LockModeType.PESSIMISTIC_WRITE);
        String reason = validateDeleteTicket(ticket);
        if (reason != null) throw new IllegalArgumentException(reason);
        // The foreign key protects against concurrent attachment after the check.
        repository.removeAndFlush(ticket);
    }

    public Projects(RepositoryService repository) {
        this.repository = repository;
    }

    @Action public Project create(Client client, String name, String colour,
            @Parameter(optionality = Optionality.OPTIONAL, maxLength = 1000) String aliases) {
        int next = listAll().stream().mapToInt(Project::getPalettePosition).max().orElse(-1) + 1;
        return repository.persist(new Project(client, name, colour, aliases, next));
    }
    public String default2Create() { return "#4772E8"; }

    public String validateCreate(Client client, String name, String colour, String aliases) {
        try {
            var candidate = new Project(client, name, colour, aliases, 0);
            return listAll().stream().anyMatch(p -> p.getName().equals(candidate.getName()))
                    ? "A project with this name already exists." : null;
        } catch (IllegalArgumentException ex) {
            return ex.getMessage();
        }
    }

    @Action(semantics = SemanticsOf.SAFE)
    public List<Project> listAll() {
        return repository.allInstances(Project.class).stream()
                .sorted(Comparator.comparingInt(Project::getPalettePosition)).toList();
    }

    @Action public Client createClient(String name, boolean includeInClientTotals, Client.TicketPolicy policy) {
        return repository.persist(new Client(name, includeInClientTotals, policy));
    }
    public boolean default1CreateClient() { return true; }
    public Client.TicketPolicy default2CreateClient() { return Client.TicketPolicy.OPTIONAL; }

    @Action public Ticket createTicket(Client client, String number,
            @Parameter(optionality = Optionality.OPTIONAL) String defaultPrefix) {
        return createTicket(client, number);
    }

    public String default2CreateTicket(Client client, String number) {
        return client == null ? null : client.getTicketPrefix();
    }
    public boolean hide2CreateTicket(Client client, String number) {
        return default2CreateTicket(client, number) == null;
    }
    public String disable2CreateTicket() { return "Applied to numeric input"; }

    public String validateCreateTicket(Client client, String number, String defaultPrefix) {
        return validateCreateTicket(client, number);
    }

    @Programmatic public Ticket createTicket(Client client, String number) {
        var problem = validateCreateTicket(client, number);
        if (problem != null) throw new IllegalArgumentException(problem);
        return repository.persist(new Ticket(client, client.enteredNumber(number)));
    }

    @Programmatic public String validateCreateTicket(Client client, String number) {
        if (client == null) return "Choose a client.";
        try {
            var code = client.enteredNumber(number);
            return tickets().stream().anyMatch(t -> t.getClient().getUuid().equals(client.getUuid())
                    && t.getNumber().equals(code)) ? "This client already has ticket " + code + "." : null;
        } catch (IllegalArgumentException ex) {
            return ex.getMessage();
        }
    }

    @Action public TimesheetOwner createOwner(String name,
            @Parameter(optionality = Optionality.OPTIONAL)
            @ParameterLayout(named = "Hour increment (blank for whole minutes)") BigDecimal increment) {
        checkOwnerName(name);
        return repository.persist(increment == null ? TimesheetOwner.wholeMinutes(name)
                : new TimesheetOwner(name, increment));
    }

    private void checkOwnerName(String name) {
        var key = RecordBase.key(name);
        if (owners().stream().anyMatch(o -> RecordBase.key(o.getName()).equals(key)))
            throw new IllegalArgumentException("An owner with this name already exists.");
    }

    public String validateCreateOwner(String name, BigDecimal increment) {
        try {
            checkOwnerName(name);
            if (increment != null) new TimesheetOwner(name, increment);
            return null;
        } catch (IllegalArgumentException ex) {
            return ex.getMessage();
        }
    }

    @Action(semantics = SemanticsOf.SAFE)
    public List<Client> clients() { return repository.allInstances(Client.class); }

    @Action(semantics = SemanticsOf.SAFE)
    public List<TimesheetOwner> owners() { return repository.allInstances(TimesheetOwner.class); }

    @Action(semantics = SemanticsOf.SAFE)
    public List<Ticket> tickets() { return repository.allInstances(Ticket.class); }
}
