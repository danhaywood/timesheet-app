package com.danhaywood.timesheetapp;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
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
                        long incrementSeconds, boolean wholeMinutes, boolean recordsTimes) implements Serializable {}

    @Named("timesheet.WeekClient")
    @DomainObject(nature = Nature.VIEW_MODEL, editing = Editing.DISABLED)
    public record ClientRow(String clientCode, long revision, String name, boolean included, String ticketPolicy,
                            @Property(optionality = Optionality.OPTIONAL) String ticketPrefix) implements Serializable {}

    @Named("timesheet.WeekAlias")
    @DomainObject(nature = Nature.VIEW_MODEL, editing = Editing.DISABLED)
    public record Alias(String value) implements Serializable {}

    @Named("timesheet.WeekProject")
    @DomainObject(nature = Nature.VIEW_MODEL, editing = Editing.DISABLED)
    public record ProjectRow(String projectCode, long revision, String clientCode, String name,
                             @Property(optionality = Optionality.OPTIONAL) String description,
                             List<Alias> aliases, String colour, int palettePosition, boolean active) implements Serializable {
        static ProjectRow of(Project p) {
            var aliases = p.getAliases() == null || p.getAliases().isBlank() ? List.<Alias>of()
                    : Arrays.stream(p.getAliases().split(",")).map(String::strip).map(Alias::new).toList();
            return new ProjectRow(p.getCode(), p.version(), p.getClient().getCode(), p.getName(),
                    p.getDescription(), aliases, p.getColour(), p.getPalettePosition(), p.isActive());
        }
    }

    @Named("timesheet.WeekTicket")
    @DomainObject(nature = Nature.VIEW_MODEL, editing = Editing.DISABLED)
    public record TicketRow(String ticketNumber, long revision, String clientCode,
                            @Property(optionality = Optionality.OPTIONAL) String summary,
                            @Property(optionality = Optionality.OPTIONAL) String description) implements Serializable {}

    @Named("timesheet.WeekActivity")
    @DomainObject(nature = Nature.VIEW_MODEL, editing = Editing.DISABLED)
    public record Booking(String id, long revision, String origin, String projectCode,
                          @Property(optionality = Optionality.OPTIONAL) Integer startSecond,
                          long durationSeconds, @Property(optionality = Optionality.OPTIONAL) String notes,
                          boolean ready, List<Alias> ticketNumbers) implements Serializable {
        static Booking of(Activity a, java.util.Map<String, String> tickets) {
            var numbers = a.numbers().stream().map(number -> {
                if (!a.getProject().getClient().getCode().equals(tickets.get(number)))
                    throw new SecurityException("Ticket unavailable");
                return new Alias(number);
            }).toList();
            return new Booking(a.getUuid(), a.version(), a.getOrigin().name(), a.getProject().getCode(),
                    a.getStartTime() == null ? null : a.getStartTime().toSecondOfDay(), a.durationSeconds(),
                    a.getNotes(), "Ready".equals(a.getExportStatus()), numbers);
        }
    }

    @Named("timesheet.WeekDay")
    @DomainObject(nature = Nature.VIEW_MODEL, editing = Editing.DISABLED)
    public record Day(String date, boolean persisted,
                      long revision, List<Booking> activities) implements Serializable {}

    static TypedWeek read(WeekGrants.Scope scope, TimesheetOwner owner, LocalDate monday,
                          Projects catalogue, List<WorkingDay> persisted) {
        var clients = catalogue.clients().stream().filter(scope::allows).sorted(Comparator.comparing(Client::getUuid))
                .map(c -> new ClientRow(c.getCode(), c.version(), c.getName(), c.isIncluded(),
                        c.getTicketPolicy().name(), c.getTicketPrefix())).toList();
        var clientIds = clients.stream().map(ClientRow::clientCode).collect(Collectors.toSet());
        var projects = catalogue.listAll().stream().filter(scope::allows)
                .sorted(Comparator.comparingInt(Project::getPalettePosition).thenComparing(Project::getUuid))
                .map(ProjectRow::of).toList();
        var tickets = catalogue.tickets().stream().filter(scope::allows).sorted(Comparator.comparing(Ticket::getUuid))
                .map(t -> new TicketRow(t.getNumber(), t.version(), t.getClient().getCode(), t.getSummary(), t.getDescription())).toList();
        if (projects.stream().anyMatch(p -> !clientIds.contains(p.clientCode()))
                || tickets.stream().anyMatch(t -> !clientIds.contains(t.clientCode())))
            throw new IllegalStateException("Incomplete catalogue");
        var projectIds = projects.stream().map(ProjectRow::projectCode).collect(Collectors.toSet());
        var ticketIds = tickets.stream().collect(Collectors.toMap(TicketRow::ticketNumber, TicketRow::clientCode));
        var byDate = persisted.stream().collect(Collectors.toMap(WorkingDay::getDate, Function.identity()));
        var days = IntStream.range(0, 7).mapToObj(monday::plusDays).map(date -> {
            var day = byDate.get(date);
            if (day == null) return new Day(date.toString(), false, 0, List.of());
            var activities = day.getActivities().stream().filter(a -> scope.allows(a.getProject()))
                    .sorted(Comparator.comparing(Activity::getStartTime, Comparator.nullsLast(Comparator.naturalOrder()))
                            .thenComparing(Activity::getUuid))
                    .map(a -> {
                        if (!projectIds.contains(a.getProject().getCode()))
                            throw new IllegalStateException("Incomplete catalogue");
                        return Booking.of(a, ticketIds);
                    }).toList();
            return new Day(date.toString(), true, day.version(), activities);
        }).toList();
        return new TypedWeek(new Owner(owner.getUuid(), owner.version(), owner.getName(), owner.isActive(),
                owner.incrementSeconds(), owner.isWholeMinutes(), owner.isRecordsTimes()), clients, projects, tickets, days);
    }
}
