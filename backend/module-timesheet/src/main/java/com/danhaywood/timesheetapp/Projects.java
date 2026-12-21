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
            new Project(client, name, colour, aliases, 0);
            return listAll().stream().anyMatch(p -> RecordBase.key(p.getName()).equals(RecordBase.key(name)))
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

    @Action public Ticket createTicket(Client client, String number) {
        return repository.persist(new Ticket(client, number));
    }

    @Action public TimesheetOwner createMinuteOwner(String name) {
        checkOwnerName(name);
        return repository.persist(TimesheetOwner.wholeMinutes(name));
    }

    @Action public TimesheetOwner createOwner(String name, BigDecimal increment) {
        checkOwnerName(name);
        return repository.persist(new TimesheetOwner(name, increment));
    }

    private void checkOwnerName(String name) {
        var key = RecordBase.key(name);
        if (owners().stream().anyMatch(o -> RecordBase.key(o.getName()).equals(key)))
            throw new IllegalArgumentException("An owner with this name already exists.");
    }

    public String validateCreateOwner(String name, BigDecimal increment) {
        return validateCreateMinuteOwner(name);
    }

    public String validateCreateMinuteOwner(String name) {
        try {
            checkOwnerName(name);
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
