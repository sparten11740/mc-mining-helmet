// Builds one NeoForge node of the Stonecutter tree (versions/<minecraft>-neoforge); see stonecutter.gradle.kts.
plugins {
    `java-library`
    `maven-publish`
    id("net.neoforged.moddev")
}

// This build's own properties (Minecraft and loader versions); the tree's and the repository's are read in
// common.gradle.kts. Gradle 10 drops looking them up through parent projects implicitly.
fun prop(name: String) = property(name).toString()

val modId = parent!!.property("mod_id").toString()
val treeDir = parent!!.projectDir

apply(from = treeDir.resolve("common.gradle.kts"))

// Every jar lands in the root build/libs.
tasks.jar {
    destinationDirectory = rootProject.layout.buildDirectory.dir("libs")
}

// The GameTests (src/gametest), in a source set of their own that never reaches the jar and is loaded as part of the
// mod in development: ./gradlew runGameTestServer runs them headless, and check runs that.
val gametest = sourceSets.create("gametest") {
    compileClasspath += sourceSets.main.get().output
    runtimeClasspath += sourceSets.main.get().output
}

// Blockpilot in the client run, for tools/playtest.mjs, when asked for with -Pmininghelmet.blockpilot=<version>.
extra["blockpilotConfiguration"] = "runtimeClasspath"
apply(from = treeDir.resolve("blockpilot.gradle.kts"))

// Optional local mods for development runs.
val integrationJars = configurations.create("integrationJars") { isTransitive = false }
configurations.named("runtimeClasspath") { extendsFrom(integrationJars) }
configurations.named("gametestRuntimeClasspath") { extendsFrom(integrationJars) }
extra["integrationRuntime"] = "integrationJars"
// Curios, for the GameTests only.
extra["gametestRuntime"] = "gametestRuntimeOnly"
apply(from = treeDir.resolve("integrations.gradle.kts"))

neoForge {
    version = prop("neo_version")

    // Parameter names for the obfuscated releases up to 1.21.x; from 26.1 on the game ships with its own.
    if (hasProperty("parchment_mappings_version")) {
        parchment {
            minecraftVersion = prop("parchment_minecraft_version")
            mappingsVersion = prop("parchment_mappings_version")
        }
    }

    runs {
        register("client") {
            client()
        }
        register("server") {
            server()
        }
        register("gameTestServer") {
            type = "gameTestServer"
            sourceSet = gametest
            systemProperty("neoforge.enabledGameTestNamespaces", modId)
            @Suppress("UNCHECKED_CAST")
            (extra["gameTestProperties"] as Map<String, String>).forEach(::systemProperty)
        }
    }

    mods {
        register(modId) {
            sourceSet(sourceSets.main.get())
            sourceSet(gametest)
        }
    }
}
neoForge.addModdingDependenciesTo(gametest)
// The unit tests read Minecraft's directions and positions, without starting the game.
neoForge.addModdingDependenciesTo(sourceSets.test.get())
tasks.named("check") {
    dependsOn("runGameTestServer")
}

neoForge.ideSyncTask(tasks.named("generateModMetadata"))
