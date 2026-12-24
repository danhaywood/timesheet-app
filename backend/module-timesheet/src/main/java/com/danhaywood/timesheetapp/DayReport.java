package com.danhaywood.timesheetapp;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/** Only selected activities contribute totals or identifiers. All activities participate in clash detection. */
public record DayReport(long bookedSeconds, long distinctSeconds, long excessSeconds,
                        Set<String> overlapping, Set<String> missingAllocation) {

    public static DayReport preview(WorkingDay day, Predicate<Activity> include) {
        List<Activity> entries = day.getActivities(); // ordered by start, duration-only last
        Set<String> clashes = new HashSet<>();
        Set<String> tickets = new HashSet<>();
        Activity furthest = null;
        long booked = 0, timed = 0, distinct = 0, end = 0;
        for (Activity entry : entries) {
            if (entry.getStartTime() != null) {
                int start = entry.getStartTime().toSecondOfDay();
                // Any other active interval already intersected the furthest-reaching one.
                if (furthest != null && start < furthest.endSecond()) {
                    clashes.add(furthest.getUuid());
                    clashes.add(entry.getUuid());
                }
                if (furthest == null || entry.endSecond() > furthest.endSecond()) furthest = entry;
            }
        }
        Set<String> visible = new HashSet<>();
        for (Activity entry : entries) {
            if (!include.test(entry)) continue;
            String id = entry.getUuid();
            if (clashes.contains(id)) visible.add(id);
            if (!"Ready".equals(entry.getExportStatus())) tickets.add(id);
            booked = Math.addExact(booked, entry.durationSeconds());
            if (entry.getStartTime() == null) continue;
            timed += entry.durationSeconds();
            long start = entry.getStartTime().toSecondOfDay();
            distinct += Math.max(0L, entry.endSecond() - Math.max(start, end));
            end = Math.max(end, entry.endSecond());
        }
        return new DayReport(booked, distinct, timed - distinct, Set.copyOf(visible), Set.copyOf(tickets));
    }

    /** Recompute in the caller's reporting transaction, never approve a stale preview. */
    public static DayReport finalise(WorkingDay day, Predicate<Activity> include) {
        var current = preview(day, include);
        if (!current.overlapping.isEmpty() || !current.missingAllocation.isEmpty())
            throw new IllegalStateException("Resolve overlapping time and outstanding ticket allocations before reporting");
        return current;
    }
}
