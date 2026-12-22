package com.danhaywood.timesheetapp;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import jakarta.inject.Named;
import org.apache.causeway.applib.annotation.*;

/**
 * No entity or mutable command base escapes the read.
 * Use Causeway's Serializable facet because native record mementos cannot encode list components.
 */
@Named("timesheet.TypedWeek")
@DomainObject(nature = Nature.VIEW_MODEL, editing = Editing.DISABLED)
public record TypedWeek(Owner owner, List<ClientRow> clients, List<ProjectRow> projects,
                        List<TicketRow> tickets, List<Day> days) implements Serializable {

    @Named("timesheet.WeekOwner")
    @DomainObject(nature = Nature.VIEW_MODEL, editing = Editing.DISABLED)
    public record Owner(String id, long revision, String name, boolean active,
                        long incrementSeconds, boolean wholeMinutes) implements Serializable {}

    @Named("timesheet.WeekClient")
    @DomainObject(nature = Nature.VIEW_MODEL, editing = Editing.DISABLED)
    public record ClientRow(String id, long revision, String name, boolean included, String ticketPolicy,
                            @Property(optionality = Optionality.OPTIONAL) String ticketPrefix) implements Serializable {}

    @Named("timesheet.WeekAlias")
    @DomainObject(nature = Nature.VIEW_MODEL, editing = Editing.DISABLED)
    public record Alias(String value) implements Serializable {}

    @Named("timesheet.WeekProject")
    @DomainObject(nature = Nature.VIEW_MODEL, editing = Editing.DISABLED)
    public record ProjectRow(String id, long revision, String clientId, String name,
                             @Property(optionality = Optionality.OPTIONAL) String description,
                             List<Alias> aliases, String colour, int palettePosition, boolean active) implements Serializable {
        static ProjectRow of(Project p) {
            var aliases = p.getAliases() == null || p.getAliases().isBlank() ? List.<Alias>of()
                    : Arrays.stream(p.getAliases().split(",")).map(String::strip).map(Alias::new).toList();
            return new ProjectRow(p.getUuid(), p.version(), p.getClient().getUuid(), p.getName(),
                    p.getDescription(), aliases, p.getColour(), p.getPalettePosition(), p.isActive());
        }
    }

    @Named("timesheet.WeekTicket")
    @DomainObject(nature = Nature.VIEW_MODEL, editing = Editing.DISABLED)
    public record TicketRow(String id, long revision, String clientId, String number,
                            @Property(optionality = Optionality.OPTIONAL) String summary,
                            @Property(optionality = Optionality.OPTIONAL) String description) implements Serializable {}

    @Named("timesheet.WeekLink")
    @DomainObject(nature = Nature.VIEW_MODEL, editing = Editing.DISABLED)
    public record Link(String id, long revision, String ticketId,
                       @Property(optionality = Optionality.OPTIONAL) Long allocatedSeconds) implements Serializable {}

    @Named("timesheet.WeekActivity")
    @DomainObject(nature = Nature.VIEW_MODEL, editing = Editing.DISABLED)
    public record Booking(String id, long revision, String projectId,
                          @Property(optionality = Optionality.OPTIONAL) Integer startSecond,
                          long durationSeconds, @Property(optionality = Optionality.OPTIONAL) String notes,
                          boolean ready, List<Link> links) implements Serializable {
        static Booking of(Activity a, Set<String> ticketIds) {
            var links = a.getTickets().stream().sorted(Comparator.comparing(ActivityTicket::getUuid)).map(link -> {
                var ticket = link.getTicket();
                if (!ticketIds.contains(ticket.getUuid()) ||
                        !ticket.getClient().getUuid().equals(a.getProject().getClient().getUuid()))
                    throw new SecurityException("Ticket unavailable");
                return new Link(link.getUuid(), link.version(), ticket.getUuid(), link.allocatedSeconds());
            }).toList();
            return new Booking(a.getUuid(), a.version(), a.getProject().getUuid(),
                    a.getStartTime() == null ? null : a.getStartTime().toSecondOfDay(), a.durationSeconds(),
                    a.getNotes(), "Ready".equals(a.getExportStatus()), links);
        }
    }

    @Named("timesheet.WeekDay")
    @DomainObject(nature = Nature.VIEW_MODEL, editing = Editing.DISABLED)
    public record Day(String date, @Property(optionality = Optionality.OPTIONAL) String id,
                      long revision, List<Booking> activities) implements Serializable {}

    static TypedWeek read(WeekGrants.Scope scope, TimesheetOwner owner, LocalDate monday,
                          Projects catalogue, List<WorkingDay> persisted) {
        var clients = catalogue.clients().stream().filter(scope::allows).sorted(Comparator.comparing(Client::getUuid))
                .map(c -> new ClientRow(c.getUuid(), c.version(), c.getName(), c.isIncluded(),
                        c.getTicketPolicy().name(), c.getTicketPrefix())).toList();
        var clientIds = clients.stream().map(ClientRow::id).collect(Collectors.toSet());
        var projects = catalogue.listAll().stream().filter(scope::allows)
                .sorted(Comparator.comparingInt(Project::getPalettePosition).thenComparing(Project::getUuid))
                .map(ProjectRow::of).toList();
        var tickets = catalogue.tickets().stream().filter(scope::allows).sorted(Comparator.comparing(Ticket::getUuid))
                .map(t -> new TicketRow(t.getUuid(), t.version(), t.getClient().getUuid(),
                        t.getNumber(), t.getSummary(), t.getDescription())).toList();
        if (projects.stream().anyMatch(p -> !clientIds.contains(p.clientId()))
                || tickets.stream().anyMatch(t -> !clientIds.contains(t.clientId())))
            throw new IllegalStateException("Incomplete catalogue");
        var projectIds = projects.stream().map(ProjectRow::id).collect(Collectors.toSet());
        var ticketIds = tickets.stream().map(TicketRow::id).collect(Collectors.toSet());
        var byDate = persisted.stream().collect(Collectors.toMap(WorkingDay::getDate, Function.identity()));
        var days = IntStream.range(0, 7).mapToObj(monday::plusDays).map(date -> {
            var day = byDate.get(date);
            if (day == null) return new Day(date.toString(), null, 0, List.of());
            var activities = day.getActivities().stream().filter(a -> scope.allows(a.getProject()))
                    .sorted(Comparator.comparing(Activity::getStartTime, Comparator.nullsLast(Comparator.naturalOrder()))
                            .thenComparing(Activity::getUuid))
                    .map(a -> {
                        if (!projectIds.contains(a.getProject().getUuid()))
                            throw new IllegalStateException("Incomplete catalogue");
                        return Booking.of(a, ticketIds);
                    }).toList();
            return new Day(date.toString(), day.getUuid(), day.version(), activities);
        }).toList();
        return new TypedWeek(new Owner(owner.getUuid(), owner.version(), owner.getName(), owner.isActive(),
                owner.incrementSeconds(), owner.isWholeMinutes()), clients, projects, tickets, days);
    }
}
