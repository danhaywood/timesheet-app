package com.danhaywood.timesheetapp;

import java.time.ZoneId;

import jakarta.inject.Named;
import org.apache.causeway.applib.ViewModel;
import org.apache.causeway.applib.annotation.*;
import org.apache.causeway.extensions.fullcalendar.applib.CalendarEventable;
import org.apache.causeway.extensions.fullcalendar.applib.value.CalendarEvent;

@Named("timesheet.PeriodWorkingDay")
@DomainObject(nature = Nature.VIEW_MODEL, editing = Editing.DISABLED)
@DomainObjectLayout(cssClassFa = "fa-calendar-day")
public class PeriodWorkingDay implements ViewModel, CalendarEventable {
    private final InvoicingPeriod period;
    private final WorkingDay day;
    private final long activityCount;
    private final ZoneId zone;

    PeriodWorkingDay(InvoicingPeriod period, WorkingDay day, long activityCount, ZoneId zone) {
        this.zone = zone;
        this.period = period;
        this.day = day;
        this.activityCount = activityCount;
    }

    public PeriodWorkingDay(String memento, InvoicingPeriods periods) {
        var row = periods.restoreWorkingDay(memento);
        zone = row.zone;
        period = row.period;
        day = row.day;
        activityCount = row.activityCount;
    }

    @Override public String viewModelMemento() { return period.getUuid() + ":" + day.getUuid(); }

    public String title() { return day.title() + " · " + period.getClient().getName(); }
    @PropertyLayout(sequence = "1")
    public WorkingDay getDay() { return day; }
    @PropertyLayout(sequence = "2")
    public long getActivityCount() { return activityCount; }

    private boolean includes(Activity activity) {
        return period.scope().includes(day.getDate())
                && period.getClient().getUuid().equals(activity.getProject().getClient().getUuid());
    }

    @Programmatic public DayReport preview() {
        return DayReport.preview(day, this::includes);
    }

    @PropertyLayout(sequence = "3")
    public String getReportingStatus() {
        var report = preview();
        if (report.overlapping().isEmpty() && report.missingAllocation().isEmpty()) return "Ready";
        return "Overlapping bookings: " + report.overlapping().size()
                + ", ticket issues: " + report.missingAllocation().size();
    }

    @Override @Programmatic public String getCalendarName() { return "Work"; }

    @Override @Programmatic public CalendarEvent toCalendarEvent() {
        var text = day.getOwner().getName() + " · " + activityCount + (activityCount == 1 ? " activity" : " activities");
        return CalendarEvent.of(day.getDate().atStartOfDay(zone), getCalendarName(), text);
    }
}
