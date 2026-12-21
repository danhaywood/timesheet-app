package com.danhaywood.timesheetapp.fixture;

import java.math.BigDecimal;

import jakarta.inject.Inject;
import org.apache.causeway.applib.services.registry.ServiceRegistry;
import org.apache.causeway.testing.fixtures.applib.personas.BuilderScriptWithResult;
import org.apache.causeway.testing.fixtures.applib.personas.Persona;

import com.danhaywood.timesheetapp.Projects;
import com.danhaywood.timesheetapp.TimesheetOwner;

public enum OwnerPersona implements Persona<TimesheetOwner, OwnerPersona.Builder> {
    DAN("Dan", "0.25"),
    SEB("Seb", "0.50"),
    ANDI("Andi", null);

    private final String name;
    private final String increment;

    OwnerPersona(String name, String increment) {
        this.name = name;
        this.increment = increment;
    }

    @Override public Builder builder() { return new Builder(this); }

    @Override public TimesheetOwner findUsing(ServiceRegistry services) {
        return services.lookupService(Projects.class).orElseThrow().owners().stream()
                .filter(owner -> owner.getName().equals(name)).findFirst().orElseThrow();
    }

    public static class Builder extends BuilderScriptWithResult<TimesheetOwner> {
        @Inject Projects projects;
        private final OwnerPersona persona;

        Builder(OwnerPersona persona) { this.persona = persona; }

        @Override protected TimesheetOwner buildResult(ExecutionContext ec) {
            var owner = persona.increment == null ? projects.createMinuteOwner(persona.name)
                    : projects.createOwner(persona.name, new BigDecimal(persona.increment));
            if (persona == DAN) owner.assignLogin("owner");
            return owner;
        }
    }
}
