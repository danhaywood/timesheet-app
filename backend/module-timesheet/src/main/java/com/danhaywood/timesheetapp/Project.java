package com.danhaywood.timesheetapp;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;

import jakarta.inject.Inject;
import jakarta.inject.Named;
import org.apache.causeway.applib.services.repository.RepositoryService;
import jakarta.persistence.*;
import org.apache.causeway.applib.annotation.*;
import org.apache.causeway.applib.annotation.Parameter;
import org.apache.causeway.applib.value.Markup;

@Entity
@DomainObjectLayout(cssClassFa = "fa-folder-open")
@Named("timesheet.Project")
@DomainObject(bounding = Bounding.BOUNDED)
public class Project extends RecordBase {
    @ManyToOne(optional = false)
    @JoinColumn(nullable = false, updatable = false)
    private Client client;
    @Column(nullable = false)
    private String name;
    @Column(nullable = false, unique = true, updatable = false, length = 100)
    private String code;

    public String getCode() { return code; }
    @Column(nullable = false, unique = true)
    private String nameKey;
    private String colour;
    @Column(length = 1000)
    private String aliases;
    @Column(name = "project_description", length = 2000)
    private String description;
    private boolean active = true;
    private int palettePosition;

    @Inject @Transient RepositoryService repository;

    @Inject @Transient Projects catalogue;

    void position(int value) { palettePosition = value; }

    protected Project() {}

    Project(Client client, String name, String colour, String aliases, int position) {
        this(client, name, colour, aliases, position, null);
    }

    Project(Client client, String name, String colour, String aliases, int position, String requestedCode) {
        this.client = Objects.requireNonNull(client);
        code = requestedCode == null ? BusinessKeys.starterCode(name) : BusinessKeys.code(requestedCode);
        palettePosition = position;
        edit(name, colour, aliases);
    }

    @Title public String getName() { return name.toUpperCase(java.util.Locale.ROOT); }
    public Client getClient() { return client; }
    @Programmatic public String getColour() { return colour; }

    @PropertyLayout(named = "Colour")
    public Markup getColourSwatch() {
        if (colour == null || !colour.matches("#[0-9a-fA-F]{6}")) return Markup.valueOf("Unknown");
        return Markup.valueOf("<span style='display:inline-block;width:1.6em;height:1em;vertical-align:middle;"
                + "border:1px solid #888;border-radius:3px;background-color:" + colour + "'></span> " + colour);
    }
    public String getAliases() { return aliases; }
    @PropertyLayout(multiLine = 4)
    public String getDescription() { return description; }

    @Action
    public Project describe(@Parameter(optionality = Optionality.OPTIONAL, maxLength = 2000)
                            @ParameterLayout(multiLine = 4) String description) {
        if (description != null && description.length() > 2000)
            throw new IllegalArgumentException("Description exceeds 2000 characters");
        this.description = description == null || description.isBlank() ? null : description;
        return this;
    }
    public String default0Describe() { return description; }

    public int getPalettePosition() { return palettePosition; }
    public boolean isActive() { return active; }

    @Action
    public Project edit(String name, String colour,
            @Parameter(optionality = Optionality.OPTIONAL, maxLength = 1000) String aliases) {
        var normalized = name(required(name).toUpperCase(java.util.Locale.ROOT));
        var seen = new HashSet<String>();
        seen.add(key(normalized));
        var values = aliases == null || aliases.isBlank() ? new String[0] :
                Arrays.stream(aliases.split(",", -1)).map(RecordBase::name).toArray(String[]::new);
        for (var alias : values) {
            if (!seen.add(key(alias))) throw new IllegalArgumentException("Aliases must be distinct from each other and the name");
        }
        if (colour == null || !colour.matches("#[0-9a-fA-F]{6}"))
            throw new IllegalArgumentException("Use a colour such as #4772E8");
        var formatted = String.join(", ", values);
        if (formatted.length() > 1000)
            throw new IllegalArgumentException("Use at most 1000 characters including comma-space separators");
        this.colour = colour;
        this.aliases = formatted;
        this.name = normalized;
        nameKey = key(normalized);
        return this;
    }
    public String default0Edit() { return getName(); }
    public String default1Edit() { return colour; }
    public String default2Edit() { return aliases; }

    @Action public Project toggleActive() {
        active = !active;
        return this;
    }

    private List<Activity> dependents() {
        return repository.allInstances(Activity.class).stream()
                .filter(item -> item.getProject().getUuid().equals(getUuid())).toList();
    }

    public boolean hide0Delete() { return dependents().isEmpty(); }

    public String validateDelete(boolean removeRelatedDataAlso) {
        return removeRelatedDataAlso || hide0Delete() ? null
                : "This project has related data. Confirm removal of its activities and their ticket links.";
    }

    @Action(semantics = SemanticsOf.NON_IDEMPOTENT_ARE_YOU_SURE)
    public void delete(@ParameterLayout(named = "Remove related data also?",
            describedAs = "Also delete this project's activities and their ticket links.") boolean removeRelatedDataAlso) {
        var children = dependents();
        if (!removeRelatedDataAlso && !children.isEmpty())
            throw new IllegalArgumentException("Remove related data first.");
        for (var item : children) item.remove();
        catalogue.deleting(this);
        client.reserve(code);
        repository.removeAndFlush(this);
    }
}
