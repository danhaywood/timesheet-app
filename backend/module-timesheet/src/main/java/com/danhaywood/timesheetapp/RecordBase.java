package com.danhaywood.timesheetapp;

import java.util.Locale;
import java.util.UUID;

import jakarta.persistence.*;
import org.apache.causeway.applib.annotation.PropertyLayout;
import org.apache.causeway.applib.annotation.Where;

@MappedSuperclass
public abstract class RecordBase {
    @Id @GeneratedValue
    private Long id;
    @Version
    private long version;
    @Column(nullable = false, unique = true, updatable = false, length = 36)
    private String uuid = UUID.randomUUID().toString();

    protected RecordBase() {}
    RecordBase(UUID uuid) { this.uuid = uuid.toString(); }

    @PropertyLayout(hidden = Where.ALL_TABLES)
    public String getUuid() { return uuid; }
    long version() { return version; }

    static String required(String value) {
        var trimmed = value == null ? "" : value.replaceAll("(?U)^\\s+|\\s+$", "");
        if (trimmed.isBlank()) throw new IllegalArgumentException("Enter a value");
        return trimmed;
    }

    static String name(String value) {
        var result = required(value).replaceAll("(?U)\\s+", " ");
        if (result.length() > 100) throw new IllegalArgumentException("Use at most 100 characters");
        return result;
    }

    static String key(String value) { return name(value).toLowerCase(Locale.ROOT); }
}
