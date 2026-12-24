import com.fasterxml.jackson.databind.ObjectMapper
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

val json = ObjectMapper()

class DomainTest {
    private val c = Catalogue()
    private val a = fixture().getValue(first)
    private val b = fixture().getValue(second)

    @Test fun scope() {
        val late = Booking(tda1, 1425, 1)
        val early = Booking(tda2, 240, 3)
        val day = Day(fixture() + mapOf(id(11) to late, id(12) to early))
        val note = Edit(id(100), 0, mapOf(id(11) to late.copy(notes = "Done")))
        assertThrows<IllegalArgumentException> { day.apply(note, id(50)) }
        check(day.apply(note).status == "ACK" && day.rows[id(12)] == early)
        check(day.rows[id(11)]!!.end == 1440)
        check(day.rows[id(11)]!!.notes == resource("dan").sunday.activities.row(3)["notes"].asText())
    }

    @Test fun clientPrefixPatch() {
        c.saveClient(dsp, "Renamed", 1)
        check(c.clients.getValue(dsp).ticketPrefix == "WI#")
        c.saveClient(dsp, "Renamed", 2, " ab- ")
        check(c.clients.getValue(dsp).ticketPrefix == "AB-")
        c.saveClient(dsp, "Renamed", 3, null)
        check(c.clients.getValue(dsp).ticketPrefix == null)
        check(c.tickets.getValue(ticket).number == "WI#001")
    }

    @Test fun catalogue() {
        val aliases = mutableMapOf<String,String>()
        assertThrows<IllegalArgumentException> { c.confirm(aliases,id(31),"DSP",id(32),"TDA1",false) }
        assertThrows<IllegalArgumentException> { c.confirm(aliases,id(31),"ECP",id(32),"TDA1",true) }
        c.confirm(aliases,id(31)," dsp ",id(32),"TDA1",true)
        check(aliases == mapOf(id(31) to dsp,id(32) to tda1))
        val newProject = Project("New",id(40),3)
        assertThrows<IllegalArgumentException> { c.saveProject(id(41),newProject) }
        c.saveClient(id(40),"New client")
        c.saveProject(id(41),newProject)
        c.saveClient(id(40),"Renamed",1)
        assertThrows<IllegalArgumentException> { c.saveProject(id(41),newProject.copy(client=dsp),1) }
        check(c.projects[id(41)] == newProject)
        val day = Day(catalogue=c)
        val p = c.projects.getValue(tda1)
        c.saveProject(tda1,p.copy(active=false),1)
        check(c.palette.none { it.name == "TDA1" } && day.rows == fixture())
        c.saveProject(tda1,p,2)
        check(c.palette.first().name == "TDA1" && day.rows == fixture())
    }

    @Test fun tickets() {
        check(c.canonical(dsp, " wi#001 ") == ticket)
        assertThrows<IllegalArgumentException> { c.canonical("ECP", " wi#001 ") }
        check(c.canonical(dsp, "001") == "001")
        check(c.tickets.getValue("001").number == "001")
        assertThrows<IllegalArgumentException> { c.canonical(dsp,"WI#001","Different") }
        c.describe(ticket,1,"New","Detail")
        check(c.tickets[ticket]!!.summary == "New" && a.notes == "Design")
        assertThrows<IllegalArgumentException> { c.describe(ticket,1,null,null) }
        c.tickets[id(23)] = Ticket(dsp,"wi#001")
        assertThrows<IllegalArgumentException> { c.canonical(dsp,"WI#001") }
        check(a.patch("Changed").ticketNumbers == a.ticketNumbers)
        val unlinked = a.patch(a.notes,emptyList())
        check(unlinked.ticketNumbers.isEmpty() && !unlinked.ready(c) && unlinked.ticks == 4)
        check(a.ready(c) && a.copy(ticks=5).ready(c))
    }

    @Test fun overlap() {
        val d = Day(emptyMap())
        val web = Edit(id(51),0,mapOf(second to b.copy(start=630)))
        d.apply(Edit(id(50),0,mapOf(first to a)))
        val replicated = d.apply(web)
        check(replicated.status == "ACK" && d.apply(web) == replicated)
        check(d.rows[first] == a && d.rows[second]?.start == 630)
        check(d.apply(Edit(id(52),2,mapOf(second to b.copy(ticks=2)))).status == "ACK")
        val deletion = Edit(id(53),1,mapOf(first to null))
        d.apply(Edit(id(54),3,mapOf(first to a.copy(notes="Web"))))
        check(d.apply(deletion).status == "CONFLICT" && d.rows[first]!!.notes == "Web")
        d.apply(deletion.copy(op=id(55),base=4))
        check(first !in d.rows)
    }

    @Test fun boundary() {
        val d = Day(fixture() + (id(13) to Booking(tda1,360,1)))
        d.apply(Edit(id(60),0,mapOf(id(13) to Booking(tda1,360,1,"Morning"))))
        check(d.boundary(id(61),0,first,second,675).status == "ACK")
        check(d.rows[first]!!.end == 675 && d.rows[second]!!.start == 675 && d.rows[id(13)]!!.notes == "Morning")
        val before = d.rows
        check(d.boundary(id(62),2,first,second,720).status == "CONFLICT" && d.rows == before)
        assertThrows<IllegalArgumentException> { d.boundary(id(63),2,first,second,671) }
    }

    @Test fun transfer() {
        val d = Day()
        d.move(id(71),0,first,second,ticket)
        check(d.rows[second]!!.ticketNumbers == a.ticketNumbers && d.rows[second]!!.ready(c))
        check(d.rows[first]!!.ticketNumbers.isEmpty() && !d.rows[first]!!.ready(c))
        val duplicate = Day(fixture() + (second to b.copy(ticketNumbers=listOf(ticket))))
        check(duplicate.move(id(72),0,first,second,ticket).status == "CONFLICT" && duplicate.revision == 0)
        val concurrent = Day()
        val corrected = a.copy(ticketNumbers=emptyList())
        concurrent.apply(Edit(id(73),0,mapOf(first to corrected)))
        check(concurrent.move(id(74),0,first,second,ticket).status == "CONFLICT")
        check(concurrent.rows[first] == corrected && concurrent.rows[second] == b)
    }
}
