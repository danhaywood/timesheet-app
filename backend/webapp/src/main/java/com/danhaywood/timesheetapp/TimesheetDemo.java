package com.danhaywood.timesheetapp;

import jakarta.inject.Inject;
import org.apache.causeway.testing.fixtures.applib.fixturescripts.FixtureScript;

import com.danhaywood.timesheetapp.fixture.ClientPersona;
import com.danhaywood.timesheetapp.fixture.DayPersona;
import com.danhaywood.timesheetapp.fixture.OwnerPersona;
import com.danhaywood.timesheetapp.fixture.PeriodPersona;

public class TimesheetDemo extends FixtureScript {
    @Inject Projects projects;

    @Override protected void execute(ExecutionContext ec) {
        if (!projects.clients().isEmpty() || !projects.owners().isEmpty()) return;
        ec.executeChildren(this, OwnerPersona.values());
        ec.executeChildren(this, ClientPersona.values());
        ec.executeChildren(this, PeriodPersona.values());
        ec.executeChildren(this, DayPersona.values());
    }
}
