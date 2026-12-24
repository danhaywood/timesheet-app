package com.danhaywood.timesheetapp;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.*;

import jakarta.persistence.*;
import com.fasterxml.jackson.annotation.JsonInclude;
import static com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;

import static com.danhaywood.timesheetapp.WeeklyEditor.JSON;

/** A command owns its transaction so a failed flush can be retried with a fresh persistence context. */
@Service
public class DayEdits {
    private final EntityManagerFactory factory;

    public DayEdits(EntityManagerFactory factory) { this.factory = factory; }

    record Transfer(String ticketNumber, String destination) {}

    record Command(String operation, String owner, String kind, WeekView.Day base,
                   WeekView.Palette project, String activity, String right, Integer boundary,
                   JsonNode patch, @JsonInclude(NON_NULL) WeekView.Palette target,
                   @JsonInclude(NON_NULL) Transfer transfer, @JsonInclude(NON_NULL) Map<String, Long> ticketVersions) {
        Command(String operation, String owner, String kind, WeekView.Day base, WeekView.Palette project,
                String activity, String right, Integer boundary, JsonNode patch) {
            this(operation, owner, kind, base, project, activity, right, boundary, patch, null, null, null);
        }
    }

    record Result(String status, String operation, long revision, String message,
                  Command attempted, WeekView.Day current) {}

    String execute(Command cmd) {
        String key = cmd.owner() + "/" + UUID.fromString(cmd.operation());
        String request = JSON.writeValueAsString(cmd);
        for (int attempt = 0; ; attempt++) {
            try (var em = factory.createEntityManager()) {
                em.setFlushMode(FlushModeType.COMMIT);
                return transact(em, () -> apply(em, key, request, cmd));
            } catch (PersistenceException race) {
                if (attempt >= 1) throw race;
            } catch (IllegalArgumentException invalid) {
                return JSON.writeValueAsString(new Result("invalid", cmd.operation(), -1,
                        invalid.getMessage(), null, null));
            }
        }
    }

    private static String transact(EntityManager em, java.util.function.Supplier<String> work) {
        var tx = em.getTransaction();
        tx.begin();
        try {
            var response = work.get();
            tx.commit();
            return response;
        } finally {
            if (tx.isActive()) tx.rollback();
        }
    }

    private String apply(EntityManager em, String key, String request, Command cmd) {
        // Serialize competing first rows for the same owner, including simultaneous retries.
        var owner = em.createQuery("select o from TimesheetOwner o where o.uuid=:id", TimesheetOwner.class)
                .setParameter("id", cmd.owner()).setLockMode(LockModeType.PESSIMISTIC_WRITE).getSingleResult();
        var receipt = em.find(EditorReceipt.class, key);
        if (receipt != null) return receipt.replay(request);
        var date = LocalDate.parse(cmd.base().date());
        var day = em.createQuery("select d from WorkingDay d where d.owner=:owner and d.date=:date", WorkingDay.class)
                .setParameter("owner", owner).setParameter("date", date).setLockMode(LockModeType.PESSIMISTIC_WRITE)
                .getResultStream().findFirst().orElse(null);
        var current = WeekView.Day.of(date, day);
        String response;
        try {
            if (cmd.base().revision() > current.revision()
                    || (cmd.base().persisted() && !current.persisted()))
                throw new Conflict("Day changed");
            if (!owner.isActive()) throw new IllegalArgumentException("Owner is inactive");
            if (day == null) day = new WorkingDay(owner, date);
            change(em, day, cmd, null);
            if (!current.persisted()) em.persist(day);
            em.flush();
            response = JSON.writeValueAsString(new Result("accepted", cmd.operation(), day.version(),
                    null, null, null));
        } catch (Conflict conflict) {
            // All conflict checks precede mutation.
            response = JSON.writeValueAsString(new Result("conflict", cmd.operation(), current.revision(),
                    conflict.getMessage(), cmd, current));
        }
        em.persist(new EditorReceipt(key, request, response));
        return response;
    }

    static class Conflict extends RuntimeException {
        Conflict(String message) { super(message); }
    }

    private static Activity unchanged(WorkingDay day, Command cmd, String id) {
        var row = day.getActivities().stream().filter(a -> a.getUuid().equals(id)).findFirst()
                .orElseThrow(() -> new Conflict("Activity was removed"));
        // Compare the server's identities, versions, fields and membership, even for stale days.
        var snapshot = new WeekView.Entry(row);
        if (cmd.base().entries().stream().noneMatch(snapshot::sameInputs))
            throw new Conflict("Activity or tickets changed");
        return row;
    }

    private static Project checkedProject(EntityManager em, WeekView.Palette base) {
        var project = em.createQuery("select p from Project p where p.code=:id", Project.class)
                .setParameter("id", base.id()).setLockMode(LockModeType.PESSIMISTIC_READ)
                .getResultStream().findFirst().orElseThrow(() -> new Conflict("Project was removed"));
        em.lock(project.getClient(), LockModeType.PESSIMISTIC_READ);
        if (!new WeekView.Palette(project).equals(base)) throw new Conflict("Project changed");
        return project;
    }

    private static void checkTickets(EntityManager em, Command cmd, Activity activity) {
        if (cmd.ticketVersions() == null) {
            if (cmd.target() != null) throw new IllegalArgumentException("Supply ticket revisions");
            return; // Original commands predate catalogue dependencies.
        }
        for (var number : activity.numbers()) {
            var ticket = em.createQuery("select t from Ticket t where t.number=:number", Ticket.class)
                    .setParameter("number", number).setLockMode(LockModeType.PESSIMISTIC_READ).getSingleResult();
            if (!Objects.equals(cmd.ticketVersions().get(number), ticket.version()))
                throw new Conflict("Ticket changed");
        }
    }

    static void change(EntityManager em, WorkingDay day, Command cmd, UUID replicated) {
        var activity = "create".equals(cmd.kind()) ? null : unchanged(day, cmd, cmd.activity());
        var project = checkedProject(em, cmd.project());
        if (activity != null) {
            if (!activity.getProject().getUuid().equals(project.getUuid())) throw new Conflict("Project changed");
            checkTickets(em, cmd, activity);
        }
        if (cmd.target() != null && !"correct".equals(cmd.kind()) && !"boundary".equals(cmd.kind()))
            throw new IllegalArgumentException("Unexpected target project");
        var target = cmd.target() == null ? project : checkedProject(em, cmd.target());
        if (cmd.transfer() != null) {
            if (!"correct".equals(cmd.kind()) || cmd.target() == null || cmd.patch() == null
                    || !cmd.patch().isObject() || !cmd.patch().isEmpty())
                throw new IllegalArgumentException("Move a link separately");
            var destination = unchanged(day, cmd, cmd.transfer().destination());
            checkTickets(em, cmd, destination);
            if (!destination.getProject().getUuid().equals(target.getUuid()) || !target.isActive())
                throw new Conflict("Destination project changed");
            activity.moveTicket(cmd.transfer().ticketNumber(), destination);
            return;
        }
        switch (cmd.kind()) {
            case "delete" -> activity.remove();
            case "boundary" -> {
                var right = unchanged(day, cmd, cmd.right());
                checkTickets(em, cmd, right);
                if (cmd.target() != null && !right.getProject().getUuid().equals(target.getUuid()))
                    throw new Conflict("Adjacent project changed");
                if (activity.getStartTime() == null || right.getStartTime() == null
                        || activity.endSecond() != right.getStartTime().toSecondOfDay())
                    throw new Conflict("Activities are no longer adjacent");
                day.adjustBoundary(activity, time(cmd.boundary()), replicated != null);
            }
            case "create", "correct" -> save(em, day, activity, target, cmd, replicated);
            default -> throw new IllegalArgumentException("Unknown command");
        }
    }

    private static LocalTime time(int seconds) {
        if (seconds < 0 || seconds >= 86400) throw new IllegalArgumentException("Invalid time");
        return LocalTime.ofSecondOfDay(seconds);
    }

    private static void save(EntityManager em, WorkingDay day, Activity activity, Project project, Command cmd, UUID replicated) {
        var patch = cmd.patch();
        var start = activity == null ? null : activity.getStartTime();
        if (patch == null || !patch.isObject()) throw new IllegalArgumentException("Supply an activity");
        if (patch.has("origin")) throw new IllegalArgumentException("Origin is immutable");
        if (patch.has("seconds") && (!patch.get("seconds").isIntegralNumber() || !patch.get("seconds").canConvertToLong())
                || patch.has("start") && !patch.get("start").isNull()
                    && (!patch.get("start").isIntegralNumber() || !patch.get("start").canConvertToInt()))
            throw new IllegalArgumentException("Use whole seconds");
        if (patch.has("start")) start = patch.get("start").isNull() ? null : time(patch.get("start").intValue());
        long seconds = patch.has("seconds") ? patch.get("seconds").longValue()
                : activity == null ? 0 : activity.durationSeconds();
        var notes = activity == null ? null : activity.getNotes();
        if (patch.has("notes")) notes = patch.get("notes").asString(null);
        if (notes != null && notes.length() > 2000) throw new IllegalArgumentException("Notes exceed 2000 characters");
        if (cmd.target() != null && !project.isActive()) throw new IllegalArgumentException("Choose an active project");
        if (patch.has("tickets") || patch.has("links")) throw new IllegalArgumentException("Unsupported membership");
        if (activity != null && !patch.has("ticketNumbers") && !activity.numbers().isEmpty()
                && !activity.getProject().getClient().equals(project.getClient()))
            throw new IllegalArgumentException("Remove incompatible tickets before changing client");
        var tickets = patch.has("ticketNumbers") ? resolveTickets(em, project.getClient(), patch.get("ticketNumbers"), cmd.ticketVersions()) : null;
        try {
            if (replicated != null && activity == null) {
                if (!project.isActive()) throw new IllegalArgumentException("Choose an active project");
                activity = day.replicate(project, seconds, start, notes, replicated, Activity.Origin.ANDROID);
            } else if (replicated != null) day.replicateCorrection(activity, seconds, start, notes);
            else if (activity == null) activity = day.addEntry(project, seconds, start, notes);
            else day.correct(activity, seconds, start, notes);
        } catch (IllegalArgumentException invalid) {
            if (day.version() != cmd.base().revision() || !cmd.base().persisted() && !day.getActivities().isEmpty())
                throw new Conflict(invalid.getMessage());
            throw invalid;
        }
        if (cmd.target() != null) activity.reassign(project);
        if (tickets != null) {
            for (var ticket : tickets) if (!em.contains(ticket)) em.persist(ticket);
            activity.replaceTickets(tickets);
        }
    }

    private static List<Ticket> resolveTickets(EntityManager em, Client client, JsonNode requested, Map<String, Long> versions) {
        if (!requested.isArray()) throw new IllegalArgumentException("Supply a list of tickets");
        var result = new ArrayList<Ticket>();
        var seen = new HashSet<String>();
        for (var input : requested) {
            if (!input.isString()) throw new IllegalArgumentException("Supply ticket numbers");
            String number = BusinessKeys.number(input.asString());
            if (!seen.add(number)) throw new IllegalArgumentException("Duplicate ticket");
            var existing = em.createQuery("select t from Ticket t where t.number=:number", Ticket.class)
                    .setParameter("number", number).setLockMode(LockModeType.PESSIMISTIC_READ)
                    .getResultStream().findFirst().orElse(null);
            if (existing != null && !existing.getClient().equals(client)) throw new Conflict("Ticket unavailable");
            if (versions != null && versions.containsKey(number)
                    && (existing == null || !Objects.equals(versions.get(number), existing.version())))
                throw new Conflict("Ticket changed");
            result.add(existing == null ? new Ticket(client, number) : existing);
        }
        return result;
    }
}
