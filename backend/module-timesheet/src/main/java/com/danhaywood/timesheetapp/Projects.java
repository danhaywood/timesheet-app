package com.danhaywood.timesheetapp;

import java.util.List;

import jakarta.inject.Named;

import org.apache.causeway.applib.annotation.Action;
import org.apache.causeway.applib.annotation.DomainService;
import org.apache.causeway.applib.annotation.Parameter;
import org.apache.causeway.applib.annotation.ParameterLayout;
import org.apache.causeway.applib.annotation.SemanticsOf;
import org.apache.causeway.applib.services.repository.RepositoryService;

@Named("timesheet.Projects")
@DomainService
public class Projects {
    private final RepositoryService repository;

    public Projects(RepositoryService repository) {
        this.repository = repository;
    }

    @Action(semantics = SemanticsOf.NON_IDEMPOTENT)
    public Project create(@Parameter(maxLength = Project.MAX_NAME_LENGTH) @ParameterLayout(named = "Name") String name) {
        return repository.persist(new Project(name));
    }

    public String validateCreate(String name) {
        if (name == null || name.isBlank()) {
            return "Enter a project name.";
        }
        return listAll().stream().anyMatch(project -> project.getName().equals(name.strip()))
                ? "A project with this name already exists." : null;
    }

    @Action(semantics = SemanticsOf.SAFE)
    public List<Project> listAll() {
        return repository.allInstances(Project.class);
    }
}
