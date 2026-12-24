package timesheet

import kotlin.test.*
import timesheet.shared.WeekRequest

class SharedWeekTest {
    @Test fun readEmptyWeekAcrossYearBoundary() {
        val owner = "00000000-0000-0000-0000-000000000001"
        val request = WeekRequest(owner, "2026-12-28")
        val dates = listOf("2026-12-28", "2026-12-29", "2026-12-30", "2026-12-31",
            "2027-01-01", "2027-01-02", "2027-01-03")
        val days = dates.joinToString { """{"date":"$it","persisted":false,"revision":0,"activities":[]}""" }
        val response = """{"data":{"simple":{"timesheet_WeeklyEditor":{"typedWeek":{
            "owner":{"id":"$owner","revision":1,"name":"Dan","active":true,"incrementSeconds":900,"wholeMinutes":false,"recordsTimes":true},
            "clients":[],"projects":[],"tickets":[],"days":[$days]
        }}}}}"""
        val week = request.decode(response.encodeToByteArray())
        assertEquals(dates, ConnectedWeek(week, mapOf(owner to "Dan")).days.map { it.date })
        assertFails { request.decode(response.replace("2027-01-03", "2027-01-02").encodeToByteArray()) }
        assertFails { request.decode(response.replace(owner, owner.dropLast(1) + "2").encodeToByteArray()) }
        assertFails { request.decode(response.replace(",\"tickets\":[]", "").encodeToByteArray()) }
    }
}
