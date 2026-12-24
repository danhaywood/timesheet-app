package com.danhaywood.timesheetapp;

import java.util.*;
import jakarta.persistence.*;
import static com.danhaywood.timesheetapp.WeeklyEditor.JSON;

/** Read the final committed image of each date at the pinned position. */
final class ActivityFeed {
    record Scope(long key, String owner, String dataset, String restore, boolean writable) {}
    record Entry(String id, long version, String origin, String project, String projectGeneration,
                 Integer start, long seconds, String notes, List<String> ticketNumbers, List<String> ticketGenerations) {}
    record Day(String date, long revision, List<Entry> entries, List<String> deleted) {}
    record Page(String datasetId, String restoreId, String ownerId, boolean writable, String previous,
                String cursor, boolean more, List<Day> days) {}

    static Scope scope(EntityManager em, String principal) {
        var ids = (Object[]) em.createNativeQuery(
                "SELECT dataset_id,restore_id FROM catalogue_identity WHERE singleton=1 FOR UPDATE").getSingleResult();
        String email = principal.substring(principal.lastIndexOf(':') + 1);
        var rows = em.createNativeQuery("""
                SELECT ID, UUID, activity_writes FROM TIMESHEETOWNER
                WHERE ACTIVE AND tailscale_login=? FOR UPDATE""").setParameter(1, email).getResultList();
        if (rows.size() != 1) throw new SecurityException();
        var row = (Object[]) rows.getFirst();
        if (!principal.equals("mobile:" + row[1] + ":" + email)) throw new SecurityException();
        return new Scope(number(row[0]), (String) row[1], (String) ids[0], (String) ids[1], (boolean) row[2]);
    }

    private static long number(Object n) { return ((Number) n).longValue(); }

    static String read(EntityManagerFactory factory, String principal, String cursor) {
        return factory.callInTransaction(em -> JSON.writeValueAsString(page(em, scope(em, principal), cursor, 50)));
    }

    static Page page(EntityManager em, Scope s, String cursor, int limit) {
        long now = System.currentTimeMillis();
        long after = 0;
        long upper = number(em.createNativeQuery("SELECT COALESCE(MAX(pos),0) FROM activity_day WHERE owner_key=?")
                .setParameter(1,s.key).getSingleResult());
        if (cursor != null) {
            var rows = em.createNativeQuery("""
                    SELECT after_pos,upper_pos FROM activity_cursor
                    WHERE token=? AND owner_uuid=? AND dataset_id=? AND restore_id=? AND expires_at>? FOR UPDATE""")
                    .setParameter(1,cursor).setParameter(2,s.owner).setParameter(3,s.dataset)
                    .setParameter(4,s.restore).setParameter(5,now).getResultList();
            if (rows.size() != 1) throw new IllegalArgumentException("Fresh activity snapshot required");
            var row = (Object[]) rows.getFirst();
            after = number(row[0]);
            if (row[1] != null) upper = number(row[1]);
            else em.createNativeQuery("UPDATE activity_cursor SET upper_pos=? WHERE token=?")
                    .setParameter(1,upper).setParameter(2,cursor).executeUpdate();
        }
        var query = em.createNativeQuery("""
                SELECT h.pos, h.day_date, h.revision FROM activity_day h
                WHERE h.owner_key=? AND h.pos>? AND h.pos<=? AND NOT EXISTS
                  (SELECT 1 FROM activity_day x WHERE x.owner_key=h.owner_key AND x.day_date=h.day_date
                   AND x.pos>h.pos AND x.pos<=?) ORDER BY h.pos""")
                .setParameter(1,s.key).setParameter(2,after).setParameter(3,upper).setParameter(4,upper);
        if (cursor != null) query.setMaxResults(limit + 1);
        var days = new ArrayList<Day>();
        boolean more = false;
        for (Object item : query.getResultList()) {
            if (cursor != null && days.size() == limit) { more = true; break; }
            var header = (Object[]) item;
            after = number(header[0]);
            days.add(image(em, s.key, after, header[1], number(header[2])));
        }
        String next = UUID.randomUUID().toString();
        em.createNativeQuery("DELETE FROM activity_cursor WHERE expires_at<=?").setParameter(1,now).executeUpdate();
        em.createNativeQuery("INSERT INTO activity_cursor VALUES (?,?,?,?,?,CAST(? AS BIGINT),?)")
                .setParameter(1,next).setParameter(2,s.owner).setParameter(3,s.dataset).setParameter(4,s.restore)
                .setParameter(5,more ? after : upper).setParameter(6,more ? upper : null)
                .setParameter(7,now + 30L*86400000).executeUpdate();
        return new Page(s.dataset,s.restore,s.owner,s.writable,cursor,next,more,days);
    }

    private static Day image(EntityManager em, long key, long pos, Object date, long revision) {
        var tickets = new HashMap<String,String>();
        for (Object item : em.createNativeQuery("SELECT ticket_no,ticket_uuid FROM activity_link WHERE owner_key=? AND pos=?")
                .setParameter(1,key).setParameter(2,pos).getResultList()) {
            var row = (Object[]) item;
            tickets.put((String)row[0], (String)row[1]);
        }
        var entries = new ArrayList<Entry>();
        for (Object item : em.createNativeQuery("""
                SELECT entry_uuid,entry_version,source_kind,project_code,project_uuid,start_time,seconds_count,memo,numbers
                FROM activity_entry WHERE owner_key=? AND pos=? ORDER BY entry_uuid""")
                .setParameter(1,key).setParameter(2,pos).getResultList()) {
            var row = (Object[]) item;
            var numbers = BusinessKeys.parse((String)row[8]);
            entries.add(new Entry((String)row[0], number(row[1]), (String)row[2], (String)row[3], (String)row[4],
                    row[5] == null ? null : java.time.LocalTime.parse(row[5].toString()).toSecondOfDay(),
                    number(row[6]), (String)row[7], numbers,
                    numbers.stream().map(n -> Objects.requireNonNull(tickets.get(n))).toList()));
        }
        var removed = new ArrayList<String>();
        for (Object id : em.createNativeQuery("""
                SELECT removed FROM activity_day WHERE owner_key=? AND day_date=? AND pos<=?
                AND removed IS NOT NULL ORDER BY pos""").setParameter(1,key).setParameter(2,date)
                .setParameter(3,pos).getResultList()) removed.add((String)id);
        return new Day(date.toString(),revision,entries,removed);
    }
}
