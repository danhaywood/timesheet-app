package com.danhaywood.timesheetapp;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.TreeMap;

import jakarta.inject.Named;
import org.apache.causeway.applib.ViewModel;
import org.apache.causeway.applib.annotation.*;

@Named("timesheet.SebImportView")
@DomainObject(nature = Nature.VIEW_MODEL, editing = Editing.DISABLED)
@DomainObjectLayout(cssClassFa = "fa-paste")
public class SebImportView implements ViewModel {
    private final String id;
    private final SebImports imports;

    public SebImportView(String id, SebImports imports) {
        this.id = id;
        this.imports = imports;
    }

    @Override public String viewModelMemento() { return id; }

    public String title() { return "Import Seb's DSP Timesheet"; }

    public InvoicingPeriod getInvoicingPeriod() { return imports.invoicingPeriod(id); }

    // Wicket renders an empty multiline property as a small "none" badge.
    // Keep the paste target visible without pre-filling the inline editor.
    @PropertyLayout(multiLine = 8, named = "Spreadsheet cells")
    public String getSpreadsheetCells() {
        var state = imports.lookup(id);
        if (state == null) return null;
        return state.review() == null
                ? "Click here to paste Excel columns A–D or A–F, with or without the header."
                : state.review().source();
    }

    public String disablePreview() {
        return imports.lookup(id) == null ? "Reopen Import Seb from a DSP invoicing period." : null;
    }

    @Action
    @ActionLayout(promptStyle = PromptStyle.INLINE_AS_IF_EDIT)
    public SebImportView preview(
            @Parameter(maxLength = SpreadsheetCells.MAX_CHARS)
            @ParameterLayout(multiLine = 8, named = "Spreadsheet cells",
                    describedAs = "Paste complete DSP days from Excel, columns A–D or A–F, with or without the header.")
            String cells) {
        return imports.preview(id, cells);
    }

    public String default0Preview() {
        var review = review();
        return review == null ? null : review.source();
    }

    @Action
    @ActionLayout(promptStyle = PromptStyle.DIALOG_MODAL)
    public SebImportView resolveConflict(String date,
            @ParameterLayout(describedAs = "Replace removes Seb's DSP work that day. Append keeps it and adds every pasted row. Skip leaves it unchanged.")
            ImportSession.Resolution resolution) {
        return imports.resolve(id, LocalDate.parse(date), resolution);
    }

    public List<String> choices0ResolveConflict() {
        var review = review();
        return review == null ? List.of() : review.preview().conflicts().stream().map(LocalDate::toString).toList();
    }

    public String default0ResolveConflict() {
        var review = review();
        if (review == null) return null;
        return review.unresolved().stream().findFirst().or(() -> review.preview().conflicts().stream().findFirst())
                .map(LocalDate::toString).orElse(null);
    }

    public boolean hideResolveConflict() { return choices0ResolveConflict().isEmpty(); }

    @Action
    public SebImportView confirm() { return imports.confirm(id); }

    public String disableConfirm() {
        var review = review();
        return review == null ? "Paste spreadsheet cells and choose OK to review them first." : review.blockedReason();
    }

    @Action
    public SebImportView cancel() { return imports.cancel(id); }

    public boolean hideCancel() { return review() == null; }

    private SebImport.Review review() {
        var state = imports.lookup(id);
        return state == null ? null : state.review();
    }

    @PropertyLayout(multiLine = 5)
    public String getSummary() {
        var state = imports.lookup(id);
        if (state == null) return "This preview expired or was replaced. Reopen Import Seb from the period.";
        if (state.message() != null) return state.message();
        if (state.review() == null) return "Paste complete days and choose OK to review. Use DD/MM/YYYY and multiples of 0.50 hours.\n"
                + "Rows outside the selected dates will be listed separately and ignored.";
        var review = state.review();
        var plan = review.preview();
        var additions = review.additions();
        long matched = plan.rows().stream()
                .filter(row -> plan.days().get(row.date()).status() == SebImport.Status.MATCHED).count();
        long skipped = plan.rows().stream()
                .filter(row -> review.decisions().get(row.date()) == ImportSession.Resolution.SKIP).count();
        var reason = review.blockedReason();
        var tickets = review.plannedTickets();
        long created = tickets.values().stream().filter(item -> item.revision() == null).count();
        return (reason == null ? "" : "Confirm disabled. " + reason + "\n")
                + plan.rows().size() + (plan.rows().size() == 1 ? " valid row" : " valid rows") + " · " + SebImport.hours(plan.rows())
                + " h in period · " + additions.size() + " to add (" + SebImport.hours(additions)
                + " h) · " + matched + " already recorded · " + skipped + " skipped\n"
                + created + (created == 1 ? " new ticket" : " new tickets") + " · "
                + (tickets.size() - created) + (tickets.size() - created == 1 ? " existing ticket\n" : " existing tickets\n") + String.join("\n", plan.errors());
    }

    @PropertyLayout(multiLine = 5, named = "Ignored outside period")
    public String getIgnoredRows() {
        var review = review();
        if (review == null) return null;
        var ignored = review.preview().ignored();
        var total = ignored.stream().map(SebSheet.Ignored::hours).filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        boolean incomplete = ignored.stream().anyMatch(row -> row.hours() == null);
        var text = new StringBuilder().append(ignored.size())
                .append(ignored.size() == 1 ? " row ignored · " : " rows ignored · ")
                .append(total.toPlainString()).append(" h").append(incomplete ? " (incomplete subtotal)" : "");
        for (var row : ignored) {
            text.append('\n').append("Line ").append(row.line()).append(" · ").append(row.date())
                    .append(" · ").append(row.hours() == null ? "hours unreadable" : row.hours().toPlainString() + " h");
        }
        return text.toString();
    }

    public boolean hideIgnoredRows() {
        var review = review();
        return review == null || review.preview().ignored().isEmpty();
    }

    @PropertyLayout(multiLine = 4)
    public String getConflicts() {
        var review = review();
        if (review == null) return null;
        var totals = review.preview().totals();
        var text = new StringBuilder();
        for (var date : review.preview().conflicts()) {
            var existing = review.preview().days().get(date).existing();
            var hours = existing.stream().map(SebImport.Existing::hours)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            var pasted = totals.get(date);
            var choice = review.decisions().get(date);
            text.append(date).append(" · ").append(hours).append(" h recorded · ").append(pasted).append(" h pasted · ");
            if (choice == null) text.append("Choose Replace, Append or Skip");
            else text.append(switch (choice) {
                case REPLACE -> "Replace · remove " + existing.size()
                        + (existing.size() == 1 ? " DSP activity" : " DSP activities") + " and record " + pasted + " h";
                case APPEND -> "Append · keep existing work and add all rows for " + hours.add(pasted) + " h total";
                case SKIP -> "Skip · keep " + hours + " h unchanged";
            });
            text.append('\n');
        }
        return text.toString();
    }

    public boolean hideConflicts() { return hideResolveConflict(); }

    @PropertyLayout(multiLine = 12)
    public String getProposedActivities() {
        var review = review();
        if (review == null) return null;
        var plan = review.preview();
        var left = new StringBuilder();
        plan.totals().forEach((date, total) -> {
            var decision = review.decisions().get(date);
            left.append(date).append(" · ").append(total).append(" h · ")
                    .append(decision == null ? plan.days().get(date).status().name() : decision.name()).append('\n');
            for (var row : plan.rows()) {
                if (date.equals(row.date())) left.append("Line ").append(row.line()).append(" · ")
                        .append(row.number()).append(" · ").append(row.hours()).append(" h · ")
                        .append(row.notes()).append('\n');
            }
            left.append('\n');
        });
        return left.toString();
    }

    public boolean hideProposedActivities() { return review() == null; }

    @PropertyLayout(multiLine = 12, named = "Existing DSP work")
    public String getExistingWork() {
        var review = review();
        if (review == null) return null;
        var right = new StringBuilder();
        new TreeMap<>(review.preview().days()).forEach((date, day) -> {
            if (!day.existing().isEmpty()) {
                right.append(date).append(" · ").append(day.status()).append('\n');
                for (var a : day.existing()) right.append(a.project()).append(" · ").append(a.tickets())
                        .append(" · ").append(a.hours()).append(" h ").append(a.start())
                        .append(a.archived() ? " archived " : " ").append(a.notes()).append('\n');
                right.append('\n');
            }
        });
        return right.isEmpty() ? "No existing DSP work on these dates." : right.toString();
    }

    public boolean hideExistingWork() { return review() == null; }

    @PropertyLayout(multiLine = 6, named = "DSP tickets")
    public String getTickets() {
        var review = review();
        if (review == null) return null;
        var items = new StringBuilder();
        review.plannedTickets().forEach((number, item) -> items
                .append(item.revision() == null ? "Create " : "Reuse ").append(number).append(" · ")
                .append(item.hours()).append(" h · ").append(Objects.toString(item.summary(), "")).append('\n'));
        return items.isEmpty() ? "No tickets to apply." : items.toString();
    }

    public boolean hideTickets() { return review() == null; }
}
