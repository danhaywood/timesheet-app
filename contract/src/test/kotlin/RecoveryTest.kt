import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.time.LocalDate

// One row per logical operation, including both IDs for a boundary move.
data class Pending(val day: LocalDate, val edit: Edit, val before: Map<String,Booking?>,
                   val sent: Boolean = false, val blocked: Boolean = false)

class Outbox(private val saved: MutableList<Pending>) {
    val count get() = saved.size
    private val undo = ArrayDeque<Pair<List<Pending>,Pending>>()
    private val redo = ArrayDeque<Pending>()

    fun commit(p: Pending, success: Boolean = true, replay: Boolean = false) {
        if (!success) return
        undo.addLast(saved.toList() to p)
        if (!replay) redo.clear()
        val last = saved.lastOrNull()
        if (last != null && !last.sent && !last.blocked && last.day == p.day &&
            last.edit.changes == p.before && last.edit.changes.keys == p.edit.changes.keys) {
            saved.removeLast()
            if (last.before != p.edit.changes)
                saved.add(last.copy(edit=last.edit.copy(changes=p.edit.changes)))
        } else saved.add(p)
    }

    fun undo() {
        val (previous,p) = undo.removeLast()
        redo.addLast(p)
        // Restore only the unsent suffix. A receipt can have arrived since commit.
        saved.removeAll { !it.sent && !it.blocked }
        saved.addAll(previous.filter { !it.sent && !it.blocked })
    }

    fun redo() = commit(redo.removeLast(), replay=true)

    // Dispatch is a history barrier. Subsequent Undo is a new queued edit.
    fun dispatch(): Edit {
        val p = saved.first()
        require(!p.blocked)
        undo.clear()
        redo.clear()
        saved[0] = p.copy(sent=true)
        return p.edit
    }

    fun compensate(uuid: String) {
        val p = saved.last()
        require(p.sent)
        commit(Pending(p.day,Edit(uuid,p.edit.base,p.before),p.edit.changes))
    }

    fun receive(result: Outcome) {
        val p = saved.firstOrNull() ?: return
        if (!p.sent || p.edit.op != result.op) return
        when (result.status) {
            "CONFLICT" -> saved[0] = p.copy(blocked=true)
            "ACK" -> {
                saved.removeFirst()
                val next = saved.firstOrNull()
                if (next != null && next.day == p.day && next.before == p.edit.changes)
                    saved[0] = next.copy(edit=next.edit.copy(base=result.revision))
            }
        }
    }

    fun resolve(replacement: Pending? = null) {
        require(saved.first().blocked)
        require(replacement == null || replacement.edit.op != saved.first().edit.op)
        // Earlier history snapshots contain the superseded command.
        undo.clear()
        redo.clear()
        if (replacement == null) saved.removeFirst() else saved[0] = replacement
    }
}

data class Cursor(val after: Int, val until: Int)
data class Change(val uuid: String, val value: Booking?)
data class Page(val from: Cursor, val next: Cursor, val events: List<Change>)

class Feed {
    val log = mutableListOf<Change>()
    var expiredThrough = -1
    fun begin(cursor: Cursor): Cursor {
        require(cursor.after == cursor.until)
        return Cursor(cursor.after, log.size)
    }
    fun page(cursor: Cursor, size: Int): Page {
        require(cursor.after > expiredThrough && size > 0)
        val limit = cursor.until
        val stop = minOf(cursor.after+size,limit)
        return Page(cursor,Cursor(stop,limit),log.subList(cursor.after,stop).toList())
    }
}

data class Replica(val cursor: Cursor = Cursor(0,0), val rows: Rows = emptyMap(),
                   val pending: List<Pending> = emptyList()) {
    fun accept(page: Page, interrupt: Boolean = false): Replica {
        require(cursor == page.from)
        val candidate = rows.toMutableMap()
        for (event in page.events) {
            if (event.value == null) candidate.remove(event.uuid) else candidate[event.uuid] = event.value
            if (interrupt) error("interrupted")
        }
        return copy(cursor=page.next, rows=candidate)
    }
    fun recover(snapshot: Rows, highWater: Int) = copy(rows=snapshot, cursor=Cursor(highWater,highWater))
}

class RecoveryTest {
    private val a = fixture().getValue(first)
    private val deletion = Pending(date.plusDays(1),Edit(id(82),0,mapOf(first to null)),mapOf(first to a))

    @Test fun receipts() {
        val store = mutableListOf<Pending>()
        val q = Outbox(store)
        val day = Day()
        val moved = mapOf(first to a.copy(ticks=5), second to fixture().getValue(second).copy(start=675,ticks=3))
        q.commit(Pending(date,Edit(id(81),0,moved),fixture()))
        q.commit(deletion)
        val sent = q.dispatch()
        val lost = day.apply(sent)
        val restart = Outbox(store)
        check(restart.count == 2)
        val reply = day.apply(restart.dispatch())
        check(reply == lost && day.revision == 1)
        assertThrows<IllegalArgumentException> { day.apply(sent.copy(changes=emptyMap())) }
        restart.receive(reply)
        restart.receive(reply)
        check(restart.count == 1)
        val tomorrow = Day()
        tomorrow.apply(Edit(id(83),0,mapOf(first to a.copy(notes="Web"))))
        restart.receive(tomorrow.apply(restart.dispatch()))
        check(store.single().blocked)
        restart.resolve(deletion.copy(edit=deletion.edit.copy(op=id(84),base=1)))
        restart.receive(tomorrow.apply(restart.dispatch()))
        check(restart.count == 0)
    }

    @Test fun resolutionInvalidatesOldHistory() {
        val store = mutableListOf<Pending>()
        val queue = Outbox(store)
        queue.commit(deletion)
        val submitted = queue.dispatch()
        val day = Day()
        day.apply(Edit(id(110),0,mapOf(first to a.copy(notes="Web"))))
        queue.commit(deletion.copy(day=date,edit=deletion.edit.copy(op=id(111))))
        val conflict = day.apply(submitted)
        queue.receive(conflict)
        assertThrows<IllegalArgumentException> { day.apply(submitted.copy(base=1)) }
        day.apply(Edit(id(112),1,mapOf(first to a)))
        check(day.apply(submitted) == conflict)
        val corrected = deletion.copy(edit=submitted.copy(op=id(113),base=2))
        queue.resolve(corrected)
        assertThrows<NoSuchElementException> { queue.undo() }
        check(store.first() == corrected && queue.count == 2)
    }

    @Test fun history() {
        val out = Outbox(mutableListOf())
        val day = Day()
        fun note(n: Int, old: Booking, new: Booking) =
            Pending(date,Edit(id(n),0,mapOf(first to new)), mapOf(first to old))
        val x = a.copy(notes="X")
        val y = a.copy(notes="Y")
        out.commit(deletion,false)
        check(out.count == 0)
        out.commit(note(91,a,x))
        out.commit(note(92,x,y))
        check(out.count == 1)
        out.undo()
        out.undo()
        check(out.count == 0)
        out.redo()
        out.redo()
        val sent = out.dispatch()
        check(sent.changes[first] == y)
        out.compensate(id(93))
        check(out.count == 2)
        out.receive(day.apply(sent))
        out.receive(day.apply(out.dispatch()))
        check(day.rows == fixture() && out.count == 0)
        out.commit(Pending(deletion.day,Edit(id(94),0,deletion.before),deletion.edit.changes))
        out.commit(deletion)
        check(out.count == 0)
    }

    @Test fun pages() {
        val feed = Feed()
        feed.log.addAll(fixture().map { Change(it.key,it.value) } + Change(first,null))
        val local = Replica(feed.begin(Cursor(0,0)),pending=listOf(deletion))
        val firstPage = feed.page(local.cursor,2)
        feed.log.add(Change(id(45),a))
        assertThrows<IllegalStateException> { local.accept(firstPage,true) }
        check(local.rows.isEmpty() && local.cursor == Cursor(0,3))
        val retry = local.accept(feed.page(local.cursor,2))
        val done = retry.accept(feed.page(retry.cursor,2))
        check(done.rows.keys == setOf(second))
        assertThrows<IllegalArgumentException> { done.accept(firstPage) }
        val next = done.copy(cursor=feed.begin(done.cursor))
        val newer = next.accept(feed.page(next.cursor,2))
        check(newer.rows.keys == setOf(second,id(45)))
        feed.expiredThrough = 3
        assertThrows<IllegalArgumentException> { feed.page(done.cursor,2) }
        check(done.recover(newer.rows,4) == newer && newer.pending.single() == deletion)
    }
}
