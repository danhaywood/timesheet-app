package com.danhaywood.timesheetapp;

import java.net.URI;
import java.util.Set;

import jakarta.persistence.EntityManagerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** The Serve login comes from the trusted local proxy, never from GraphQL variables. */
@Component
final class MobileAccess {
    private final EntityManagerFactory factory;
    final String origin;

    MobileAccess(EntityManagerFactory factory, @Value("${timesheet.serve.origin:}") String origin) {
        this.factory = factory;
        this.origin = origin;
        if (!origin.isEmpty()) {
            URI uri = URI.create(origin);
            if (uri.getHost() == null || !origin.equals("https://" + uri.getHost()))
                throw new IllegalArgumentException("Set timesheet.serve.origin to the private HTTPS origin");
        }
    }

    record Grant(String principal, WeekGrants.Scope scope, boolean writable, boolean activityWritable) {}

    Grant resolve(String email) {
        if (origin.isEmpty() || !TimesheetOwner.validEmail(email)) throw denied();
        try (var em = factory.createEntityManager()) {
            // Project the grant directly so the shared entity cache cannot prolong a revoked permission.
            var owners = em.createQuery("""
                    select o.uuid, o.catalogueWrites, o.activityWrites from TimesheetOwner o
                    where o.active=true and o.tailscaleLogin=:email""", Object[].class)
                    .setParameter("email", email).getResultList();
            if (owners.size() != 1) throw denied();
            var owner = (String) owners.getFirst()[0];
            var scope = new WeekGrants.Scope(false, Set.of(owner),
                    Set.copyOf(em.createQuery("select c.uuid from Client c", String.class).getResultList()),
                    Set.copyOf(em.createQuery("select p.uuid from Project p", String.class).getResultList()),
                    Set.copyOf(em.createQuery("select t.uuid from Ticket t", String.class).getResultList()));
            return new Grant("mobile:" + owner + ":" + email, scope, Boolean.TRUE.equals(owners.getFirst()[1]), Boolean.TRUE.equals(owners.getFirst()[2]));
        }
    }

    WeekGrants.Scope recheck(String principal) {
        if (!principal.startsWith("mobile:")) throw denied();
        var grant = resolve(principal.substring(principal.lastIndexOf(':') + 1));
        if (!grant.principal().equals(principal)) throw denied();
        return grant.scope();
    }

    private static SecurityException denied() { return new SecurityException("Mobile access denied"); }
}
