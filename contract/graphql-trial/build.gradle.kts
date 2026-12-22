plugins {
    id("com.android.library") version "9.5.3" apply false
    kotlin("multiplatform") version "2.3.21"
    id("com.apollographql.apollo") version "4.3.3"
}

kotlin {
    jvm()
    @OptIn(org.jetbrains.kotlin.gradle.ExperimentalWasmDsl::class)
    wasmJs { nodejs() }
    sourceSets {
        commonMain.dependencies { api("com.apollographql.apollo:apollo-api:4.3.3") }
        commonTest.dependencies { implementation(kotlin("test")) }
    }
}

apollo {
    service("week") {
        packageName.set("trial")
        mapScalarToKotlinLong("Long")
        srcDir("src/main/graphql")
    }
}

// Embed the identical UTF-8 captures for JVM and Wasm without platform file APIs.
val embedResponses by tasks.registering {
    val captures = fileTree("samples") { include("*.response.json") }
    val dir = layout.buildDirectory.dir("generated/responses")
    inputs.files(captures)
    outputs.dir(dir)
    doLast {
        val entries = captures.sorted().joinToString(",\n") { file ->
            val name = file.name.substringBefore(".")
            val body = file.readText().replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("\n", "\\n").replace("$", "\\$")
            "    \"$name\" to \"$body\""
        }
        dir.get().file("Responses.kt").asFile.writeText("package trial\nval responses = mapOf(\n$entries\n)\n")
    }
}
kotlin.sourceSets.commonTest { kotlin.srcDir(embedResponses) }
