plugins {
    id("net.fabricmc.fabric-loom") version "1.20.2"
}

loom {
    accessWidenerPath = file("src/main/resources/pulseline.accesswidener")
    mods { create("pulseline") { sourceSet(sourceSets["main"]) } }
}

fabricApi {
    configureTests {
        createSourceSet = true
        modId = "pulseline-gametest"
        enableGameTests = false
        enableClientGameTests = true
    }
}

fun prop(name: String) = providers.gradleProperty(name).get()

/** Output of a Git command, empty if it fails, for example without a repository. */
fun git(vararg arguments: String): String {
    val run = providers.exec {
        commandLine("git", *arguments)
        isIgnoreExitValue = true
    }
    return if (run.result.get().exitValue == 0) run.standardOutput.asText.get().trim() else ""
}

/** The tag GitHub is building for, otherwise null. */
val releaseTag = providers.environmentVariable("GITHUB_REF_NAME").orNull
    ?.takeIf { System.getenv("GITHUB_REF_TYPE") == "tag" }

// The version comes from the Git tag: v0.2.0 gives 0.2.0, three commits later 0.2.0+3.g1a2b3c4.
version = (releaseTag ?: git("describe", "--tags", "--match", "v[0-9]*")).removePrefix("v")
    .replace(Regex("""-(\d+)-(g[0-9a-f]+)$"""), "+$1.$2").ifEmpty { "0.0.0" }
if (releaseTag != null) {
    require(Regex("""\d+\.\d+\.\d+(-rc[.\d]*)?""", RegexOption.IGNORE_CASE).matches(version.toString())) {
        "Tag $releaseTag must look like v1.2.3 or v1.2.3-RC"
    }
}

repositories {
    mavenLocal { content { includeGroup("me.tinyoverflow") } }
}

dependencies {
    minecraft("com.mojang:minecraft:${prop("minecraft_version")}")
    implementation("net.fabricmc:fabric-loader:${prop("loader_version")}")
    implementation("net.fabricmc.fabric-api:fabric-api:${prop("fabric_api_version")}")

    val bookbinder = "me.tinyoverflow:bookbinder:${prop("bookbinder_version")}"
    implementation(bookbinder)
    include(bookbinder)

    testImplementation("org.junit.jupiter:junit-jupiter:5.13.4")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

java {
    withSourcesJar()
    sourceCompatibility = JavaVersion.VERSION_25
    targetCompatibility = JavaVersion.VERSION_25
}

tasks.withType<JavaCompile>().configureEach {
    options.release = 25
    options.encoding = "UTF-8"
}

tasks.processResources {
    val version = project.version.toString()
    val bookbinder = prop("bookbinder_version")
    inputs.property("version", version)
    inputs.property("bookbinder", bookbinder)
    filesMatching("fabric.mod.json") { expand("version" to version, "bookbinder" to bookbinder) }
}

tasks.jar { from("COPYING", "COPYING.LESSER") }

tasks.test { useJUnitPlatform() }
