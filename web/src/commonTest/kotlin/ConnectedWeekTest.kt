package timesheet

import kotlinx.datetime.LocalDate
import timesheet.shared.*
import timesheet.shared.graphql.TypedWeekQuery.*
import kotlin.test.*

class ConnectedWeekTest {
    @Test fun periodLinkSelectsTheWeekContainingItsDate() {
        val today = LocalDate(2026, 12, 23)
        assertEquals(LocalDate(2026, 11, 30), initialMonday("2026-12-01", today))
        assertEquals(LocalDate(2026, 12, 21), initialMonday("", today))
        assertEquals(LocalDate(2026, 12, 21), initialMonday("2026-02-31", today))
    }

    private val owner = "00000000-0000-0000-0000-000000000001"
    private val op = "00000000-0000-0000-0000-000000000002"
    private val revision = 9007199254740993L

    private fun sample(step: Long = 900, prefix: String? = "WI#", links: List<TicketNumber> = emptyList(),
                       vararg seconds: Long): ConnectedWeek {
        val rows = seconds.mapIndexed { index, amount ->
            Activity("a$index", 4, if (index == 0) "ANDROID" else "WEB", "p", if (step == 1800L) null else if (step == 60L) 21300 else 36000 + index * 900, amount, null,
                false, if (index == 0) links else emptyList())
        }
        val projects = listOf("p", "q", "r").mapIndexed { i, id ->
            Project(id, 3, if (id == "r") "b" else "a", id, null, emptyList(), "#333333", i, id != "p")
        }
        return ConnectedWeek(TypedWeek(Owner(owner, 1, "Dan", true, step, step == 60L, step != 1800L),
            listOf(Client("a", 9, "DSP", true, "ITEMISED", prefix), Client("b", 1, "ECP", true, "OPTIONAL", null)),
            projects, listOf(Ticket("WI#001", 6, "a", null, null), Ticket("001", 5, "a", null, null)),
            listOf(Day("2026-12-14", true, revision, rows))), mapOf(owner to "Dan"))
    }

    private fun ConnectedWeek.draft() = Draft.open(this, days.single(), entries.first())

    @Test fun coincidentBookingsKeepOriginsOutsideSave() {
        val week = sample(60, null, emptyList(), 3600, 3600)
        assertTrue(week.owner.recordsTimes)
        assertEquals(mapOf("a0" to "ANDROID", "a1" to "WEB"), week.origins)
        assertEquals(2, week.entries.size)
        assertFalse("origin" in DaySave(week.draft().copy(notes = "Edited").command(week, op)).input)
    }

    @Test fun exactTotalsAndDrafts() {
        val andi = sample(60, null, emptyList(), 5280, 4860, 3120, 1680)
        assertEquals("4.15", hours(andi.total))
        assertEquals(andi.total, andi.projectTotal("p"))
        assertEquals("q", Draft.open(andi, andi.days.first(), null).project)
        for (week in listOf(sample(60, null, emptyList(), 12900), sample(1800, null, emptyList(), 5400))) {
            val draft = week.draft()
            val command = draft.copy(notes = "Edited").command(week, op)
            assertEquals(DayPatch(notes = Field.Set("Edited")), command.patch)
            assertEquals(revision, command.base.revision)
            assertTrue(revision.toString() in DaySave(command).input)
            assertEquals(9L, command.project.clientVersion)
            if (week.minuteRule) assertEquals("09:30", draft.until)
            else {
                assertNull(draft.row!!.start)
                assertFails { draft.copy(amount = "1.25").command(week, op) }
            }
        }
        assertEquals(86400, parseTime("24:00"))
    }

    @Test fun directSaveChecksExistingTicketsAndReportsMissingSelections() {
        val week = sample(900, "WI#", emptyList(), 3600)
        val draft = week.draft().copy(number = "001")
        assertEquals(mapOf("WI#001" to 6L), draft.command(week, op).ticketVersions)
        assertFailsWith<IllegalArgumentException> {
            draft.copy(tickets = setOf("WI#002")).command(week, op)
        }
    }

    @Test fun transfersAndCorrections() {
        val week = sample(900, "WI#", listOf(TicketNumber("WI#001")), 900, 900)
        val original = week.draft()
        val change = original.selectProject(week, "q").command(week, op)
        assertEquals("p", change.project.id)
        assertEquals("q", change.target?.id)
        assertEquals(Field.Unchanged, change.patch?.ticketNumbers)
        assertEquals(mapOf("WI#001" to 6L), change.ticketVersions)
        val move = original.copy(transfer = LinkTransfer("WI#001", "a1")).command(week, op)
        assertEquals(900L, move.base.entries.first().seconds)
        assertEquals("a1", move.transfer?.destination)
        assertEquals(DayPatch(), move.patch)
        assertEquals(Field.Set(emptyList()), original.copy(tickets = emptySet()).command(week, op).patch?.ticketNumbers)
    }

    @Test fun rebasePreservesIntentAndConcurrentAllocations() {
        val week = sample(900, null, listOf(TicketNumber("001")), 900, 900)
        val draft = week.draft()
        val row = draft.row!!.copy(notes = "theirs", start = 0)
        val before = draft.day.copy(entries = listOf(row, week.entries.last().copy(start = 900)))
        val original = Draft.open(week, before, row)
        assertTrue(original.canMoveBoundary(week))
        assertFalse(original.copy(notes = "mine").canMoveBoundary(week))
        val current = before.copy(entries = listOf(row.copy(ticketNumbers = listOf("WI#001"))))
        val mine = original.copy(notes = "mine", tickets = emptySet())
        val refreshed = mine.refreshed(week, current)!!
        assertEquals(setOf("WI#001"), refreshed.tickets)
        assertEquals(current, refreshed.command(week, op).base)
        assertEquals(Field.Set("mine"), refreshed.command(week, op).patch?.notes)
        assertNull(mine.refreshed(week, current.copy(entries = emptyList())))
        assertEquals("theirs", original.notes)
    }

    @Test fun prefixLookupAndMembership() {
        val week = sample(900, "WI#", emptyList(), 2700)
        val start = week.draft()
        val found = start.copy(number = " 001 ").addNumber(week)
        assertEquals(setOf("WI#001"), found.tickets)
        assertEquals(found, start.copy(number = "wi#001").addNumber(week))
        val staged = found.copy(number = "002").addNumber(week).copy(number = "T2").addNumber(week)
        assertEquals(listOf("WI#002", "T2"), staged.newNumbers)
        assertEquals(staged, staged.copy(number = "wi#002").addNumber(week))
        assertEquals(staged.newNumbers, staged.selectProject(week, "q").newNumbers)
        assertTrue(staged.selectProject(week, "r").tickets.isEmpty())
        assertEquals("001", staged.selectProject(week, "r").enteredNumber(week, "001"))
        val membership = staged.copy(number = "T4").command(week, op).patch!!.ticketNumbers as Field.Set
        assertEquals(listOf("WI#001", "WI#002", "T2", "T4"), membership.value)
        assertFails { start.copy(number = "1".repeat(253)).command(week, op) }
        val bare = sample(900, null, emptyList(), 2700)
        val pending = bare.draft().copy(number = "002").addNumber(bare)
        val refreshed = pending.refreshed(week, week.days.single())!!
        assertEquals(listOf("002"), refreshed.newNumbers)
        assertFails { refreshed.command(week, op) }
    }

    @Test fun concurrentAllocationCanBeKeptAfterClientSwitch() {
        val week = sample(900, null, emptyList(), 900)
        val draft = week.draft().selectProject(week, "r").copy(notes = "mine")
        val fresh = sample(900, null, listOf(TicketNumber("WI#001")), 900)
        val merged = draft.refreshed(fresh, fresh.days.single())!!
        assertEquals(listOf("WI#001"), merged.incompatibleTickets(fresh))
        assertFails { merged.command(fresh, op) }
        val kept = merged.keepSavedMembership().command(fresh, op)
        assertNull(kept.target)
        assertEquals(900L, kept.base.entries.single().seconds)
        assertEquals(DayPatch(notes = Field.Set("mine")), kept.patch)
        val removed = merged.copy(tickets = emptySet()).command(fresh, op)
        assertEquals("r", removed.target?.id)
        assertEquals(Field.Set(emptyList()), removed.patch?.ticketNumbers)
    }

    @Test fun deletionUsesSavedProjectAfterTentativeSwitch() {
        val week = sample(900, null, emptyList(), 900)
        val draft = week.draft().selectProject(week, "q")
        val confirmation = draft.keepSavedMembership().copy(deleting = true)
        val command = confirmation.command(week, op)
        assertEquals("p", confirmation.project)
        assertEquals(confirmation.project, command.project.id)
        assertNull(command.target)
        assertEquals(EditKind.DELETE, command.kind)
    }

    @Test fun gateOwnerChanges() {
        val gate = LoadGate()
        val first = gate.begin()
        val second = gate.begin()
        assertFalse(gate.current(first))
        assertTrue(gate.current(second))
        assertNull(Choices(emptyMap(), null).select(owner))
        val choices = Choices(mapOf(owner to "Dan", "s" to "Seb"), "s")
        assertEquals("s", choices.select("removed"))
        assertEquals(owner, choices.select(owner))
        assertFails { Choices.decode("""{"errors":[{}],"data":{}}""".encodeToByteArray()) }
    }

    @Test fun correctionsComparePairsAgainstTheSavedDay() {
        val week = sample(900, null, emptyList(), 3600, 3600, 900)
        val first = week.entries[0]
        val second = week.entries[1].copy(start = 37800)
        val third = week.entries[2].copy(start = 42300)
        val day = week.days.single().copy(entries = listOf(first, second, third))
        val draft = Draft.open(week, day, second)
        assertEquals(second.id, draft.copy(notes = "Notes").command(week, op).activity)
        assertEquals(EditKind.DELETE, draft.copy(deleting = true).command(week, op).kind)
        draft.copy(from = "10:45", until = "11:45").command(week, op)
        val problem = assertFailsWith<IllegalArgumentException> {
            draft.copy(from = "11:00", until = "12:00").command(week, op)
        }
        assertContains(problem.message!!, "11:45–12:00")
        assertContains(problem.message!!, third.id)
        assertFails { draft.copy(from = "10:15").command(week, op) }
        assertFails { Draft.open(week, day, null).copy(from = "10:00", until = "11:00").command(week, op) }
        assertEquals(week.entries.sumOf { it.seconds }, week.projectTotal("p"))
    }

    @Test fun boundaryChecksBothSidesAndRequiresUniqueParticipants() {
        val week = sample(900, null, emptyList(), 900, 1800, 900)
        val (a, b, c) = week.entries
        val day = week.days.single()
        fun move(rows: List<EntryBase>, until: String) = Draft.open(week, day.copy(entries = rows), a)
            .copy(boundary = true, until = until).command(week, op)
        val command = move(listOf(a,b), "10:30")
        assertEquals(b.id, command.right)
        assertEquals(a.id, command.activity)
        assertEquals(37800, command.boundary)
        val draft = Draft.open(week, day, a).copy(boundary = true, until = "10:30")
        assertNull(draft.refreshed(week, day.copy(entries = listOf(a, b.copy(id = "replacement")))))
        assertNull(draft.refreshed(week, day.copy(entries = listOf(a, b, c.copy(start = b.start)))))
        assertFails { move(listOf(a,b,c.copy(start = b.start)), "10:30") }
        assertFails { move(listOf(a,b,c.copy(start = a.start)), "10:30") }
        assertFails { move(listOf(a,b,c.copy(start = 36000, seconds = 2700)), "10:30") }
        assertFails { move(listOf(a,b), "10:16") }
        assertFails { move(listOf(a,b), "10:45") }
    }
}
