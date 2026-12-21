import com.fasterxml.jackson.databind.node.ObjectNode
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.time.LocalDate

// Reuse Dan's quarter-hour reference model, keeping field presence until the patch is applied.
private fun Day.correct(op: String, activity: String, patch: ObjectNode): Outcome {
    val old = rows.getValue(activity)
    val project = patch["projectId"]?.textValue() ?: old.project
    if (project != old.project) require(catalogue.projects.getValue(project).active)
    val notes = if (patch.has("notes")) patch["notes"].textValue() else old.notes
    val membership = if (patch.has("links")) patch.rows("links").map {
        Link(it.uuid, it.required("ticketId").asText())
    } else null
    val updated = old.patch(notes, membership).copy(project = project)
    return apply(Edit(op, revision, mapOf(activity to updated)))
}

private data class LocalReferences(
    val draft: Set<String> = emptySet(),
    val undo: Set<String> = emptySet(),
    val redo: Set<String> = emptySet()
) {
    fun protects(id: String) = id in draft || id in undo || id in redo
}

// Server state covers every date, independently of the week displayed on the phone.
private class TicketDirectory(val catalogue: Catalogue, val allDays: Map<LocalDate, Rows>) {
    fun delete(id: String, local: LocalReferences): Boolean {
        if (local.protects(id)) return false
        if (allDays.values.any { rows -> rows.values.any { row -> row.links.any { it.ticketId == id } } })
            return false
        return catalogue.tickets.remove(id) != null
    }
}

class WeekEditsTest {
    @Test fun correctProject() {
        val day = Day()
        val catalogue = day.catalogue
        val original = day.rows.getValue(first)
        val ecp = id(10)
        val project = id(33)
        catalogue.saveProject(project, Project("BA-CM", ecp, 3))
        val patch = json.createObjectNode().put("projectId", tda2)
        check(day.correct(id(101), first, patch).status == "ACK")
        check(day.revision == 1 && day.rows.getValue(first) == original.copy(project = tda2))
        val before = day.rows
        patch.put("projectId", project).putNull("notes")
        check(day.correct(id(102), first, patch).status == "CONFLICT")
        check(day.rows == before && day.revision == 1)
        val current = catalogue.projects.getValue(tda2)
        assertThrows<IllegalArgumentException> {
            catalogue.saveProject(tda2, current.copy(client = ecp), current.revision)
        }
        check(catalogue.projects.getValue(tda2) == current)
    }

    @Test fun preserveMoveAndClear() {
        val catalogue = Catalogue()
        val other = catalogue.canonical(id(35), dsp, "001")
        val links = listOf(Link(id(8), ticket, 3), Link(id(9), other, 1))
        val hour = fixture().getValue(first).copy(links = links)
        val destination = Booking(tda2, 660, 3)
        val day = Day(mapOf(first to hour, second to destination), catalogue)
        check(hour.ready(catalogue) && !destination.ready(catalogue))
        val patch = json.createObjectNode().putNull("notes")
        check(day.correct(id(103), first, patch).status == "ACK")
        check(day.rows.getValue(first) == hour.copy(notes = null))
        check(day.rows.getValue(first).links.map { it.ticks!! * 900 } == listOf(2700, 900))
        check(day.move(id(104), 1, first, second, id(8)).status == "ACK")
        val source = day.rows.getValue(first)
        val target = day.rows.getValue(second)
        check(day.revision == 2 && source.links == links.drop(1) && target.links == links.take(1))
        check(!source.ready(catalogue) && target.ready(catalogue))
        val clear = json.createObjectNode().apply { putArray("links") }
        check(day.correct(id(105), first, clear).status == "ACK")
        check(day.rows.getValue(first) == source.copy(links = emptyList()))
        check(day.rows.getValue(second) == target && !day.rows.getValue(first).ready(catalogue))
    }

    @Test fun protectDeletion() {
        val catalogue = Catalogue()
        val directory = TicketDirectory(catalogue, mapOf(date to emptyMap(), date.minusWeeks(2) to fixture()))
        check(!directory.delete(ticket, LocalReferences()))
        check(ticket in catalogue.tickets && directory.allDays.getValue(date.minusWeeks(2)) == fixture())
        val unused = catalogue.canonical(id(35), dsp, "001")
        val references = setOf(unused)
        for (local in listOf(LocalReferences(draft = references), LocalReferences(undo = references),
            LocalReferences(redo = references))) {
            check(!directory.delete(unused, local) && unused in catalogue.tickets)
        }
        check(directory.delete(unused, LocalReferences()) && unused !in catalogue.tickets)
    }
}
