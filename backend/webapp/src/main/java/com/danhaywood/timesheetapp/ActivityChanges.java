package com.danhaywood.timesheetapp;

import java.time.LocalDate;
import java.util.*;
import jakarta.persistence.*;
import tools.jackson.core.StreamReadFeature;
import tools.jackson.databind.*;
import tools.jackson.databind.json.JsonMapper;
import static com.danhaywood.timesheetapp.WeeklyEditor.JSON;
import static jakarta.persistence.LockModeType.*;

/** Mobile-only envelope. Never route a browser Save through the replication rules. */
final class ActivityChanges {
    record Request(String datasetId, String restoreId, String ownerId, String activityId,
                   Map<String,String> generations, DayEdits.Command edit) {}
    record Receipt(String datasetId, String restoreId, String ownerId, String activityId,
                   String operation, String kind, String status, long revision, WeekView.Day current) {}
    private static final JsonMapper STRICT = JsonMapper.builder()
            .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
            .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .disable(MapperFeature.ALLOW_COERCION_OF_SCALARS)
            .disable(DeserializationFeature.ACCEPT_FLOAT_AS_INT).build();

    static String execute(EntityManagerFactory factory, String principal, String input) {
        var tree = STRICT.readTree(input);
        var request = STRICT.treeToValue(tree, Request.class);
        var edit = request.edit();
        require(UUID.fromString(edit.operation()).toString().equals(edit.operation()));
        require(UUID.fromString(request.activityId()).toString().equals(request.activityId()));
        LocalDate.parse(edit.base().date());
        for (int attempt = 0; ; attempt++) {
            try {
                return factory.callInTransaction(em -> apply(em, principal, request, tree));
            } catch (PersistenceException race) {
                if (attempt > 0) throw race;
            }
        }
    }

    private static void require(boolean valid) {
        if (!valid) throw new IllegalArgumentException("Invalid activity command");
    }

    private static String apply(EntityManager em, String principal, Request r, JsonNode tree) {
        var scope = ActivityFeed.scope(em, principal);
        var cmd = r.edit();
        if (!scope.writable() || !scope.owner().equals(r.ownerId()) || !scope.owner().equals(cmd.owner())
                || !scope.dataset().equals(r.datasetId()) || !scope.restore().equals(r.restoreId()))
            throw new SecurityException("Activity access changed");
        var old = em.createNativeQuery("""
                SELECT command_body,result_body FROM activity_receipt
                WHERE dataset_id=? AND owner_id=? AND operation_id=?""")
                .setParameter(1,r.datasetId()).setParameter(2,r.ownerId()).setParameter(3,cmd.operation()).getResultList();
        if (!old.isEmpty()) {
            var prior = (Object[])old.getFirst();
            require(JSON.readTree((String)prior[0]).equals(tree));
            return (String)prior[1];
        }

        var date = LocalDate.parse(cmd.base().date());
        var owner = em.find(TimesheetOwner.class, scope.key(), PESSIMISTIC_WRITE);
        var day = em.createQuery("select d from WorkingDay d where d.owner=:o and d.date=:d", WorkingDay.class)
                .setParameter("o",owner).setParameter("d",date).setLockMode(PESSIMISTIC_WRITE)
                .getResultStream().findFirst().orElse(null);
        var current = WeekView.Day.of(date, day);
        String status;
        try {
            if (cmd.base().revision() > current.revision() || cmd.base().persisted() && day == null)
                throw new DayEdits.Conflict("Day changed");
            validate(em,r);
            if (day == null) day = new WorkingDay(owner,date);
            DayEdits.change(em,day,cmd,UUID.fromString(r.activityId()));
            if (!current.persisted()) em.persist(day);
            em.flush();
            current = WeekView.Day.of(date,day);
            status = "accepted";
        } catch (DayEdits.Conflict conflict) {
            status = "conflict";
        } catch (IllegalArgumentException invalid) {
            status = "invalid";
        }
        var result = JSON.writeValueAsString(new Receipt(r.datasetId(),r.restoreId(),r.ownerId(),
                r.activityId(),cmd.operation(),cmd.kind(),status,current.revision(),current));
        em.createNativeQuery("INSERT INTO activity_receipt VALUES (?,?,?,?,?)")
                .setParameter(1,r.datasetId()).setParameter(2,r.ownerId()).setParameter(3,cmd.operation())
                .setParameter(4,tree.toString()).setParameter(5,result).executeUpdate();
        return result;
    }

    private static void validate(EntityManager em, Request request) {
        var cmd = request.edit();
        boolean create = "create".equals(cmd.kind());
        boolean correct = "correct".equals(cmd.kind());
        boolean boundary = "boundary".equals(cmd.kind());
        require(create || correct || boundary || "delete".equals(cmd.kind()));
        require(create ? cmd.activity() == null && cmd.target() == null : request.activityId().equals(cmd.activity()));
        require(cmd.base().revision() >= 0 && cmd.base().entries() != null && cmd.project() != null);
        require(cmd.base().entries().stream().map(WeekView.Entry::id).distinct().count() == cmd.base().entries().size());
        require(boundary == (cmd.right() != null) && boundary == (cmd.boundary() != null));
        require(cmd.transfer() == null || correct && cmd.target() != null);
        require((create || correct) == (cmd.patch() != null));
        require(request.generations() != null && cmd.ticketVersions() != null);
        if (!create) {
            require(cmd.base().persisted());
            var ids = new HashMap<String,String>();
            ids.put(cmd.activity(),cmd.project().id());
            String other = boundary ? cmd.right() : cmd.transfer() == null ? null : cmd.transfer().destination();
            if (other != null) {
                require(!other.equals(cmd.activity()));
                ids.put(other,cmd.target() == null ? cmd.project().id() : cmd.target().id());
            }
            for (var expected : ids.entrySet()) {
                require(cmd.base().entries().stream().anyMatch(entry -> expected.getKey().equals(entry.id())
                        && expected.getValue().equals(entry.project())));
            }
        }
        if (create && (!em.createNativeQuery("SELECT ID FROM ACTIVITY WHERE UUID=?")
                .setParameter(1,request.activityId()).getResultList().isEmpty()
                || !em.createNativeQuery("SELECT pos FROM activity_day WHERE removed=?")
                .setParameter(1,request.activityId()).getResultList().isEmpty()))
            throw new DayEdits.Conflict("Activity unavailable");

        var projects = new HashSet<String>();
        var tickets = new HashSet<String>();
        projects.add(cmd.project().id());
        if (cmd.target() != null) projects.add(cmd.target().id());
        for (var entry : cmd.base().entries()) {
            if (entry.id().equals(cmd.activity()) || entry.id().equals(cmd.right())
                    || cmd.transfer() != null && entry.id().equals(cmd.transfer().destination())) {
                projects.add(entry.project());
                tickets.addAll(entry.ticketNumbers());
            }
        }
        var patch = cmd.patch();
        if (patch != null) {
            require(patch.isObject() && Set.of("notes","start","seconds","ticketNumbers").containsAll(patch.propertyNames()));
            require(!patch.has("notes") || patch.get("notes").isNull() || patch.get("notes").isString());
            if (patch.has("ticketNumbers")) {
                require(patch.get("ticketNumbers").isArray());
                for (var value : patch.get("ticketNumbers")) {
                    require(value.isString() && BusinessKeys.number(value.asString()).equals(value.asString()));
                    tickets.add(value.asString());
                }
            }
        }
        for (var code : projects) {
            var rows = em.createQuery("select p from Project p where p.code=:code",Project.class)
                    .setParameter("code",code).setLockMode(PESSIMISTIC_READ).getResultList();
            if (rows.isEmpty() || !rows.getFirst().getUuid().equals(request.generations().get("P/"+code)))
                throw new DayEdits.Conflict("Project replaced");
        }
        for (var number : tickets) {
            var rows = em.createQuery("select t from Ticket t where t.number=:number",Ticket.class)
                    .setParameter("number",number).setLockMode(PESSIMISTIC_READ).getResultList();
            if (rows.isEmpty() || !rows.getFirst().getUuid().equals(request.generations().get("T/"+number))
                    || !Objects.equals(rows.getFirst().version(),cmd.ticketVersions().get(number)))
                throw new DayEdits.Conflict("Ticket replaced");
        }
    }
}
