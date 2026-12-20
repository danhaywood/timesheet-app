package com.danhaywood.timesheetapp;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Objects;

import jakarta.inject.Named;
import jakarta.persistence.*;
import org.apache.causeway.applib.annotation.*;
import org.apache.causeway.applib.annotation.Parameter;

@Entity
@Named("timesheet.Project")
@DomainObject(bounding = Bounding.BOUNDED)
public class Project extends RecordBase {
    @ManyToOne(optional = false)
    @JoinColumn(nullable = false, updatable = false)
    private Client client;
    @Column(nullable = false)
    private String name;
    @Column(nullable = false, unique = true)
    private String nameKey;
    private String colour;
    @Column(length = 1000)
    private String aliases;
    private boolean active = true;
    private int palettePosition;

    protected Project() {}

    Project(Client client, String name, String colour, String aliases, int position) {
        this.client = Objects.requireNonNull(client);
        palettePosition = position;
        edit(name, colour, aliases);
    }

    @Title public String getName() { return name; }
    public Client getClient() { return client; }
    public String getColour() { return colour; }
    public String getAliases() { return aliases; }
    public int getPalettePosition() { return palettePosition; }
    public boolean isActive() { return active; }

    @Action
    public Project edit(String name, String colour,
            @Parameter(optionality = Optionality.OPTIONAL, maxLength = 1000) String aliases) {
        var normalized = name(name);
        var seen = new HashSet<String>();
        seen.add(key(name));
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
        nameKey = key(name);
        return this;
    }
    public String default0Edit() { return name; }
    public String default1Edit() { return colour; }
    public String default2Edit() { return aliases; }

    @Action public Project toggleActive() {
        active = !active;
        return this;
    }
}
