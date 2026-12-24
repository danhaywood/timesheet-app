package com.danhaywood.timesheetapp;

import java.io.Serializable;
import java.sql.*;
import java.util.*;
import javax.sql.DataSource;
import jakarta.inject.Named;
import org.apache.causeway.applib.annotation.*;

@Named("timesheet.Catalogue")
@DomainObject(nature = Nature.VIEW_MODEL, editing = Editing.DISABLED)
public record Catalogue(String datasetId, String restoreId, String ownerId, String scope,
                        boolean complete, boolean writable, List<ClientRow> clients,
                        List<ProjectRow> projects, List<TicketRow> tickets, List<Deletion> deletions) implements Serializable {
    @Named("timesheet.CatalogueClient")
    @DomainObject(nature = Nature.VIEW_MODEL, editing = Editing.DISABLED)
    public record ClientRow(String clientCode, String generation, long revision, String name, boolean included,
                            String ticketPolicy, @Property(optionality = Optionality.OPTIONAL) String ticketPrefix)
            implements Serializable {}

    @Named("timesheet.CatalogueProject")
    @DomainObject(nature = Nature.VIEW_MODEL, editing = Editing.DISABLED)
    public record ProjectRow(String projectCode, String generation, long revision, String clientCode, String name,
                             @Property(optionality = Optionality.OPTIONAL) String description,
                             List<TypedWeek.Alias> aliases, String colour, int palettePosition, boolean active)
            implements Serializable {}

    @Named("timesheet.CatalogueTicket")
    @DomainObject(nature = Nature.VIEW_MODEL, editing = Editing.DISABLED)
    public record TicketRow(String ticketNumber, String generation, long revision, String clientCode,
                            @Property(optionality = Optionality.OPTIONAL) String summary,
                            @Property(optionality = Optionality.OPTIONAL) String description) implements Serializable {}

    @Named("timesheet.CatalogueDeletion")
    @DomainObject(nature = Nature.VIEW_MODEL, editing = Editing.DISABLED)
    public record Deletion(String kind, String key, String generation,
                           @Property(optionality = Optionality.OPTIONAL) String clientCode) implements Serializable {}

    private interface Row<T> { T map(ResultSet row) throws SQLException; }

    private static <T> List<T> rows(Connection db, String sql, Row<T> mapping) throws SQLException {
        var result = new ArrayList<T>();
        try (var statement = db.createStatement(); var rows = statement.executeQuery(sql)) {
            while (rows.next()) result.add(mapping.map(rows));
        }
        return List.copyOf(result);
    }

    private static List<TypedWeek.Alias> aliases(String text) {
        if (text == null || text.isBlank()) return List.of();
        return Arrays.stream(text.split(",")).map(String::strip).map(TypedWeek.Alias::new).toList();
    }

    // Use a single database snapshot rather than separate repository reads at READ COMMITTED.
    static Catalogue read(DataSource source, String principal) {
        try (var db = source.getConnection()) {
            db.setTransactionIsolation(Connection.TRANSACTION_SERIALIZABLE);
            db.setAutoCommit(false);
            try (var query = db.prepareStatement("""
                    SELECT o.UUID, o.catalogue_writes, i.dataset_id, i.restore_id
                    FROM TIMESHEETOWNER o CROSS JOIN catalogue_identity i
                    WHERE o.ACTIVE AND o.tailscale_login=?""")) {
                String email = principal.substring(principal.lastIndexOf(':') + 1);
                query.setString(1, email);
                try (var owner = query.executeQuery()) {
                    if (!owner.next() || !principal.equals("mobile:" + owner.getString(1) + ":" + email))
                        throw new SecurityException("Binding changed");
                    return new Catalogue(owner.getString(3), owner.getString(4), owner.getString(1),
                            "ALL_CATALOGUE", true, owner.getBoolean(2),
                            rows(db, "SELECT CODE,UUID,VERSION,NAME,INCLUDED,TICKETPOLICY,ticket_prefix FROM CLIENT ORDER BY UUID",
                                    r -> new ClientRow(r.getString(1), r.getString(2), r.getLong(3), r.getString(4),
                                            r.getBoolean(5), r.getString(6), r.getString(7))),
                            rows(db, """
                                    SELECT p.CODE,p.UUID,p.VERSION,c.CODE,p.NAME,p.project_description,p.ALIASES,
                                           p.COLOUR,p.PALETTEPOSITION,p.ACTIVE
                                    FROM PROJECT p JOIN CLIENT c ON c.ID=p.CLIENT_ID ORDER BY p.PALETTEPOSITION,p.UUID""",
                                    r -> new ProjectRow(r.getString(1), r.getString(2), r.getLong(3), r.getString(4),
                                            r.getString(5), r.getString(6), aliases(r.getString(7)), r.getString(8),
                                            r.getInt(9), r.getBoolean(10))),
                            rows(db, """
                                    SELECT t.ticket_number,t.UUID,t.VERSION,c.CODE,t.SUMMARY,t.DESCRIPTION
                                    FROM TICKET t JOIN CLIENT c ON c.ID=t.client_id ORDER BY t.UUID""",
                                    r -> new TicketRow(r.getString(1), r.getString(2), r.getLong(3), r.getString(4),
                                            r.getString(5), r.getString(6))),
                            rows(db, "SELECT kind,business_key,generation,parent_code FROM catalogue_deletion ORDER BY ordinal_id",
                                    r -> new Deletion(r.getString(1), r.getString(2), r.getString(3), r.getString(4))));
                }
            } finally {
                db.rollback();
            }
        } catch (SQLException failure) {
            throw new IllegalStateException("Catalogue unavailable", failure);
        }
    }
}
