package com.danhaywood.timesheetapp;

import java.util.*;
import jakarta.persistence.*;
import static jakarta.persistence.LockModeType.PESSIMISTIC_WRITE;
import static com.danhaywood.timesheetapp.CatalogueCommand.*;
import static com.danhaywood.timesheetapp.WeeklyEditor.JSON;

/** One transaction per submitted record, independent of the viewer's persistence context. */
final class CatalogueChanges {
    private final EntityManager em;
    private final CatalogueCommand cmd;

    private CatalogueChanges(EntityManager em, CatalogueCommand cmd) {
        this.em = em;
        this.cmd = cmd;
    }

    static String execute(EntityManagerFactory factory, String principal, String input) {
        var command = CatalogueCommand.decode(input);
        for (int attempt = 0; ; attempt++) {
            try {
                return factory.callInTransaction(em -> new CatalogueChanges(em, command).apply(principal));
            } catch (PersistenceException race) {
                if (attempt > 0) throw race;
            }
        }
    }

    record Result(String operation, String ownerId, String datasetId, String restoreId, Kind kind,
                  String key, Action action, String status, String generation, Long revision, String reason) {}

    private String result(String status, RecordBase row, String reason) {
        return JSON.writeValueAsString(new Result(cmd.operation(), cmd.ownerId(), cmd.datasetId(), cmd.restoreId(),
                cmd.kind(), cmd.key(), cmd.action(), status, row == null ? null : row.getUuid(),
                row == null ? null : row.version(), reason));
    }

    private String apply(String principal) {
        // The catalogue is small. Serialise phone deliveries before inspecting receipts, including first creates.
        var ids = (Object[]) em.createNativeQuery("SELECT dataset_id,restore_id FROM catalogue_identity WHERE singleton=1 FOR UPDATE")
                .getSingleResult();
        if (!cmd.datasetId().equals(ids[0]) || !cmd.restoreId().equals(ids[1]))
            throw new SecurityException("Dataset changed");
        if (!principal.startsWith("mobile:" + cmd.ownerId() + ":"))
            throw new SecurityException("Owner changed");
        var granted = em.createNativeQuery("""
                SELECT tailscale_login FROM TIMESHEETOWNER
                WHERE UUID=? AND ACTIVE AND catalogue_writes AND tailscale_login IS NOT NULL FOR UPDATE""")
                .setParameter(1, cmd.ownerId()).getResultList();
        if (granted.size() != 1 || !principal.equals("mobile:" + cmd.ownerId() + ":" + granted.getFirst()))
            throw new SecurityException("Catalogue access denied");

        var body = JSON.writeValueAsString(cmd);
        var prior = em.createNativeQuery("""
                SELECT command_body,result_body FROM catalogue_receipt
                WHERE dataset_id=? AND owner_id=? AND operation_id=?""")
                .setParameter(1, cmd.datasetId()).setParameter(2, cmd.ownerId()).setParameter(3, cmd.operation())
                .getResultList();
        if (!prior.isEmpty()) {
            var receipt = (Object[]) prior.getFirst();
            if (!JSON.readTree((String) receipt[0]).equals(JSON.readTree(body)))
                throw new IllegalArgumentException("Operation UUID reused");
            return (String) receipt[1];
        }
        String outcome;
        try {
            outcome = change();
        } catch (IllegalArgumentException invalid) {
            // Domain validation is performed on a detached candidate before touching managed state.
            outcome = result("REJECTED", null, "INVALID");
        }
        em.createNativeQuery("""
                INSERT INTO catalogue_receipt(dataset_id,owner_id,operation_id,command_body,result_body)
                VALUES (?,?,?,?,?)""").setParameter(1, cmd.datasetId()).setParameter(2, cmd.ownerId())
                .setParameter(3, cmd.operation()).setParameter(4, body).setParameter(5, outcome).executeUpdate();
        return outcome;
    }

    private <T> T find(Class<T> type, String field, String key) {
        return em.createQuery("select x from " + type.getSimpleName() + " x where x." + field + "=:key", type)
                .setParameter("key", key).setLockMode(PESSIMISTIC_WRITE).getResultStream().findFirst().orElse(null);
    }

    private String change() {
        Client parent = null;
        if (cmd.parent() != null) {
            parent = find(Client.class, "code", cmd.parent().clientCode());
            if (parent == null || !parent.getUuid().equals(cmd.parent().generation())
                    || parent.version() != cmd.parent().revision()) return result("CONFLICT", null, "PARENT");
        }
        String key = cmd.key();
        require(key.equals(cmd.kind() == Kind.TICKET ? BusinessKeys.number(key) : BusinessKeys.code(key)));
        RecordBase row = switch (cmd.kind()) {
            case CLIENT -> find(Client.class, "code", key);
            case PROJECT -> find(Project.class, "code", key);
            case TICKET -> find(Ticket.class, "number", key);
        };
        if (cmd.action() == Action.CREATE) {
            var removed = em.createNativeQuery("""
                    SELECT generation FROM catalogue_deletion WHERE kind=? AND business_key=? ORDER BY ordinal_id DESC""")
                    .setParameter(1, cmd.kind().name()).setParameter(2, key).setMaxResults(1).getResultList();
            if (row != null || !Objects.equals(cmd.generation(), removed.isEmpty() ? null : removed.getFirst()))
                return result("CONFLICT", null, "STALE");
        } else if (row == null || !row.getUuid().equals(cmd.generation()) || row.version() != cmd.revision()) {
            return result("CONFLICT", null, "STALE");
        }
        if (row instanceof Project p && !p.getClient().equals(parent)
                || row instanceof Ticket t && !t.getClient().equals(parent))
            return result("REJECTED", null, "OWNERSHIP");
        if (cmd.action() == Action.DELETE) {
            if (inUse(row)) return result("REJECTED", null, "IN_USE");
            Projects.deletion(em, cmd.kind().name(), key, row.getUuid(), parent == null ? null : parent.getCode());
            if (row instanceof Project) parent.reserve(key);
            em.remove(row);
        } else {
            row = switch (cmd.kind()) {
                case CLIENT -> client((Client) row, JSON.treeToValue(cmd.values(), ClientValues.class));
                case PROJECT -> project((Project) row, parent, JSON.treeToValue(cmd.values(), ProjectValues.class));
                case TICKET -> ticket((Ticket) row, parent, JSON.treeToValue(cmd.values(), TicketValues.class));
            };
            if (cmd.action() == Action.CREATE) em.persist(row);
        }
        em.flush();
        return result("ACCEPTED", row, null);
    }

    private boolean inUse(RecordBase row) {
        if (row instanceof Ticket)
            return em.createQuery("select a.ticketNumbers from Activity a", String.class).getResultStream()
                    .anyMatch(s -> BusinessKeys.parse(s).contains(cmd.key()));
        if (row instanceof Project)
            return exists("Activity", "project", row);
        return ((Client) row).hasReservedCodes() || exists("Project", "client", row) || exists("Ticket", "client", row)
                || exists("InvoicingPeriod", "client", row);
    }

    private boolean exists(String type, String field, RecordBase row) {
        return em.createQuery("select count(x) from " + type + " x where x." + field + "=:row", Long.class)
                .setParameter("row", row).getSingleResult() > 0;
    }

    private Client client(Client old, ClientValues v) {
        var candidate = new Client(v.name(), v.included(), v.ticketPolicy(), cmd.key()).changeTicketPrefix(v.ticketPrefix());
        var duplicate = find(Client.class, "nameKey", RecordBase.key(candidate.getName()));
        require(duplicate == null || duplicate == old);
        if (old == null) return candidate;
        return old.rename(v.name()).configure(v.included(), v.ticketPolicy()).changeTicketPrefix(v.ticketPrefix());
    }

    private Project project(Project old, Client parent, ProjectValues v) {
        require(v.palettePosition() >= 0);
        var aliases = String.join(",", v.aliases());
        var candidate = new Project(parent, v.name(), v.colour(), aliases, v.palettePosition(), cmd.key())
                .describe(v.description());
        var duplicate = find(Project.class, "nameKey", RecordBase.key(candidate.getName()));
        require(duplicate == null || duplicate == old);
        if (old == null) {
            require(em.createNativeQuery("SELECT 1 FROM retired_project_codes WHERE project_code=?")
                    .setParameter(1, cmd.key()).getResultList().isEmpty());
            old = candidate;
        } else {
            old.edit(v.name(), v.colour(), aliases).describe(v.description());
            old.position(v.palettePosition());
        }
        if (old.isActive() != v.active()) old.toggleActive();
        return old;
    }

    private Ticket ticket(Ticket old, Client parent, TicketValues v) {
        require(v.summary() == null || v.summary().length() <= 255);
        require(v.description() == null || v.description().length() <= 2000);
        return (old == null ? new Ticket(parent, cmd.key()) : old).describe(v.summary(), v.description());
    }
}
