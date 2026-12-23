package com.danhaywood.timesheetapp;

import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.stream.StreamSupport;

import jakarta.inject.Named;
import org.apache.causeway.applib.ViewModel;
import org.apache.causeway.applib.annotation.*;
import org.apache.causeway.applib.services.user.UserService;
import org.springframework.context.annotation.Profile;
import tools.jackson.databind.JsonNode;

import static com.danhaywood.timesheetapp.WeeklyEditor.JSON;

/** Test-only stand-in for the future authorised repository. */
@Profile("typed-week")
@Named("trial.Weeks")
@DomainService
public class TrialWeeks {
    static final Path CONTRACT = Path.of("../../contract");
    private final UserService users;
    private final WeeklyEditor editor;
    private volatile String permittedOwner;
    boolean precisionProbe;

    public TrialWeeks(UserService users, WeeklyEditor editor) {
        this.users = users;
        this.editor = editor;
    }

    void permit(String owner) { permittedOwner = owner; }

    static JsonNode fixture(String name) {
        return JSON.readTree(CONTRACT.resolve("src/test/resources/trial/" + name + ".json").toFile());
    }

    @Action(semantics = SemanticsOf.SAFE)
    public Week week(String owner, String monday) {
        if (users.currentUserName().filter("owner"::equals).isEmpty() || !owner.equals(permittedOwner))
            throw new SecurityException("Owner unavailable");
        for (var name : List.of("dan", "andi", "seb")) {
            var data = fixture(name);
            if (!owner.equals(data.at("/owner/id").asString())) continue;
            if (!monday.equals(data.at("/days/0/date").asString())) break;
            var allowed = switch (name) {
                case "dan" -> Set.of("DSP", "ECP", "Unused");
                case "andi" -> Set.of("ECP");
                default -> Set.of("DSP");
            };
            for (var client : data.required("clients"))
                if (!allowed.contains(client.required("name").asString()))
                    throw new SecurityException("Client unavailable");
            if (precisionProbe)
                ((tools.jackson.databind.node.ObjectNode) data.required("owner")).put("revision", 9007199254740993L);
            return new Week(data);
        }
        throw new IllegalArgumentException("Unknown fixture week");
    }

    @Action
    public Receipt correct(Correction correction) {
        if (!correction.getOwner().equals(permittedOwner)) throw new SecurityException("Owner unavailable");
        return new Receipt(editor.submit(correction.viewModelMemento()));
    }

    public List<Correction> autoComplete0Correct(String search) { return List.of(); }

    public abstract static class Row implements ViewModel {
        final JsonNode data;
        Row(JsonNode data) { this.data = data; }
        @Override public String viewModelMemento() { return data.toString(); }
        String text(String key) { return data.required(key).asString(null); }
        Integer integer(String key) {
            var value = data.required(key);
            return value.isNull() ? null : value.intValue();
        }
        <T> List<T> rows(String key, java.util.function.Function<JsonNode,T> map) {
            return StreamSupport.stream(data.required(key).spliterator(), false).map(map).toList();
        }
    }

    @Profile("typed-week")
    @Named("trial.Week")
    @DomainObject(nature = Nature.VIEW_MODEL, editing = Editing.DISABLED)
    public static class Week extends Row {
        Week(JsonNode data) { super(data); }
        public Week(String memento) { this(JSON.readTree(memento)); }
        public Owner getOwner() { return new Owner(data.required("owner")); }
        public List<ClientRow> getClients() { return rows("clients", ClientRow::new); }
        public List<ProjectRow> getProjects() { return rows("projects", ProjectRow::new); }
        public List<TicketRow> getTickets() { return rows("tickets", TicketRow::new); }
        public List<Day> getDays() { return rows("days", Day::new); }
    }

    @Profile("typed-week")
    @Named("trial.Owner")
    @DomainObject(nature = Nature.VIEW_MODEL, editing = Editing.DISABLED)
    public static class Owner extends Row {
        Owner(JsonNode data) { super(data); }
        public Owner(String memento) { this(JSON.readTree(memento)); }
        public String getId() { return text("id"); }
        public long getRevision() { return data.required("revision").longValue(); }
        public String getName() { return text("name"); }
        public boolean getActive() { return data.required("active").booleanValue(); }
        public Integer getIncrementSeconds() { return integer("incrementSeconds"); }
        public boolean getWholeMinutes() { return data.required("wholeMinutes").booleanValue(); }
    }

    @Profile("typed-week")
    @Named("trial.ClientRow")
    @DomainObject(nature = Nature.VIEW_MODEL, editing = Editing.DISABLED)
    public static class ClientRow extends Row {
        ClientRow(JsonNode data) { super(data); }
        public ClientRow(String memento) { this(JSON.readTree(memento)); }
        public String getId() { return text("id"); }
        public long getRevision() { return data.required("revision").longValue(); }
        public String getName() { return text("name"); }
        public boolean getIncluded() { return data.required("included").booleanValue(); }
        public String getTicketPolicy() { return text("ticketPolicy"); }
        @Property(optionality = Optionality.OPTIONAL)
        public String getTicketPrefix() { return text("ticketPrefix"); }
    }

    @Profile("typed-week")
    @Named("trial.ProjectRow")
    @DomainObject(nature = Nature.VIEW_MODEL, editing = Editing.DISABLED)
    public static class ProjectRow extends Row {
        ProjectRow(JsonNode data) { super(data); }
        public ProjectRow(String memento) { this(JSON.readTree(memento)); }
        public String getId() { return text("id"); }
        public long getRevision() { return data.required("revision").longValue(); }
        public String getClientId() { return text("clientId"); }
        public String getName() { return text("name"); }
        @Property(optionality = Optionality.OPTIONAL)
        public String getDescription() { return text("description"); }
        public List<Alias> getAliases() { return rows("aliases", Alias::new); }
        public String getColour() { return text("colour"); }
        public Integer getPalettePosition() { return integer("palettePosition"); }
        public boolean getActive() { return data.required("active").booleanValue(); }
    }

    @Profile("typed-week")
    @Named("trial.Alias")
    @DomainObject(nature = Nature.VIEW_MODEL, editing = Editing.DISABLED)
    public static class Alias extends Row {
        Alias(JsonNode data) { super(data); }
        public Alias(String memento) { this(JSON.readTree(memento)); }
        public String getValue() { return data.asString(); }
    }

    @Profile("typed-week")
    @Named("trial.TicketRow")
    @DomainObject(nature = Nature.VIEW_MODEL, editing = Editing.DISABLED)
    public static class TicketRow extends Row {
        TicketRow(JsonNode data) { super(data); }
        public TicketRow(String memento) { this(JSON.readTree(memento)); }
        public String getId() { return text("id"); }
        public long getRevision() { return data.required("revision").longValue(); }
        public String getClientId() { return text("clientId"); }
        public String getNumber() { return text("number"); }
        public String getSummary() { return text("summary"); }
        @Property(optionality = Optionality.OPTIONAL)
        public String getDescription() { return text("description"); }
    }

    @Profile("typed-week")
    @Named("trial.Day")
    @DomainObject(nature = Nature.VIEW_MODEL, editing = Editing.DISABLED)
    public static class Day extends Row {
        Day(JsonNode data) { super(data); }
        public Day(String memento) { this(JSON.readTree(memento)); }
        public String getDate() { return text("date"); }
        @Property(optionality = Optionality.OPTIONAL)
        public String getId() { return text("id"); }
        public long getRevision() { return data.required("revision").longValue(); }
        public List<Booking> getActivities() { return rows("activities", Booking::new); }
    }

    @Profile("typed-week")
    @Named("trial.Booking")
    @DomainObject(nature = Nature.VIEW_MODEL, editing = Editing.DISABLED)
    public static class Booking extends Row {
        Booking(JsonNode data) { super(data); }
        public Booking(String memento) { this(JSON.readTree(memento)); }
        public String getId() { return text("id"); }
        public long getRevision() { return data.required("revision").longValue(); }
        public String getProjectId() { return text("projectId"); }
        @Property(optionality = Optionality.OPTIONAL)
        public Integer getStartSecond() { return integer("startSecond"); }
        public Integer getDurationSeconds() { return integer("durationSeconds"); }
        @Property(optionality = Optionality.OPTIONAL)
        public String getNotes() { return text("notes"); }
        public boolean getReady() { return data.required("ready").booleanValue(); }
        public List<Link> getLinks() { return rows("links", Link::new); }
    }

    @Profile("typed-week")
    @Named("trial.Link")
    @DomainObject(nature = Nature.VIEW_MODEL, editing = Editing.DISABLED)
    public static class Link extends Row {
        Link(JsonNode data) { super(data); }
        public Link(String memento) { this(JSON.readTree(memento)); }
        public String getId() { return text("id"); }
        public long getRevision() { return data.required("revision").longValue(); }
        public String getTicketId() { return text("ticketId"); }
        @Property(optionality = Optionality.OPTIONAL)
        public Integer getAllocatedSeconds() { return integer("allocatedSeconds"); }
    }

    @Profile("typed-week")
    @Named("trial.Correction")
    @DomainObject(nature = Nature.VIEW_MODEL, editing = Editing.DISABLED)
    public static class Correction extends Row {
        Correction(JsonNode data) { super(data); }
        public Correction(String memento) { this(JSON.readTree(memento)); }
        public String getOwner() { return text("owner"); }
        public String getOperation() { return text("operation"); }
    }

    @Profile("typed-week")
    @Named("trial.Receipt")
    @DomainObject(nature = Nature.VIEW_MODEL, editing = Editing.DISABLED)
    public static class Receipt extends Row {
        Receipt(JsonNode data) { super(data); }
        public Receipt(String memento) { this(JSON.readTree(memento)); }
        public String getOperation() { return text("operation"); }
        public String getStatus() { return text("status"); }
        public long getRevision() { return data.required("revision").longValue(); }
        @Property(optionality = Optionality.OPTIONAL)
        public String getMessage() { return text("message"); }
    }
}
