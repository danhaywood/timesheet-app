package com.danhaywood.timesheetapp;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.PersistenceException;
import jakarta.servlet.http.HttpServletRequest;
import org.apache.causeway.applib.services.user.UserService;

/** Session-private spreadsheet reviews shared by the two period importers. */
public abstract class ImportSession<R extends ImportSession.Review<R>, V> {
    record Access(String operator, String session) {
        Access {
            if (!"owner".equals(operator) || session == null || session.isBlank())
                throw new SecurityException("Sign in as the timesheet operator");
        }
    }

    record Revision(String id, long version) {
        Revision(RecordBase record) { this(record.getUuid(), record.version()); }
    }

    public enum Resolution { REPLACE, APPEND, SKIP }

    interface Review<R> {
        Instant expires();
        R resolve(LocalDate date, Resolution resolution);
        String blockedReason();
    }

    abstract V view(String id);
    abstract R plan(Access access, InvoicingPeriod.Scope period, String cells);
    abstract String save(Access access, InvoicingPeriod.Scope period, R review);

    private final String key;
    private final UserService users;
    private final HttpServletRequest request;
    @PersistenceContext private EntityManager em;

    ImportSession(UserService users, HttpServletRequest request, Class<?> type) {
        this.users = users;
        this.request = request;
        key = type.getName();
    }

    V open(InvoicingPeriod.Scope period) {
        return show(period, null, null);
    }

    private Access access() {
        return new Access(users.currentUserName().orElseThrow(SecurityException::new),
                request.getSession().getId());
    }

    // One pending import per session. Every change invalidates the previous bookmark.
    record State<R>(String id, Access access, InvoicingPeriod.Scope period, R review, String message) {}

    @SuppressWarnings("unchecked")
    State<R> lookup(String id) {
        var operator = access();
        var state = (State<R>) request.getSession().getAttribute(key);
        if (state == null || !state.id().equals(id) || !state.access().equals(operator)) return null;
        if (state.review() != null && !state.review().expires().isAfter(Instant.now())) {
            request.getSession().removeAttribute(key);
            return null;
        }
        return state;
    }

    InvoicingPeriod invoicingPeriod(String id) {
        var state = lookup(id);
        if (state == null) return null;
        return em.createQuery("select p from InvoicingPeriod p where p.client.code = :client and p.startDate = :start", InvoicingPeriod.class)
                .setParameter("client", state.period().clientCode())
                .setParameter("start", state.period().start()).getResultStream().findFirst().orElse(null);
    }

    private V show(InvoicingPeriod.Scope period, R review, String message) {
        var id = UUID.randomUUID().toString();
        request.getSession().setAttribute(key, new State<>(id, access(), period, review, message));
        return view(id);
    }

    // Wicket trims text parameters, including the last tab of an empty final cell.
    // Restore only whitespace from the matching form value, without depending on generated field IDs.
    private String pastedRange(String cells) {
        String submitted = cells.replace("\r\n", "\n");
        for (var values : request.getParameterMap().values()) {
            for (var raw : values) {
                var text = raw.replace("\r\n", "\n");
                if (text.trim().equals(submitted)) return text;
            }
        }
        return cells;
    }

    V preview(String id, String cells) {
        var state = lookup(id);
        if (state == null) return view(id);
        try {
            return show(state.period(), plan(access(), state.period(), pastedRange(cells)), null);
        } catch (IllegalArgumentException invalid) {
            return show(state.period(), null, invalid.getMessage());
        } catch (PersistenceException failure) {
            return show(state.period(), null, "Could not read the batch. Preview again.");
        }
    }

    V resolve(String id, LocalDate date, Resolution resolution) {
        var state = lookup(id);
        if (state == null || state.review() == null) return view(id);
        return show(state.period(), state.review().resolve(date, resolution), null);
    }

    V confirm(String id) {
        var state = lookup(id);
        if (state == null || state.review() == null || state.review().blockedReason() != null)
            return view(id);
        try {
            return show(state.period(), null, save(access(), state.period(), state.review()));
        } catch (IllegalArgumentException invalid) {
            return show(state.period(), null, invalid.getMessage());
        } catch (PersistenceException failure) {
            return show(state.period(), null, "Could not save the batch. Preview again to check the current dates.");
        }
    }

    V cancel(String id) {
        var state = lookup(id);
        if (state == null) return view(id);
        return show(state.period(), null, "Cancelled. No changes saved.");
    }
}
