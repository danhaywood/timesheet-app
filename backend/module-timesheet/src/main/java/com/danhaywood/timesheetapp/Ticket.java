package com.danhaywood.timesheetapp;

import jakarta.inject.Named;
import jakarta.persistence.*;
import org.apache.causeway.applib.annotation.*;
import org.apache.causeway.applib.annotation.Parameter;

@Entity
@DomainObjectLayout(cssClassFa = "fa-ticket")
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"ticket_number"}))
@Named("timesheet.Ticket")
@DomainObject(bounding = Bounding.BOUNDED)
public class Ticket extends RecordBase {
    @ManyToOne(optional = false) @JoinColumn(name = "client_id", updatable = false)
    private Client client;
    @Column(name = "ticket_number", nullable = false, updatable = false)
    private String number;
    private String summary;
    @Column(length = 2000)
    private String description;

    protected Ticket() {}

    Ticket(Client client, String number) {
        this.client = java.util.Objects.requireNonNull(client);
        this.number = normalizedNumber(number);
    }

    static String normalizedNumber(String value) {
        var code = required(value).toUpperCase(java.util.Locale.ROOT);
        if (code.contains(",")) throw new IllegalArgumentException("Ticket numbers cannot contain commas");
        if (code.length() > 255) throw new IllegalArgumentException("Use at most 255 characters");
        return code;
    }

    public String title() { return client.getName() + " / " + getNumber(); }
    public Client getClient() { return client; }
    public String getNumber() { return number.toUpperCase(java.util.Locale.ROOT); }
    public String getSummary() { return summary; }
    @PropertyLayout(multiLine = 4)
    public String getDescription() { return description; }

    @Action public Ticket describe(@Parameter(optionality = Optionality.OPTIONAL) String summary,
            @Parameter(optionality = Optionality.OPTIONAL, maxLength = 2000) @ParameterLayout(multiLine = 4) String description) {
        this.summary = summary;
        this.description = description;
        return this;
    }
    public String default0Describe() { return summary; }
    public String default1Describe() { return description; }
}
