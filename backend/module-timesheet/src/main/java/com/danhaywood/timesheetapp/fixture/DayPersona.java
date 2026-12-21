package com.danhaywood.timesheetapp.fixture;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

import jakarta.inject.Inject;
import org.apache.causeway.applib.services.registry.ServiceRegistry;
import org.apache.causeway.testing.fixtures.applib.personas.BuilderScriptWithResult;
import org.apache.causeway.testing.fixtures.applib.personas.Persona;

import com.danhaywood.timesheetapp.Projects;
import com.danhaywood.timesheetapp.WorkingDay;
import com.danhaywood.timesheetapp.WorkingDays;

public enum DayPersona implements Persona<WorkingDay, DayPersona.Builder> {
    QUARTER_HOURS(OwnerPersona.DAN, "TDA1", "DEMO-101", "Review changes", "0.75", LocalTime.of(9, 0), null),
    DURATION_ONLY(OwnerPersona.SEB, "TDA2", "DEMO-102", "Developer tooling", "1.50", null, null),
    WHOLE_MINUTES(OwnerPersona.ANDI, "BA-CM (MAINT)", "DEMO-103", "Maintenance", null,
            LocalTime.of(5, 55), LocalTime.of(9, 30));

    public static final LocalDate DATE = LocalDate.of(2026, 12, 14);
    private final OwnerPersona owner;
    private final String project;
    private final String ticket;
    private final String summary;
    private final String hours;
    private final LocalTime start;
    private final LocalTime end;

    DayPersona(OwnerPersona owner, String project, String ticket, String summary, String hours,
            LocalTime start, LocalTime end) {
        this.owner = owner;
        this.project = project;
        this.ticket = ticket;
        this.summary = summary;
        this.hours = hours;
        this.start = start;
        this.end = end;
    }

    @Override public Builder builder() { return new Builder(this); }

    @Override public WorkingDay findUsing(ServiceRegistry services) {
        var id = owner.findUsing(services).getUuid();
        return services.lookupService(WorkingDays.class).orElseThrow().listDays().stream()
                .filter(day -> day.getDate().equals(DATE) && day.getOwner().getUuid().equals(id))
                .findFirst().orElseThrow();
    }

    public static class Builder extends BuilderScriptWithResult<WorkingDay> {
        @Inject Projects projects;
        @Inject WorkingDays days;
        private final DayPersona persona;

        Builder(DayPersona persona) { this.persona = persona; }

        @Override protected WorkingDay buildResult(ExecutionContext ec) {
            var day = days.openDay(findUsing(persona.owner), DATE);
            var project = projects.listAll().stream().filter(p -> p.getName().equals(persona.project))
                    .findFirst().orElseThrow();
            var ticket = projects.createTicket(project.getClient(), persona.ticket).describe(persona.summary, null);
            if (persona.end == null) {
                var hours = new BigDecimal(persona.hours);
                day.record(project, hours, persona.start, persona.summary);
                day.getActivities().getLast().addTicket(ticket, hours);
            } else {
                day.recordMinutes(project, persona.start, persona.end, null, persona.summary);
                var activity = day.getActivities().getLast();
                activity.addTicketMinutes(ticket, activity.default1AddTicketMinutes());
            }
            return day;
        }
    }
}
