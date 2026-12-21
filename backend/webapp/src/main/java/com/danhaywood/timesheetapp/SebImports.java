package com.danhaywood.timesheetapp;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import jakarta.inject.Named;
import jakarta.persistence.PersistenceException;
import jakarta.servlet.http.HttpServletRequest;
import org.apache.causeway.applib.annotation.Action;
import org.apache.causeway.applib.annotation.ActionLayout;
import org.apache.causeway.applib.annotation.DomainService;
import org.apache.causeway.applib.annotation.SemanticsOf;
import org.apache.causeway.applib.services.user.UserService;

@Named("timesheet.SebImports")
@DomainService
public class SebImports {
    private static final String KEY = SebImports.class.getName();
    private final UserService users;
    private final HttpServletRequest request;
    private final SebImport importer;

    public SebImports(UserService users, HttpServletRequest request, SebImport importer) {
        this.users = users;
        this.request = request;
        this.importer = importer;
    }

    @Action(semantics = SemanticsOf.SAFE)
    @ActionLayout(named = "Import Seb's DSP Timesheet")
    public SebImportView importSebTimesheet() {
        access();
        return new SebImportView("start", this);
    }

    private SebImport.Access access() {
        return new SebImport.Access(users.currentUserName().orElseThrow(SecurityException::new),
                request.getSession().getId());
    }

    // One pending import per session. Every change invalidates the previous bookmark.
    record State(String id, SebImport.Access access, SebImport.Review review, String message) {}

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

    private SebImportView show(SebImport.Review review, String message) {
        var id = UUID.randomUUID().toString();
        request.getSession().setAttribute(KEY, new State(id, access(), review, message));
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

    SebImportView preview(String cells) {
        try {
            return show(importer.preview(access(), pastedRange(cells)), null);
        } catch (IllegalArgumentException invalid) {
            return show(null, invalid.getMessage());
        } catch (PersistenceException failure) {
            return show(null, "Could not read the batch. Preview again.");
        }
    }

    SebImportView resolve(String id, LocalDate date, SebImport.Resolution resolution) {
        var state = lookup(id);
        if (state == null || state.review() == null) return new SebImportView(id, this);
        return show(state.review().resolve(date, resolution), null);
    }

    SebImportView confirm(String id) {
        var state = lookup(id);
        if (state == null || state.review() == null || state.review().blockedReason() != null)
            return new SebImportView(id, this);
        var review = state.review();
        try {
            var result = importer.confirm(access(), review, review.source());
            return show(null, "Saved " + result.added() + " activities (" + result.hours()
                    + " h). Created " + result.tickets() + " tickets. Skipped " + result.skipped() + " input rows.");
        } catch (IllegalArgumentException invalid) {
            return show(null, invalid.getMessage());
        } catch (PersistenceException failure) {
            return show(null, "Could not save the batch. Preview again to check the current dates.");
        }
    }

    SebImportView cancel(String id) {
        if (lookup(id) == null) return new SebImportView(id, this);
        return show(null, "Cancelled. No changes saved.");
    }
}
