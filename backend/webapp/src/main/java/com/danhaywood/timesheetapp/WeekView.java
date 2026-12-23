package com.danhaywood.timesheetapp;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

record WeekView(List<Owner> owners, String owner, List<Palette> projects, List<WorkItem> tickets, List<Day> days) {
    record Owner(String id, String name) {}
    record Palette(String id, long version, String name, String client, String clientName,
                   long clientVersion, String colour, boolean active,
                   @com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL)
                   String ticketPrefix) {
        Palette(Project p) {
            this(p.getCode(), p.version(), p.getName(), p.getClient().getCode(), p.getClient().getName(),
                    p.getClient().version(), p.getColour(), p.isActive(), p.getClient().getTicketPrefix());
        }
    }
    record WorkItem(String id, long version, String client, String number, String summary) {}
    record Entry(String id, long version, String project, Integer start, long seconds, String notes,
                 String status, List<String> ticketNumbers) {
        // Readiness is derived. The typed projection supplies a boolean, Wicket a detailed label.
        boolean sameInputs(Entry other) {
            return equals(new Entry(other.id, other.version, other.project, other.start,
                    other.seconds, other.notes, status, other.ticketNumbers));
        }

        Entry(Activity a) {
            this(a.getUuid(), a.version(), a.getProject().getCode(),
                    a.getStartTime() == null ? null : a.getStartTime().toSecondOfDay(),
                    a.durationSeconds(), a.getNotes(), a.getExportStatus(),
                    a.numbers());
        }
    }
    record Day(String date, boolean persisted, long revision, List<Entry> entries) {
        static Day of(LocalDate date, WorkingDay d) {
            return d == null ? new Day(date.toString(), false, 0, List.of())
                    : new Day(date.toString(), true, d.version(), d.getActivities().stream().map(Entry::new).toList());
        }
    }
}
