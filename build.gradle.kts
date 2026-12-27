plugins {
    id("net.fabricmc.fabric-loom") version "1.20.2"
    id("com.modrinth.minotaur") version "2.10.0"
}

// Version, changelog and Modrinth, the same for all mods. Uses the folder next to this one if it is there.
val common = file("../common/gradle").takeIf { it.isDirectory }?.path
    ?: "https://raw.githubusercontent.com/tinyoverflow/minecraft-mod-common/${providers.gradleProperty("common_version").get()}/gradle"
apply(from = "$common/mod.gradle")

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
