package com.danhaywood.timesheetapp

import java.time.LocalDate
import org.json.JSONArray
import org.json.JSONObject

// The confirmation screen owns only the catalogue projection of one verified response.
internal class SetupCatalogue(week: AndroidWeek) {
    val owner = week.owner
    val clients = week.clients
    val projects = week.projects
    val aliases = week.aliases
    val tickets = week.tickets
    val references = week.references.filter {
        it.record.substringBefore('/') in setOf("client", "project", "ticket")
    }

    // V1 uses business keys for relationships, even where working rows have local UUIDs.
    fun agreedValues(): Map<String, String> = buildMap {
        val codes = clients.associate { it.id to it.code }
        val names = aliases.groupBy({ it.projectId }, { it.alias })
        for (c in clients) putAll(c.client().snapshot())
        for (p in projects) {
            val values = JSONObject().put("code", p.code).put("name", p.name)
                .put("clientCode", codes.getValue(requireNotNull(p.clientId)))
                .put("argb", p.argb).put("position", p.position).put("active", p.active)
                .put("aliases", JSONArray(names[p.id].orEmpty()))
                .put("description", p.description ?: JSONObject.NULL)
            put("project/${p.code}", values.toString())
        }
        for (t in tickets) {
            val values = JSONObject().put("number", t.number).put("clientCode", codes.getValue(t.clientId))
                .put("title", if (t.nullTitle) JSONObject.NULL else t.title)
                .put("description", if (t.nullDescription) JSONObject.NULL else t.description)
            put("ticket/${t.number}", values.toString())
        }
    }
}

internal suspend fun checkCatalogue(
    origin: String, owners: Set<String>, date: LocalDate, transport: MobileTransport
) = readMobileWeek(origin, owners, date, transport) { SetupCatalogue(mapAndroidWeek(it)) }
