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
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import org.springframework.web.util.UriComponentsBuilder;
import tools.jackson.databind.json.JsonMapper;

@Named("timesheet.WeeklyEditor")
@DomainService
public class WeeklyEditor {
    static final JsonMapper JSON = JsonMapper.builder().build();
    private final DayEdits edits;
    private final Projects projects;
    private final UserService users;
    private final WeekGrants grants;
    @PersistenceContext EntityManager em;

    public WeeklyEditor(Projects projects, UserService users, DayEdits edits, WeekGrants grants) {
        this.grants = grants;
        this.edits = edits;
        this.projects = projects;
        this.users = users;
    }

    private WeekGrants.Scope permissions() {
        return grants.forUser(users.currentUserName().orElseThrow(() -> new SecurityException("Sign in")));
    }

    private List<TimesheetOwner> scope() {
        if (!permissions().administrator()) throw new SecurityException("Administrator required");
        return projects.owners().stream().sorted(Comparator.comparing(TimesheetOwner::getName)).toList();
    }

    static TimesheetOwner resolve(List<TimesheetOwner> scope, String id) {
        return scope.stream().filter(o -> o.getUuid().equals(id)).findFirst()
                .orElseThrow(() -> new SecurityException("Owner unavailable"));
    }

    static UriComponentsBuilder editorLink() {
        return ServletUriComponentsBuilder.fromCurrentContextPath().path("/timesheet/index.html");
    }

    // Keep the editor operations available to GraphQL and out of Wicket menus.
    public boolean hideWeek() { return org.apache.wicket.request.cycle.RequestCycle.get() != null; }
    public boolean hideOwnerChoices() { return hideWeek(); }

    @Action(semantics = SemanticsOf.SAFE)
    public String ownerChoices() {
        var scope = permissions();
        var allowed = projects.owners().stream().filter(scope::allows)
                .sorted(Comparator.comparing(TimesheetOwner::getName)).toList();
        var result = JSON.createObjectNode();
        var choices = result.putArray("owners");
        allowed.forEach(o -> choices.addObject().put("id", o.getUuid()).put("name", o.getName()));
        if (!allowed.isEmpty())
            result.put("preferred", TimesheetOwner.preferred(allowed, users.currentUserName().orElseThrow()).getUuid());
        return result.toString();
    }

    public boolean hideTypedWeek() { return hideWeek(); }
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
        return JSON.writeValueAsString(WeekView.read(owners, owner, monday, projects, days(owner, monday)));
    }

    @Action(semantics = SemanticsOf.SAFE)
    public TypedWeek typedWeek(String owner, String monday) {
        var scope = permissions();
        var selected = projects.owners().stream().filter(scope::allows).filter(o -> o.getUuid().equals(owner))
                .findFirst().orElseThrow(() -> new SecurityException("Owner unavailable"));
        var date = LocalDate.parse(monday);
        if (date.getDayOfWeek() != DayOfWeek.MONDAY) throw new IllegalArgumentException("Choose Monday");
        return TypedWeek.read(scope, selected, date, projects, days(selected, date));
    }

    private List<WorkingDay> days(TimesheetOwner owner, LocalDate monday) {
        return em.createQuery("select d from WorkingDay d where d.owner = :owner and d.date between :a and :b",
                WorkingDay.class).setParameter("owner", owner).setParameter("a", monday)
                .setParameter("b", monday.plusDays(6)).getResultList();
    }

    @Action
    public String submit(@Parameter(maxLength = 250000) String command) {
        var cmd = JSON.readValue(command, DayEdits.Command.class);
        resolve(scope(), cmd.owner());
        return edits.execute(cmd);
    }
}
