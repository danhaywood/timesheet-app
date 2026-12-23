package com.danhaywood.timesheetapp;

import java.net.URI;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

import jakarta.persistence.EntityManagerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** The Serve login comes from the trusted local proxy, never from GraphQL variables. */
@Component
final class MobileAccess {
    private final EntityManagerFactory factory;
    private final Set<String> codes;
    private final boolean enabled;
    final String origin;

    MobileAccess(EntityManagerFactory factory,
                 @Value("${timesheet.mobile.enabled:false}") boolean enabled,
                 @Value("${timesheet.mobile.clients:}") String clients,
                 @Value("${timesheet.serve.origin:}") String origin) {
        this.factory = factory;
        this.enabled = enabled;
        this.origin = origin;
        if (enabled || !origin.isEmpty()) {
            URI uri = URI.create(origin);
            if (uri.getHost() == null || !origin.equals("https://" + uri.getHost()))
                throw new IllegalArgumentException("Set timesheet.serve.origin to the private HTTPS origin");
        }
        codes = parseCodes(clients);
    }

    private static Set<String> parseCodes(String clients) {
        var result = new HashSet<String>();
        try {
            if (clients.isBlank()) return Set.of();
            var list = WeeklyEditor.JSON.reader()
                    .with(tools.jackson.databind.DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
                    .readTree(clients);
            if (!list.isArray()) return Set.of();
            for (var client : list)
                if (!client.isString() || !result.add(BusinessKeys.code(client.asString()))) return Set.of();
            return Set.copyOf(result);
        } catch (IllegalArgumentException | tools.jackson.core.JacksonException invalid) {
            return Set.of();
        }
    }

    boolean enabled() { return enabled; }

    record Grant(String principal, WeekGrants.Scope scope) {}

    Grant resolve(String email) {
        if (!enabled || codes.isEmpty() || !TimesheetOwner.validEmail(email)) throw denied();
        try (var em = factory.createEntityManager()) {
            var owners = em.createQuery("select o from TimesheetOwner o where o.tailscaleLogin=:email", TimesheetOwner.class)
                    .setParameter("email", email).getResultList();
            if (owners.size() != 1 || !owners.getFirst().isActive()
                    || !email.equals(owners.getFirst().getTailscaleLogin())) throw denied();
            var owner = owners.getFirst().getUuid();
            var clients = em.createQuery("select c from Client c where c.code in :codes", Client.class)
                    .setParameter("codes", codes).getResultList();
            if (!clients.stream().map(Client::getCode).collect(Collectors.toSet()).equals(codes)) throw denied();
            var scope = new WeekGrants.Scope(false, Set.of(owner),
                    clients.stream().map(Client::getUuid).collect(Collectors.toSet()),
                    Set.copyOf(em.createQuery("select p.uuid from Project p where p.client in :clients", String.class)
                            .setParameter("clients", clients).getResultList()),
                    Set.copyOf(em.createQuery("select t.uuid from Ticket t where t.client in :clients", String.class)
                            .setParameter("clients", clients).getResultList()));
            return new Grant("mobile:" + owner + ":" + email, scope);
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
