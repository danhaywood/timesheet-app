package com.danhaywood.timesheetapp;

import java.sql.*;
import org.h2.api.Trigger;

/** H2 equivalent of journal_booking. Only the last image per date at a committed bound is visible. */
public final class ActivityJournal implements Trigger {
    private int day, uuid, ticket = -1;

    @Override public void init(Connection db, String schema, String trigger, String table,
                               boolean before, int type) throws SQLException {
        if (table.equals("TICKET")) {
            try (var statement = db.createStatement(); var rows = statement.executeQuery("SELECT * FROM TICKET WHERE FALSE")) {
                ticket = rows.findColumn("ticket_number") - 1;
            }
            return;
        }
        try (var statement = db.createStatement();
             var rows = statement.executeQuery("SELECT * FROM " + (table.equals("ACTIVITY") ? "ACTIVITY" : "WORKINGDAY") + " WHERE FALSE")) {
            day = rows.findColumn(table.equals("ACTIVITY") ? "DAY_ID" : "ID") - 1;
            uuid = rows.findColumn("UUID") - 1;
        }
    }

    @Override public void fire(Connection db, Object[] old, Object[] next) throws SQLException {
        if (ticket >= 0) {
            try (var link = db.prepareStatement("""
                    INSERT INTO activity_link SELECT * FROM activity_link_source s WHERE ticket_no=?
                    AND NOT EXISTS (SELECT 1 FROM activity_link l WHERE l.owner_key=s.owner_key
                    AND l.pos=s.pos AND l.ticket_no=s.ticket_no)""")) {
                link.setObject(1, next[ticket]);
                link.executeUpdate();
            }
            return;
        }
        Object key = (next == null ? old : next)[day];
        try (var lock = db.prepareStatement("""
                MERGE INTO activity_clock c USING (SELECT owner_id FROM WORKINGDAY WHERE ID=?) d
                ON c.owner_key=d.owner_id
                WHEN MATCHED THEN UPDATE SET last_pos=c.last_pos+1
                WHEN NOT MATCHED THEN INSERT VALUES (d.owner_id,1)""")) {
            lock.setObject(1, key);
            lock.executeUpdate();
        }
        try (var header = db.prepareStatement("""
                INSERT INTO activity_day SELECT owner_key,last_pos,ID,work_date,VERSION,?
                FROM WORKINGDAY JOIN activity_clock ON owner_id=owner_key WHERE ID=?""")) {
            header.setObject(1, next == null ? old[uuid] : null);
            header.setObject(2, key);
            header.executeUpdate();
        }
        for (String table : new String[]{"activity_entry", "activity_link"}) {
            try (var copy = db.prepareStatement("INSERT INTO " + table + " SELECT s.* FROM " + table + """
                    _source s JOIN activity_clock c ON c.owner_key=s.owner_key AND c.last_pos=s.pos
                    JOIN WORKINGDAY d ON d.owner_id=c.owner_key WHERE d.ID=?""")) {
                copy.setObject(1, key);
                copy.executeUpdate();
            }
        }
    }
}
