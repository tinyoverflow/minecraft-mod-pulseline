plugins {
    id("net.fabricmc.fabric-loom") version "1.20.2"
    id("com.modrinth.minotaur") version "2.10.0"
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

/** Changes since the last tag, from the commits. A full version counts from the last full version, not from its RC. */
fun changelog(): String {
    val skipped = if ("-" in version.toString()) arrayOf() else arrayOf("--exclude", "*-*")
    val start = if (releaseTag == null) "HEAD" else "HEAD^"
    val previous = git("describe", "--tags", "--abbrev=0", "--match", "v[0-9]*", *skipped, start)
    if (previous.isEmpty()) return "The first version. [What Pulseline can do](https://github.com/tinyoverflow/minecraft-mod-pulseline#readme)"
    val range = "$previous..HEAD"
    // Nobody has seen what was taken back before the release.
    val reverted = Regex("""This reverts commit (\w{40})""").findAll(git("log", "--format=%b", range)).map { it.groupValues[1] }.toSet()
    val commits = git("log", "--reverse", "--no-merges", "--format=%H %s", range).lines()
        .filter { it.substringBefore(' ') !in reverted }.map { it.substringAfter(' ') }

    val pattern = Regex("""(\w+)(?:\([^)]*\))?(!)?: (.+)""")
    val repository = "https://github.com/tinyoverflow/minecraft-mod-pulseline"
    val sections = listOf("feat" to "Added", "fix" to "Fixed", "perf" to "Improved").mapNotNull { (type, title) ->
        commits.mapNotNull { pattern.matchEntire(it)?.destructured }
            .filter { (found) -> found == type }
            .map { (_, breaking, text) ->
                val linked = text.replaceFirstChar(Char::uppercase).replace(Regex("""\(#(\d+)\)"""), "([#$1]($repository/pull/$1))")
                "- " + (if (breaking.isEmpty()) "" else "**Breaking:** ") + linked
            }
            .takeIf { it.isNotEmpty() }?.joinToString("\n", "### $title\n\n")
    }
    val link = if (releaseTag == null) emptyList() else listOf("[All changes]($repository/compare/$previous...$releaseTag)")
    return (sections.ifEmpty { listOf("No changes to the mod itself.") } + link).joinToString("\n\n")
}

tasks.register("changelog") {
    group = "publishing"
    description = "Writes the changes since the last tag to build/changelog.md."
    val text = provider { changelog() }
    val target = layout.buildDirectory.file("changelog.md")
    inputs.property("text", text)
    outputs.file(target)
    outputs.upToDateWhen { false }
    doLast {
        target.get().asFile.writeText(text.get() + "\n")
        println(text.get())
    }
}

modrinth {
    // The plugin wants both even when only trying.
    val dryRunValue = providers.gradleProperty("modrinthDebug").map { "dry-run" }
    token = providers.environmentVariable("MODRINTH_TOKEN").orElse(dryRunValue)
    projectId = providers.environmentVariable("MODRINTH_PROJECT_ID").orElse(dryRunValue)
    versionNumber = project.version.toString()
    versionName = "Pulseline ${project.version}"
    // 0.x and versions like 1.0.0-RC or 1.0.0-rc.2 are betas.
    versionType = version.toString().let {
        if (it.startsWith("0.") || Regex("""-rc[.\d]*$""", RegexOption.IGNORE_CASE).containsMatchIn(it)) "beta" else "release"
    }
    changelog = provider { changelog() }
    uploadFile.set(tasks.jar)
    gameVersions.add(prop("minecraft_version"))
    loaders.add("fabric")
    environment = "client_only"
    // What comes after the mark is only for developers.
    syncBodyFrom = provider { file("README.md").readText().substringBefore("<!-- modrinth:end -->").trim() }
    // Try it without uploading: ./gradlew modrinth -PmodrinthDebug
    debugMode = providers.gradleProperty("modrinthDebug").isPresent
    dependencies {
        required.project("fabric-api")
    }
}

apply(from = "gradle/modrinth-page.gradle")
