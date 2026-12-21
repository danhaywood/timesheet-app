package com.danhaywood.timesheetapp;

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

    public String getDestination() { return "Seb · DSP · TDA2"; }

    @Action
    @ActionLayout(promptStyle = PromptStyle.DIALOG_MODAL)
    public SebImportView preview(
            @Parameter(maxLength = SebSheet.MAX_CHARS)
            @ParameterLayout(multiLine = 12, named = "Spreadsheet cells",
                    describedAs = "Paste complete DSP days from Excel, columns A–D or A–F, with or without the header.")
            String cells) {
        return imports.preview(cells);
    }

    public String default0Preview() {
        var review = review();
        return review == null ? null : review.source();
    }

    @Action
    public SebImportView confirm() { return imports.confirm(id); }

    public boolean hideConfirm() {
        var review = review();
        return review == null || !review.canConfirm();
    }

    @Action
    public SebImportView cancel() { return imports.cancel(id); }

    public boolean hideCancel() { return review() == null; }

    private SebImport.Review review() {
        var state = imports.lookup(id);
        return state == null ? null : state.review();
    }

    @PropertyLayout(multiLine = 4)
    public String getSummary() {
        var state = imports.lookup(id);
        if (state == null) return "start".equals(id)
                ? "Choose Preview to paste complete DSP days. Use DD/MM/YYYY and multiples of 0.50 hours.\n"
                + "Copy Date, Work Item ID, WI Description and Hours. Include Days and Description for activity notes."
                : "This preview has expired or been replaced. Choose Preview again.";
        if (state.message() != null) return state.message();
        var plan = state.review().preview();
        var additions = plan.additions();
        long matched = plan.rows().stream()
                .filter(row -> plan.days().get(row.date()).status() == SebImport.Status.MATCHED).count();
        return plan.rows().size() + " valid rows · " + SebImport.hours(plan.rows())
                + " h supplied · " + additions.size() + " to add (" + SebImport.hours(additions)
                + " h) · " + matched + " already recorded\n"
                + plan.newTickets() + " new tickets · " + (plan.tickets().size() - plan.newTickets()) + " existing tickets\n"
                + String.join("\n", plan.errors());
    }

    @PropertyLayout(multiLine = 12)
    public String getProposedActivities() {
        var review = review();
        if (review == null) return null;
        var plan = review.preview();
        var left = new StringBuilder();
        plan.totals().forEach((date, total) -> {
            left.append(date).append(" · ").append(total).append(" h · ").append(plan.days().get(date).status()).append('\n');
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
        new TreeMap<>(review.preview().tickets()).forEach((number, item) -> items
                .append(item.revision() == null ? "Create " : "Reuse ").append(number).append(" · ")
                .append(item.hours()).append(" h · ").append(Objects.toString(item.summary(), "")).append('\n'));
        return items.toString();
    }

    public boolean hideTickets() { return review() == null; }
}
