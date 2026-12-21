package com.danhaywood.timesheetapp;

import jakarta.inject.Inject;
import org.apache.causeway.applib.annotation.Action;
import org.apache.causeway.applib.annotation.MemberSupport;

@Action
public class InvoicingPeriod_importSeb {
    private final InvoicingPeriod period;
    @Inject SebImports imports;

    public InvoicingPeriod_importSeb(InvoicingPeriod period) { this.period = period; }

    @MemberSupport public boolean hideAct() {
        return !"DSP".equalsIgnoreCase(period.getClient().getName());
    }

    @MemberSupport public SebImportView act() {
        if (hideAct()) throw new IllegalArgumentException("Select a DSP invoicing period");
        return imports.open(period.scope());
    }
}
