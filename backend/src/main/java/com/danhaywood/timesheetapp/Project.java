package com.danhaywood.timesheetapp;

import jakarta.inject.Named;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Version;

import org.apache.causeway.applib.annotation.DomainObject;
import org.apache.causeway.applib.annotation.Title;

@Entity
@Named("timesheet.Project")
@DomainObject
public class Project {
    static final int MAX_NAME_LENGTH = 100;

    @Id @GeneratedValue
    private Long id;

    @Version
    private int version;

    @Column(nullable = false, unique = true, length = MAX_NAME_LENGTH)
    private String name;

    protected Project() {}

    Project(String name) {
        this.name = name.strip();
    }

    @Title
    public String getName() {
        return name;
    }
}
