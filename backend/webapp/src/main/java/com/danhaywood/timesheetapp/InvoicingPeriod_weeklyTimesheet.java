package com.danhaywood.timesheetapp;

import java.net.MalformedURLException;
import java.net.URL;

import jakarta.inject.Inject;
import org.apache.causeway.applib.annotation.Action;
import org.apache.causeway.applib.annotation.MemberSupport;
import org.apache.causeway.applib.annotation.SemanticsOf;

@Action(semantics = SemanticsOf.SAFE)
public class InvoicingPeriod_weeklyTimesheet {
    private final InvoicingPeriod period;
    @Inject WorkingDays days;

    public InvoicingPeriod_weeklyTimesheet(InvoicingPeriod period) { this.period = period; }

    @MemberSupport public boolean hideAct() { return !ApplicationPages.editorAvailable(); }

    @MemberSupport public URL act() throws MalformedURLException {
        var today = days.default1OpenDay();
        var date = period.scope().includes(today) ? today : period.getStartDate();
        return WeeklyEditor.editorLink().queryParam("date", date).build().toUri().toURL();
    }
}
