package com.danhaywood.timesheetapp;

import jakarta.inject.Inject;
import org.apache.causeway.applib.annotation.Action;
import org.apache.causeway.applib.annotation.MemberSupport;

@Action
public class InvoicingPeriod_importAndi {
    private final InvoicingPeriod period;
    @Inject AndiImports imports;

    public InvoicingPeriod_importAndi(InvoicingPeriod period) { this.period = period; }

    @MemberSupport public boolean hideAct() {
        return !"ECP".equalsIgnoreCase(period.getClient().getName());
    }

    @MemberSupport public AndiImportView act() {
        if (hideAct()) throw new IllegalArgumentException("Select an ECP invoicing period");
        return imports.open(period.scope());
    }
}
