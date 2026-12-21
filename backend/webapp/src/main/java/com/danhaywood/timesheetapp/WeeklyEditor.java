package com.danhaywood.timesheetapp;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import jakarta.inject.Named;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import org.apache.causeway.applib.annotation.*;
import org.apache.causeway.applib.services.user.UserService;
import tools.jackson.databind.json.JsonMapper;

@Named("timesheet.WeeklyEditor")
@DomainService
public class WeeklyEditor {
    static final JsonMapper JSON = JsonMapper.builder().build();
    private final DayEdits edits;
    private final Projects projects;
    private final UserService users;
    @PersistenceContext EntityManager em;

    public WeeklyEditor(Projects projects, UserService users, DayEdits edits) {
        this.edits = edits;
        this.projects = projects;
        this.users = users;
    }

    private List<TimesheetOwner> scope() {
        if (users.currentUserName().filter("owner"::equals).isEmpty()) throw new SecurityException("Sign in");
        return projects.owners().stream().sorted(Comparator.comparing(TimesheetOwner::getName)).toList();
    }

    static TimesheetOwner resolve(List<TimesheetOwner> scope, String id) {
        return scope.stream().filter(o -> o.getUuid().equals(id)).findFirst()
                .orElseThrow(() -> new SecurityException("Owner unavailable"));
    }

    @Action(semantics = SemanticsOf.SAFE)
    public java.net.URL weeklyTimesheet() throws java.net.MalformedURLException {
        return org.springframework.web.servlet.support.ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/timesheet/index.html").build().toUri().toURL();
    }

    @Action(semantics = SemanticsOf.SAFE)
    @ActionLayout(named = "Import Seb's DSP Timesheet")
    public java.net.URL importSebTimesheet() throws java.net.MalformedURLException {
        return org.springframework.web.servlet.support.ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/wicket/import-seb").build().toUri().toURL();
    }

    public boolean hideWeeklyTimesheet() {
        return !ApplicationPages.editorAvailable();
    }

    // Keep the JSON operations available to GraphQL and out of Wicket menus.
    public boolean hideWeek() { return org.apache.wicket.request.cycle.RequestCycle.get() != null; }
    public boolean hideSubmit() { return hideWeek(); }

    @Action(semantics = SemanticsOf.SAFE)
    public String week(@Parameter(maxLength = 250000) String request) {
        var query = JSON.readTree(request);
        var owners = scope();
        if (owners.isEmpty()) return "{\"owners\":[]}";
        var owner = query.hasNonNull("owner") ? resolve(owners, query.get("owner").asString())
                : TimesheetOwner.preferred(owners, users.currentUserName().orElseThrow());
        var monday = LocalDate.parse(query.required("monday").asString());
        if (monday.getDayOfWeek() != DayOfWeek.MONDAY) throw new IllegalArgumentException("Choose Monday");
        var days = em.createQuery("select d from WorkingDay d where d.owner = :owner and d.date between :a and :b",
                WorkingDay.class).setParameter("owner", owner).setParameter("a", monday)
                .setParameter("b", monday.plusDays(6)).getResultList();
        return JSON.writeValueAsString(WeekView.read(owners, owner, monday, projects, days));
    }

    @Action
    public String submit(@Parameter(maxLength = 250000) String command) {
        var cmd = JSON.readValue(command, DayEdits.Command.class);
        resolve(scope(), cmd.owner());
        return edits.execute(cmd);
    }
}
