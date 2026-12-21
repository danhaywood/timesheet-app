package com.danhaywood.timesheetapp.fixture;

import java.time.LocalDate;
import jakarta.inject.Inject;

import org.apache.causeway.applib.services.registry.ServiceRegistry;
import org.apache.causeway.testing.fixtures.applib.personas.BuilderScriptWithResult;
import org.apache.causeway.testing.fixtures.applib.personas.Persona;

import com.danhaywood.timesheetapp.InvoicingPeriod;
import com.danhaywood.timesheetapp.InvoicingPeriods;

public enum PeriodPersona implements Persona<InvoicingPeriod, PeriodPersona.Builder> {
    DSP_FIRST(ClientPersona.DSP, "December 2026 Part 1", 1, 11),
    DSP_SECOND(ClientPersona.DSP, "December 2026 Part 2", 12, 31),
    ECP(ClientPersona.ECP, "December 2026", 1, 31);

    private final ClientPersona client;
    private final String label;
    private final LocalDate start;
    private final LocalDate end;

    PeriodPersona(ClientPersona client, String label, int start, int end) {
        this.client = client;
        this.label = label;
        this.start = LocalDate.of(2026, 12, start);
        this.end = LocalDate.of(2026, 12, end);
    }

    @Override public Builder builder() { return new Builder(this); }

    @Override public InvoicingPeriod findUsing(ServiceRegistry services) {
        return client.findUsing(services).getInvoicingPeriods().stream()
                .filter(p -> p.getStartDate().equals(start)).findFirst().orElseThrow();
    }

    public static class Builder extends BuilderScriptWithResult<InvoicingPeriod> {
        @Inject InvoicingPeriods periods;
        private final PeriodPersona persona;

        Builder(PeriodPersona persona) { this.persona = persona; }

        @Override protected InvoicingPeriod buildResult(ExecutionContext ec) {
            return periods.createInvoicingPeriod(findUsing(persona.client), persona.start, persona.end, persona.label);
        }
    }
}
