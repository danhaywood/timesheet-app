plugins {
    kotlin("multiplatform") version "2.3.21"
    kotlin("plugin.serialization") version "2.3.21"
    id("com.apollographql.apollo") version "4.3.3"
}

// Independent IDE builds must not share Kotlin incremental caches or generated files.
gradle.parent?.let { parent ->
    layout.buildDirectory.set(parent.rootProject.layout.projectDirectory.dir("build/timesheet-shared"))
}

group = "com.danhaywood.timesheetapp"
version = "1.0"

kotlin {
    jvm {
        compilerOptions.jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_11)
    }
    @OptIn(org.jetbrains.kotlin.gradle.ExperimentalWasmDsl::class)
    wasmJs { nodejs() }
    sourceSets {
        commonMain.dependencies {
            api("com.apollographql.apollo:apollo-api:4.3.3")
            implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.8.1")
            implementation("org.jetbrains.kotlinx:kotlinx-datetime:0.7.1")
        }
        commonTest.dependencies { implementation(kotlin("test")) }
        jvmTest.dependencies { implementation("com.apollographql.apollo:apollo-ast:4.3.3") }
    }
}

apollo {
    service("week") {
        packageName.set("timesheet.shared.graphql")
        mapScalarToKotlinLong("Long")
        srcDir("../contract/graphql")
        schemaFile.set(file("../contract/graphql/schema.graphqls"))
    }
}

// Embed the same captured bytes and independent fixtures for both test runtimes.
val samples = fileTree("../contract/graphql/samples") { include("*.json") }
val weeks = fileTree("../contract/src/test/resources") { include("dan.json", "seb.json", "andi.json") }
val embedWeeks = tasks.register("embedWeeks") {
    val inputsToEmbed = samples + weeks
    val dir = layout.buildDirectory.dir("generated/weekTests")
    inputs.files(inputsToEmbed)
    outputs.dir(dir)
    doLast {
        val pairs = inputsToEmbed.sortedBy { it.name }.joinToString(",\n") {
            val value = it.readText().replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("\r", "\\r").replace("\n", "\\n").replace("$", "\\$")
            "    \"${it.name}\" to \"$value\""
        }
        dir.get().file("Samples.kt").asFile.writeText("package timesheet.shared\nval samples = mapOf(\n$pairs\n)\n")
    }
}
kotlin.sourceSets.commonTest { kotlin.srcDir(embedWeeks) }
