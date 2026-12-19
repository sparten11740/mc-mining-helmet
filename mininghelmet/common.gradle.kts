// What every node's build does alike: its identity, Java, license files and tests, and its maven coordinates. The
// loader's own build script applies this and keeps what only that loader needs.
val modId = parent!!.property("mod_id").toString()
val modVersion = parent!!.property("mod_version").toString()
val minecraft = property("minecraft_version").toString()
val loader = name.substringAfterLast('-')

version = "$modVersion+$minecraft-$loader"
group = parent!!.property("mod_group_id").toString()

the<BasePluginExtension>().archivesName = modId

the<JavaPluginExtension>().toolchain.languageVersion =
    JavaLanguageVersion.of(property("java_version").toString().toInt())

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
}

// Both licenses, named so they can't clash with another jar's.
tasks.named<Jar>("jar") {
    from(rootProject.files("LICENSE-APACHE", "LICENSE-MIT")) { rename { "${it}_$modId" } }
}

dependencies {
    "testImplementation"(platform("org.junit:junit-bom:5.11.4"))
    "testImplementation"("org.junit.jupiter:junit-jupiter")
    "testRuntimeOnly"("org.junit.platform:junit-platform-launcher")
}

val played = layout.buildDirectory.file("gametest/played").get().asFile
extra["gameTestProperties"] = mapOf(
    "mininghelmet.played" to played.path,
)
// A GameTest run fails unless its tests left word that they played: a game that never started, or stopped as its mods
// loaded, ends its run without playing a test, and some loaders call that a success.
tasks.matching { it.name == "runGameTestServer" || it.name == "runGameTest" }.configureEach {
    doFirst { played.delete() }
    doLast {
        if (!played.exists()) {
            throw GradleException("The GameTests never played: the game did not start, or stopped as mods loaded")
        }
    }
}
// Compile only this loader's adapters. Forge and NeoForge also share the deferred registration code.
val platformHalves = mapOf(
    "fabric" to setOf("fabric"),
    "neoforge" to setOf("neoforge", "forgelike"),
    "forge" to setOf("forge", "forgelike"),
)
val otherLoaders = (platformHalves.values.flatten().toSet() - platformHalves.getValue(loader))
    .map { "dev/mininghelmet/platform/$it/**" }
val treeDir = parent!!.projectDir
// Select recipes, item definitions and test structures matching the node's data format.
val dataFormat = property("data_format").toString()
val sourceSets = the<SourceSetContainer>()
sourceSets.named("main") {
    java.exclude(otherLoaders)
    resources.srcDir(treeDir.resolve("src/generated/$dataFormat"))
}
sourceSets.matching { it.name == "gametest" }.all {
    java.exclude(otherLoaders)
    resources.srcDir(treeDir.resolve("src/gametest/generated/$dataFormat"))
}
// The classes that override Minecraft's for this node's range of versions: one tree per range.
apply(from = treeDir.resolve("version-sources.gradle.kts"))

repositories {
    mavenCentral()
}

// The oldest Luminel the metadata accepts: the node's own where it names one, as
// Luminel came to its Minecraft later, else the API version.
val luminelMinVersion = (findProperty("luminel_min_version") ?: parent!!.property("luminel_api_version")).toString()
// The mod's own properties, which every loader's metadata template takes beside its loader's own.
extra["modMetadata"] = mapOf(
    "mod_id" to modId,
    "mod_name" to parent!!.property("mod_name").toString(),
    "mod_version" to modVersion,
    "mod_license" to rootProject.property("mod_license").toString(),
    "luminel_min_version" to luminelMinVersion,
)

tasks.named<Test>("test") {
    useJUnitPlatform()
    systemProperty("mininghelmet.project", treeDir.path)
    inputs.files(
        fileTree(treeDir.resolve("src")) { include("**/*.java") },
        treeDir.resolve("stonecutter.gradle.kts"),
        rootProject.file("settings.gradle.kts"),
    ).withPropertyName("sources").withPathSensitivity(PathSensitivity.RELATIVE)
}

// Local publication coordinates for development. dev.mininghelmet:mininghelmet-<loader>:<version>+<minecraft>.
pluginManager.withPlugin("maven-publish") {
    configure<PublishingExtension> {
        publications {
            register<MavenPublication>("mod") {
                artifactId = "$modId-$loader"
                version = "$modVersion+$minecraft"
                from(components["java"])
            }
        }
    }
}
