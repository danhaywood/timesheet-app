package com.danhaywood.timesheetapp;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;

import jakarta.inject.Named;
import jakarta.persistence.LockModeType;
import org.apache.causeway.applib.annotation.*;
import org.apache.causeway.applib.services.repository.RepositoryService;

@Named("timesheet.Projects")
@DomainService
public class Projects {
    private final RepositoryService repository;
    @jakarta.persistence.PersistenceContext jakarta.persistence.EntityManager em;

    void lockForAttachment(Ticket ticket) {
        var matches = em.createQuery("select t from Ticket t where t.uuid=:id", Ticket.class)
                .setParameter("id", ticket.getUuid()).setLockMode(LockModeType.PESSIMISTIC_READ)
                .getResultList();
        if (matches.isEmpty()) throw new IllegalArgumentException("Ticket no longer exists");
    }

    public String validateDeleteTicket(Ticket ticket) {
        return em.createQuery("select a.ticketNumbers from Activity a", String.class).getResultList().stream()
                .anyMatch(text -> BusinessKeys.parse(text).contains(ticket.getNumber()))
                ? "This ticket is linked to a booking." : null;
    }

    @Action(semantics = SemanticsOf.NON_IDEMPOTENT_ARE_YOU_SURE)
    public void deleteTicket(Ticket ticket) {
        removeTicket(ticket.getClient(), ticket);
    }

    void removeTicket(Client client, Ticket selected) {
        var ticket = em.createQuery("select t from Ticket t where t.uuid=:id and t.client=:client", Ticket.class)
                .setParameter("id", selected.getUuid()).setParameter("client", client)
                .setLockMode(LockModeType.PESSIMISTIC_WRITE).getResultList().stream().findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Ticket no longer belongs to this client."));
        String reason = validateDeleteTicket(ticket);
        if (reason != null) throw new IllegalArgumentException(reason);
        // Membership writes lock the same ticket before attaching its number.
        deletion(em, "TICKET", ticket.getNumber(), ticket.getUuid(), client.getCode());
        repository.removeAndFlush(ticket);
    }

    String projectDeletionProblem(Project project) {
        return em.createQuery("select a.uuid from Activity a where a.project=:project", String.class)
                .setParameter("project", project).setMaxResults(1).getResultList().isEmpty()
                ? null : "This project has bookings. Deactivate it instead.";
    }

    void removeProject(Client client, Project selected) {
        var project = em.createQuery("select p from Project p where p.uuid=:id and p.client=:client", Project.class)
                .setParameter("id", selected.getUuid()).setParameter("client", client)
                .setLockMode(LockModeType.PESSIMISTIC_WRITE).getResultList().stream().findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Project no longer belongs to this client."));
        String reason = projectDeletionProblem(project);
        if (reason != null) throw new IllegalArgumentException(reason);
        deletion(em, "PROJECT", project.getCode(), project.getUuid(), client.getCode());
        project.getClient().reserve(project.getCode());
        repository.removeAndFlush(project);
    }

    List<Project> projectsFor(Client client) {
        return em.createQuery("select p from Project p where p.client=:client order by p.code", Project.class)
                .setParameter("client", client).getResultList();
    }

    List<Ticket> ticketsFor(Client client) {
        return em.createQuery("select t from Ticket t where t.client=:client order by t.number", Ticket.class)
                .setParameter("client", client).getResultList();
    }

    static void deletion(jakarta.persistence.EntityManager em, String kind, String key, String generation, String client) {
        em.createNativeQuery("INSERT INTO catalogue_deletion(kind,business_key,generation,parent_code) VALUES (?,?,?,?)")
                .setParameter(1, kind).setParameter(2, key).setParameter(3, generation).setParameter(4, client)
                .executeUpdate();
    }

    public Projects(RepositoryService repository) {
        this.repository = repository;
    }

    @Programmatic public Project create(Client client, String name, String colour, String aliases) {
        return create(client, name, colour, aliases, null);
    }

    @Action public Project create(Client client, String name, String colour,
            @Parameter(optionality = Optionality.OPTIONAL, maxLength = 1000) String aliases,
            @Parameter(optionality = Optionality.OPTIONAL) String code) {
        String problem = validateCreate(client, name, colour, aliases, code);
        if (problem != null) throw new IllegalArgumentException(problem);
        int last = listAll().stream().mapToInt(Project::getPalettePosition).max().orElse(-1);
        // Replicated positions can occupy the entire nonnegative Int range. Ties use UUID order.
        int next = last == Integer.MAX_VALUE ? last : last + 1;
        return repository.persist(new Project(client, name, colour, aliases, next, code));
    }
    public String default2Create() { return "#4772E8"; }

    @Programmatic public String validateCreate(Client client, String name, String colour, String aliases) {
        return validateCreate(client, name, colour, aliases, null);
    }
    public String validateCreate(Client client, String name, String colour, String aliases, String code) {
        try {
            var candidate = new Project(client, name, colour, aliases, 0, code);
            if (clients().stream().anyMatch(c -> c.reserved(candidate.getCode())))
                return "That project code is reserved.";
            return listAll().stream().anyMatch(p -> p.getName().equals(candidate.getName()) || p.getCode().equals(candidate.getCode()))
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

    @Action public Client createClient(String name, boolean includeInClientTotals, Client.TicketPolicy policy,
            @Parameter(optionality = Optionality.OPTIONAL) String code) {
        var problem = validateCreateClient(name, includeInClientTotals, policy, code);
        if (problem != null) throw new IllegalArgumentException(problem);
        return repository.persist(new Client(name, includeInClientTotals, policy, code));
    }
    @Programmatic public Client createClient(String name, boolean includeInClientTotals, Client.TicketPolicy policy) {
        return createClient(name, includeInClientTotals, policy, null);
    }
    public String validateCreateClient(String name, boolean includeInClientTotals, Client.TicketPolicy policy, String requestedCode) {
        try {
            var code = BusinessKeys.code(requestedCode == null ? name : requestedCode);
            return clients().stream().anyMatch(c -> c.getCode().equals(code) || RecordBase.key(c.getName()).equals(RecordBase.key(name)))
                    ? "That client name or code is in use." : null;
        } catch (IllegalArgumentException invalid) {
            return invalid.getMessage();
        }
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
            return tickets().stream().anyMatch(t -> t.getNumber().equals(code)) ? "The catalogue already has ticket " + code + "." : null;
        } catch (IllegalArgumentException ex) {
            return ex.getMessage();
        }
    }

    @Action public TimesheetOwner createOwner(String name,
            @Parameter(optionality = Optionality.OPTIONAL)
            @ParameterLayout(named = "Hour increment (blank for whole minutes)") BigDecimal increment, boolean recordsTimes) {
        checkOwnerName(name);
        return repository.persist(increment == null ? TimesheetOwner.wholeMinutes(name, recordsTimes)
                : new TimesheetOwner(name, increment, recordsTimes));
    }

    private void checkOwnerName(String name) {
        var key = RecordBase.key(name);
        if (owners().stream().anyMatch(o -> RecordBase.key(o.getName()).equals(key)))
            throw new IllegalArgumentException("An owner with this name already exists.");
    }

    public String validateCreateOwner(String name, BigDecimal increment, boolean recordsTimes) {
        try {
            checkOwnerName(name);
            if (increment != null) new TimesheetOwner(name, increment, recordsTimes);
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
