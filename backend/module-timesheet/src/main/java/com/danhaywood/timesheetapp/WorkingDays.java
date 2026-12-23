package com.danhaywood.timesheetapp;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

import jakarta.inject.Named;
import org.apache.causeway.applib.annotation.Action;
import org.apache.causeway.applib.annotation.DomainService;
import org.apache.causeway.applib.annotation.SemanticsOf;
import org.apache.causeway.applib.services.iactn.InteractionProvider;
import org.apache.causeway.applib.services.repository.RepositoryService;
import org.apache.causeway.applib.services.user.UserService;

@Named("timesheet.WorkingDays")
@DomainService
public class WorkingDays {
    private final RepositoryService repository;
    private final InteractionProvider interactions;
    private final Projects projects;
    private final UserService users;

    public WorkingDays(RepositoryService repository, Projects projects, UserService users,
                       InteractionProvider interactions) {
        this.interactions = interactions;
        this.projects = projects;
        this.users = users;
        this.repository = repository;
    }

    @Action
    public WorkingDay openDay(TimesheetOwner owner, LocalDate date) {
        var day = listDays().stream()
                .filter(d -> d.getOwner().getUuid().equals(owner.getUuid()) && d.getDate().equals(date))
                .findFirst().orElseGet(() -> repository.persist(new WorkingDay(owner, date)));
        day.catalogue = projects;
        return day;
    }

    public LocalDate default1OpenDay() {
        var context = interactions.currentInteractionContextElseFail();
        return context.getClock().nowAsLocalDate(context.getTimeZone());
    }

    public TimesheetOwner default0OpenDay() {
        var owners = projects.owners().stream().sorted(Comparator.comparing(TimesheetOwner::getName)).toList();
        return TimesheetOwner.preferred(owners, users.currentUserName().orElse(null));
    }

    @Action(semantics = SemanticsOf.SAFE)
    public List<WorkingDay> listDays() {
        return repository.allInstances(WorkingDay.class).stream()
                .sorted(Comparator.comparing(WorkingDay::getDate).reversed()
                        .thenComparing(d -> d.getOwner().getName())).toList();
    }
}
