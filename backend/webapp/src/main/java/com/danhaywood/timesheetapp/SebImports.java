package com.danhaywood.timesheetapp;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import org.springframework.stereotype.Service;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.PersistenceException;
import jakarta.servlet.http.HttpServletRequest;
import org.apache.causeway.applib.services.user.UserService;

@Service
public class SebImports {
    private static final String KEY = SebImports.class.getName();
    private final UserService users;
    private final HttpServletRequest request;
    private final SebImport importer;
    @PersistenceContext private EntityManager em;

    public SebImports(UserService users, HttpServletRequest request, SebImport importer) {
        this.users = users;
        this.request = request;
        this.importer = importer;
    }

    SebImportView open(InvoicingPeriod.Scope period) {
        return show(period, null, null);
    }

    private SebImport.Access access() {
        return new SebImport.Access(users.currentUserName().orElseThrow(SecurityException::new),
                request.getSession().getId());
    }

    // One pending import per session. Every change invalidates the previous bookmark.
    record State(String id, SebImport.Access access, InvoicingPeriod.Scope period, SebImport.Review review, String message) {}

    State lookup(String id) {
        var operator = access();
        var state = (State) request.getSession().getAttribute(KEY);
        if (state == null || !state.id().equals(id) || !state.access().equals(operator)) return null;
        if (state.review() != null && !state.review().expires().isAfter(Instant.now())) {
            request.getSession().removeAttribute(KEY);
            return null;
        }
        return state;
    }

    InvoicingPeriod invoicingPeriod(String id) {
        var state = lookup(id);
        if (state == null) return null;
        return em.createQuery("select p from InvoicingPeriod p where p.uuid = :id", InvoicingPeriod.class)
                .setParameter("id", state.period().id()).getResultStream().findFirst().orElse(null);
    }

    private SebImportView show(InvoicingPeriod.Scope period, SebImport.Review review, String message) {
        var id = UUID.randomUUID().toString();
        request.getSession().setAttribute(KEY, new State(id, access(), period, review, message));
        return new SebImportView(id, this);
    }

    // Wicket trims text parameters, including the last tab of an empty Description.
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

    SebImportView preview(String id, String cells) {
        var state = lookup(id);
        if (state == null) return new SebImportView(id, this);
        try {
            return show(state.period(), importer.preview(access(), state.period(), pastedRange(cells)), null);
        } catch (IllegalArgumentException invalid) {
            return show(state.period(), null, invalid.getMessage());
        } catch (PersistenceException failure) {
            return show(state.period(), null, "Could not read the batch. Preview again.");
        }
    }

    SebImportView resolve(String id, LocalDate date, SebImport.Resolution resolution) {
        var state = lookup(id);
        if (state == null || state.review() == null) return new SebImportView(id, this);
        return show(state.period(), state.review().resolve(date, resolution), null);
    }

    SebImportView confirm(String id) {
        var state = lookup(id);
        if (state == null || state.review() == null || state.review().blockedReason() != null)
            return new SebImportView(id, this);
        var review = state.review();
        try {
            var result = importer.confirm(access(), state.period(), review, review.source());
            int ignored = review.preview().ignored().size();
            return show(state.period(), null, "Saved " + result.added()
                    + (result.added() == 1 ? " activity (" : " activities (") + result.hours()
                    + " h). Created " + result.tickets() + (result.tickets() == 1 ? " ticket." : " tickets.")
                    + " Skipped in period · " + result.skipped() + " · Ignored outside period · " + ignored);
        } catch (IllegalArgumentException invalid) {
            return show(state.period(), null, invalid.getMessage());
        } catch (PersistenceException failure) {
            return show(state.period(), null, "Could not save the batch. Preview again to check the current dates.");
        }
    }

    SebImportView cancel(String id) {
        var state = lookup(id);
        if (state == null) return new SebImportView(id, this);
        return show(state.period(), null, "Cancelled. No changes saved.");
    }
}
