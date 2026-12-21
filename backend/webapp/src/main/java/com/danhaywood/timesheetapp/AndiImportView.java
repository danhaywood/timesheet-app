package com.danhaywood.timesheetapp;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

import jakarta.inject.Named;
import org.apache.causeway.applib.ViewModel;
import org.apache.causeway.applib.annotation.*;

@Named("timesheet.AndiImportView")
@DomainObject(nature = Nature.VIEW_MODEL, editing = Editing.DISABLED)
@DomainObjectLayout(cssClassFa = "fa-paste")
public class AndiImportView implements ViewModel {
    private final String id;
    private final AndiImports imports;

    public AndiImportView(String id, AndiImports imports) {
        this.id = id;
        this.imports = imports;
    }

    @Override public String viewModelMemento() { return id; }

    public String title() { return "Import Andi's ECP Timesheet"; }

    public InvoicingPeriod getInvoicingPeriod() { return imports.invoicingPeriod(id); }

    // Wicket renders an empty multiline property as a small "none" badge.
    // Keep the paste target visible without pre-filling the inline editor.
    @PropertyLayout(multiLine = 8, named = "Spreadsheet cells")
    public String getSpreadsheetCells() {
        var state = imports.lookup(id);
        if (state == null) return null;
        return state.review() == null
                ? "Click here to paste Excel columns A–P or A–D, with or without the header. Columns after P are ignored."
                : state.review().source();
    }

    public String disablePreview() {
        return imports.lookup(id) == null ? "Reopen Import Andi from an ECP invoicing period." : null;
    }

    @Action
    @ActionLayout(promptStyle = PromptStyle.INLINE_AS_IF_EDIT)
    public AndiImportView preview(
            @Parameter(maxLength = SpreadsheetCells.MAX_CHARS)
            @ParameterLayout(multiLine = 8, named = "Spreadsheet cells",
                    describedAs = "Paste Andi’s intervals from Excel, columns A–P or A–D, with or without the header. Columns after P are ignored.")
            String cells) {
        return imports.preview(id, cells);
    }

    public String default0Preview() {
        var review = review();
        return review == null ? null : review.source();
    }

    @Action
    @ActionLayout(promptStyle = PromptStyle.DIALOG_MODAL)
    public AndiImportView resolveConflict(String date,
            @ParameterLayout(describedAs = "Replace removes unmatched timed, unticketed BA-CM (MAINT) entries. Append adds missing times. Skip keeps the day unchanged.")
            ImportSession.Resolution resolution) {
        return imports.resolve(id, LocalDate.parse(date), resolution);
    }

    public List<String> choices0ResolveConflict() {
        var review = review();
        return review == null ? List.of() : review.conflicts().stream().map(day -> day.date().toString()).toList();
    }

    public String default0ResolveConflict() {
        var review = review();
        if (review == null) return null;
        return review.unresolved().stream().findFirst().or(() -> review.conflicts().stream().findFirst())
                .map(day -> day.date().toString()).orElse(null);
    }

    public List<ImportSession.Resolution> choices1ResolveConflict(String date) {
        var review = review();
        if (review == null) return List.of();
        return review.conflicts().stream().filter(day -> day.date().toString().equals(date))
                .findFirst().map(AndiImport.Day::choices).orElse(List.of());
    }

    public boolean hideResolveConflict() { return choices0ResolveConflict().isEmpty(); }

    @Action
    public AndiImportView confirm() { return imports.confirm(id); }

    public String disableConfirm() {
        var review = review();
        return review == null ? "Paste spreadsheet cells and choose OK to review them first." : review.blockedReason();
    }

    @Action
    public AndiImportView cancel() { return imports.cancel(id); }

    public boolean hideCancel() { return review() == null; }

    private AndiImport.Review review() {
        var state = imports.lookup(id);
        return state == null ? null : state.review();
    }

    @PropertyLayout(multiLine = 5)
    public String getSummary() {
        var state = imports.lookup(id);
        if (state == null) return "This review expired or was replaced. Reopen Import Andi from the period.";
        if (state.message() != null) return state.message();
        var review = state.review();
        if (review == null) return "Paste Date (YYYY-MM-DD), From, To and Duration (HH:mm). Include through column P for Activity notes.\n"
                + "Choose OK to review. Dates outside this period will be listed separately and ignored.";
        var plan = review.preview();
        var sheet = plan.sheet();
        var additions = review.additions();
        var reason = review.blockedReason();
        return (reason == null ? "" : "Confirm disabled. " + reason + "\n")
                + sheet.rows().size() + " intervals on " + plan.days().size() + " dates · "
                + AndiSheet.totals(sheet.rows()) + "\n"
                + additions.size() + " to add · " + AndiSheet.total(additions.stream().mapToInt(AndiSheet.Row::minutes).sum())
                + " · " + review.removals().size() + " to remove\n" + review.counts() + "\n"
                + String.join("\n", sheet.errors());
    }

    @PropertyLayout(multiLine = 4)
    public String getWarnings() {
        var review = review();
        return review == null ? null : String.join("\n", review.preview().sheet().warnings());
    }

    public boolean hideWarnings() { return Objects.toString(getWarnings(), "").isEmpty(); }

    @PropertyLayout(multiLine = 4, named = "Ignored outside period")
    public String getIgnoredRows() {
        var review = review();
        if (review == null) return null;
        var ignored = review.preview().sheet().ignored();
        return ignored.size() + " ignored\n" + ignored.stream().map(r -> "Line " + r.line() + " · " + r.date())
                .collect(Collectors.joining("\n"));
    }

    public boolean hideIgnoredRows() {
        var review = review();
        return review == null || review.preview().sheet().ignored().isEmpty();
    }

    @PropertyLayout(multiLine = 4)
    public String getConflicts() {
        var review = review();
        if (review == null) return null;
        var text = new StringBuilder();
        for (var day : review.conflicts()) {
            var decision = review.decisions().get(day.date());
            text.append(day.date()).append(" · ");
            if (decision == null) text.append("Choose ").append(day.choices());
            else text.append(decision);
            if (!day.choices().contains(ImportSession.Resolution.REPLACE))
                text.append(" · overlaps protected work");
            else {
                text.append(" · Replace removes ").append(day.extra().size()).append(" and adds ").append(day.missing().size());
                if (day.choices().contains(ImportSession.Resolution.APPEND))
                    text.append(" · Append adds ").append(day.missing().size());
                else text.append(" · Append would overlap existing work");
            }
            text.append('\n');
        }
        return text.toString();
    }

    public boolean hideConflicts() { return hideResolveConflict(); }

    @PropertyLayout(multiLine = 12)
    public String getProposedActivities() {
        var review = review();
        if (review == null) return null;
        var text = new StringBuilder();
        var additions = review.additions();
        for (var day : review.preview().days()) {
            text.append(day.date()).append(" · ").append(AndiSheet.totals(day.rows())).append('\n');
            for (var row : day.rows()) {
                text.append("Line ").append(row.line()).append(" · ").append(row.start()).append("–").append(row.originalEnd());
                if (!row.originalEnd().equals(row.end())) text.append(" → ").append(row.end());
                text.append(" · ").append(row.minutes()).append(" min · ");
                var match = day.existing().stream().filter(a -> a.matches(row)).findFirst();
                if (review.decisions().get(day.date()) == ImportSession.Resolution.SKIP) text.append("Skip");
                else if (match.isPresent()) {
                    text.append("Match");
                    if (!Objects.equals(match.get().notes(), row.notes())) text.append(" · keeping different recorded notes");
                } else text.append(additions.contains(row) ? "Add" : "Pending");
                text.append(" · ").append(Objects.toString(row.notes(), "")).append('\n');
            }
            text.append('\n');
        }
        return text.toString();
    }

    public boolean hideProposedActivities() { return review() == null; }

    @PropertyLayout(multiLine = 12, named = "Andi’s existing work")
    public String getExistingWork() {
        var review = review();
        if (review == null) return null;
        var text = new StringBuilder();
        for (var day : review.preview().days()) {
            var extra = day.extra();
            for (var a : day.existing()) {
                text.append(day.date()).append(" · ");
                if (!a.eligible()) text.append("Protected");
                else if (!extra.contains(a)) text.append("Match");
                else if (!review.decisions().containsKey(day.date())) text.append("Remove if replaced");
                else text.append(review.decisions().get(day.date()) == ImportSession.Resolution.REPLACE ? "Remove" : "Keep");
                text.append(" · ").append(a.project()).append(" ").append(a.tickets()).append(" · ");
                if (a.start() == null) text.append("Unscheduled · ").append(a.seconds() / 60).append(" min");
                else text.append(a.start()).append("–").append(a.start().plusSeconds(a.seconds()));
                text.append(" · ").append(Objects.toString(a.notes(), "")).append('\n');
            }
        }
        return text.isEmpty() ? "No recorded work on these dates." : text.toString();
    }

    public boolean hideExistingWork() { return review() == null; }
}
