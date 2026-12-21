package com.danhaywood.timesheetapp;

import java.util.*;
import jakarta.persistence.PersistenceException;
import jakarta.servlet.http.HttpServletRequest;
import org.apache.causeway.viewer.wicket.model.causeway.WicketApplicationInitializer;
import org.apache.causeway.viewer.wicket.viewer.integration.AuthenticatedWebSessionForCauseway;
import org.apache.wicket.markup.html.WebPage;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.form.*;
import org.apache.wicket.model.Model;
import org.apache.wicket.protocol.http.WebApplication;
import org.apache.wicket.request.http.flow.AbortWithHttpErrorCodeException;
import org.springframework.web.context.support.WebApplicationContextUtils;
import org.springframework.stereotype.Component;

public class SebImportPage extends WebPage {
    @Component
    public static class Mount implements WicketApplicationInitializer {
        @Override public void init(WebApplication app) {
            app.mountPage("/import-seb", SebImportPage.class);
        }
    }

    private static final String KEY = SebImportPage.class.getName();
    private record Pending(String token, SebImport.Review review) {}

    private final Model<String> cells = Model.of("");
    private final Model<String> message = Model.of("");
    private final Model<String> proposed = Model.of("");
    private final Model<String> existing = Model.of("");
    private final Model<String> tickets = Model.of("");
    private final Model<String> token = Model.of("");
    private String expected;
    private boolean ready;

    public SebImportPage() {
        access();
        rotate();
        var form = new Form<Void>("sheet");
        add(form);
        var paste = new TextArea<>("cells", cells) {
            @Override protected boolean shouldTrimInput() { return false; }
        };
        paste.setConvertEmptyInputStringToNull(false);
        form.add(paste, new HiddenField<>("token", token));
        form.add(new Button("preview") {
            @Override public void onSubmit() { submit("preview"); }
        });
        form.add(new Button("cancel") {
            @Override public void onSubmit() { submit("cancel"); }
        });
        form.add(new Button("confirm") {
            @Override public boolean isVisible() { return ready; }
            @Override public void onSubmit() { submit("confirm"); }
        });
        form.add(new Label("message", message), new Label("proposed", proposed),
                new Label("existing", existing), new Label("tickets", tickets));
    }

    @Override protected void onConfigure() {
        super.onConfigure();
        access();
    }

    private HttpServletRequest request() {
        return (HttpServletRequest) getRequest().getContainerRequest();
    }

    private SebImport.Access access() {
        // SimpleRealm grants its sole login (owner) access to every owner, as in EditorAccess.
        if (!AuthenticatedWebSessionForCauseway.get().isSignedIn())
            throw new AbortWithHttpErrorCodeException(401);
        return new SebImport.Access("owner", request().getSession().getId());
    }

    private void rotate() {
        expected = UUID.randomUUID().toString();
        token.setObject(expected);
    }

    private void submit(String action) {
        var operator = access();
        var importer = WebApplicationContextUtils.getRequiredWebApplicationContext(request().getServletContext())
                .getBean(SebImport.class);
        if (!"POST".equals(request().getMethod()) || !expected.equals(request().getParameter("token")))
            throw new AbortWithHttpErrorCodeException(403);
        var session = request().getSession();
        var pending = (Pending) session.getAttribute(KEY);
        boolean current = pending != null && expected.equals(pending.token());
        if (current) session.removeAttribute(KEY);
        rotate();
        ready = false;
        proposed.setObject("");
        existing.setObject("");
        tickets.setObject("");
        try {
            switch (action) {
                case "cancel" -> {
                    cells.setObject("");
                    message.setObject("Cancelled. No changes saved.");
                }
                case "preview" -> {
                    var review = importer.preview(operator, cells.getObject());
                    display(review.preview());
                    if (ready) session.setAttribute(KEY, new Pending(expected, review));
                }
                case "confirm" -> {
                    if (!current) throw new IllegalArgumentException("Preview the cells again.");
                    var result = importer.confirm(operator, pending.review(), cells.getObject());
                    cells.setObject("");
                    message.setObject("Saved " + result.added() + " activities (" + result.hours()
                            + " h). Created " + result.tickets() + " tickets. Skipped " + result.skipped() + " matching activities.");
                }
            }
        } catch (IllegalArgumentException invalid) {
            message.setObject(invalid.getMessage());
        } catch (PersistenceException failure) {
            message.setObject("Could not save or read the batch. Preview again to check the current dates.");
        }
    }

    private void display(SebImport.Preview plan) {
        var additions = plan.additions();
        ready = plan.errors().isEmpty() && !additions.isEmpty();
        long matched = plan.rows().stream()
                .filter(row -> plan.days().get(row.date()).status() == SebImport.Status.MATCHED).count();
        message.setObject(plan.rows().size() + " valid rows · " + SebImport.hours(plan.rows())
                + " h supplied · " + additions.size() + " to add (" + SebImport.hours(additions)
                + " h) · " + matched + " already recorded\n"
                + plan.newTickets() + " new tickets · " + (plan.tickets().size() - plan.newTickets()) + " existing tickets\n" + String.join("\n", plan.errors()));
        var left = new StringBuilder();
        var right = new StringBuilder();
        plan.totals().forEach((date, total) -> {
            var day = plan.days().get(date);
            left.append(date).append(" · ").append(total).append(" h · ").append(day.status()).append('\n');
            for (var row : plan.rows()) {
                if (date.equals(row.date())) left.append("Line ").append(row.line()).append(" · ")
                        .append(row.number()).append(" · ").append(row.hours()).append(" h · ")
                        .append(row.notes()).append('\n');
            }
            left.append('\n');
            if (!day.existing().isEmpty()) {
                right.append(date).append(" · ").append(day.status()).append('\n');
                for (var a : day.existing()) right.append(a.project()).append(" · ").append(a.tickets())
                        .append(" · ").append(a.hours()).append(" h ").append(a.start())
                        .append(a.archived() ? " archived " : " ").append(a.notes()).append('\n');
                right.append('\n');
            }
        });
        proposed.setObject(left.toString());
        existing.setObject(right.toString());
        var items = new StringBuilder();
        new TreeMap<>(plan.tickets()).forEach((number, item) -> items
                .append(item.revision() == null ? "Create " : "Reuse ").append(number).append(" · ")
                .append(item.hours()).append(" h · ").append(Objects.toString(item.summary(), "")).append('\n'));
        tickets.setObject(items.toString());
    }
}
