// Builds the Forge node of the Stonecutter tree (versions/1.20.1-forge), with ModDevGradle's legacyforge plugin; see
// stonecutter.gradle.kts. Its jar also runs on NeoForge 47.1.
plugins {
    `java-library`
    `maven-publish`
    id("net.neoforged.moddev.legacyforge")
}

// This build's own properties (Minecraft and loader versions); the tree's and the repository's are read in
// common.gradle.kts. Gradle 10 drops looking them up through parent projects implicitly.
fun prop(name: String) = property(name).toString()

val modId = parent!!.property("mod_id").toString()
val minecraft = prop("minecraft_version")
val treeDir = parent!!.projectDir

apply(from = treeDir.resolve("common.gradle.kts"))

// Forge 1.20.1 runs on SRG names: the jar the game loads is the reobfuscated one, which lands in the root build/libs
// beside every other node's; the Mojang-named jar it is made from stays in this node's build/devlibs.
// The plugin adds the reobfuscating task only once Forge is set below, so it is configured when it appears.
tasks.matching { it.name == "reobfJar" }.configureEach {
    (this as Jar).destinationDirectory = rootProject.layout.buildDirectory.dir("libs")
}

// The GameTests (src/gametest), in a source set of their own that never reaches the jar and is loaded as part of the
// mod in development: ./gradlew runGameTestServer runs them headless, and check runs that.
val gametest = sourceSets.create("gametest") {
    compileClasspath += sourceSets.main.get().output
    runtimeClasspath += sourceSets.main.get().output
}

// Blockpilot in the client run, for tools/playtest.mjs, when asked for: remapped from its SRG names to the development
// names, as legacyforge's mod configurations do.
extra["blockpilotConfiguration"] = "modRuntimeOnly"
apply(from = treeDir.resolve("blockpilot.gradle.kts"))

// Optional local mods for development runs.
extra["integrationRuntime"] = "modRuntimeOnly"
// Curios, for the GameTests only.
obfuscation.createRemappingConfiguration(configurations.getByName("gametestRuntimeOnly"))
extra["gametestRuntime"] = "modGametestRuntimeOnly"
apply(from = treeDir.resolve("integrations.gradle.kts"))

legacyForge {
    version = "$minecraft-${prop("forge_version")}"

    parchment {
        minecraftVersion = prop("parchment_minecraft_version")
        mappingsVersion = prop("parchment_mappings_version")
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
            systemProperty("forge.enabledGameTestNamespaces", modId)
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
legacyForge.addModdingDependenciesTo(gametest)
// The unit tests read Minecraft's directions and positions, without starting the game.
legacyForge.addModdingDependenciesTo(sourceSets.test.get())
tasks.named("check") {
    dependsOn("runGameTestServer")
}

legacyForge.ideSyncTask(tasks.named("generateModMetadata"))

// Forge finds the mixins by the manifest, and the game's SRG names for them in the refmap.
mixin {
    add(sourceSets.main.get(), "$modId.refmap.json")
    config("$modId.mixins.json")
}
dependencies {
    annotationProcessor("org.spongepowered:mixin:0.8.5:processor")
}
tasks.jar {
    manifest.attributes("MixinConfigs" to "$modId.mixins.json")
}
