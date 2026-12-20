package com.danhaywood.timesheetapp;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

import jakarta.inject.Named;
import org.apache.causeway.applib.annotation.Action;
import org.apache.causeway.applib.annotation.DomainService;
import org.apache.causeway.applib.annotation.SemanticsOf;
import org.apache.causeway.applib.services.repository.RepositoryService;

@Named("timesheet.WorkingDays")
@DomainService
public class WorkingDays {
    private final RepositoryService repository;

    public WorkingDays(RepositoryService repository) {
        this.repository = repository;
    }

    @Action
    public WorkingDay openDay(TimesheetOwner owner, LocalDate date) {
        return listDays().stream()
                .filter(d -> d.getOwner().getUuid().equals(owner.getUuid()) && d.getDate().equals(date))
                .findFirst().orElseGet(() -> repository.persist(new WorkingDay(owner, date)));
    }

    @Action(semantics = SemanticsOf.SAFE)
    public List<WorkingDay> listDays() {
        return repository.allInstances(WorkingDay.class).stream()
                .sorted(Comparator.comparing(WorkingDay::getDate).reversed()
                        .thenComparing(d -> d.getOwner().getName())).toList();
    }
}
