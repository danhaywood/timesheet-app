package com.danhaywood.timesheetapp;

import java.util.Set;

/** Resolved from the authenticated principal, never from the requested owner. */
interface WeekGrants {
    Scope forUser(String login);

    record Scope(boolean administrator, Set<String> owners, Set<String> clients,
                 Set<String> projects, Set<String> tickets) {
        static final Scope OPERATOR = new Scope(true, Set.of(), Set.of(), Set.of(), Set.of());

        boolean allows(TimesheetOwner o) { return administrator || owners.contains(o.getUuid()); }
        boolean allows(Client c) { return administrator || clients.contains(c.getUuid()); }
        boolean allows(Project p) {
            return allows(p.getClient()) && (administrator || projects.contains(p.getUuid()));
        }
        boolean allows(Ticket t) {
            return allows(t.getClient()) && (administrator || tickets.contains(t.getUuid()));
        }
    }
}
