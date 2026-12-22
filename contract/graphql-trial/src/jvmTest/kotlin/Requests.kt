package trial

import com.apollographql.apollo.api.*
import com.apollographql.apollo.api.json.BufferedSinkJsonWriter
import okio.Buffer
import trial.type.Rich__trial_Correction__gqlv_input
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

class Requests {
    @Test fun documentsAndVariables() {
        fun snapshot(name: String, operation: Operation<*>) {
            val buffer = Buffer()
            operation.composeJsonRequest(BufferedSinkJsonWriter(buffer))
            val body = buffer.readUtf8() + "\n"
            val target = File("samples/$name.request.json")
            if (System.getenv("UPDATE_TRIAL_REQUESTS") == "true") target.writeText(body)
            assertEquals(target.readText(), body)
        }
        for ((name, suffix) in mapOf("dan" to "01", "seb" to "32", "andi" to "28")) {
            snapshot(name, TypedWeekQuery("00000000-0000-0000-0000-0000000000$suffix", "2026-12-14"))
        }
        snapshot("correct", CorrectMutation(Rich__trial_Correction__gqlv_input(id = Optional.Present("MEMENTO"))))
    }
}
