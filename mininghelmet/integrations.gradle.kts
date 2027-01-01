// Only the client needs the implementation. Keep the API out of the shipped jar.
val luminelVersion = parent!!.property("luminel_api_version").toString()
dependencies {
    add("compileOnly", "dev.luminel:luminel-api:$luminelVersion")
    add("testImplementation", "dev.luminel:luminel-api-testkit:$luminelVersion")
}

// Curios adds slots to wear things in, on Forge and NeoForge. Only the GameTests run with it.
findProperty("curios_version")?.let { version ->
    repositories {
        exclusiveContent {
            forRepository { maven("https://maven.theillusivec4.top/") { name = "Curios" } }
            filter { includeGroup("top.theillusivec4.curios") }
        }
    }
    val curios = "top.theillusivec4.curios:curios-${name.substringAfterLast('-')}:$version"
    val gametestRuntime = extra["gametestRuntime"].toString()
    dependencies {
        add("compileOnly", "$curios:api")
        add("gametestCompileOnly", "$curios:api")
        add(gametestRuntime, curios)
    }
}

// Pass absolute local jar paths only to the node being launched. Older loaders remap them for development.
val runtimeConfiguration = extra["integrationRuntime"].toString()
val runModsHere = gradle.startParameter.taskNames.any { it.startsWith("${project.path}:") }
val runMods = findProperty("mininghelmet.runMods")?.toString().orEmpty().split(",").map { it.trim() }
    .filter { it.isNotEmpty() && runModsHere }
val localMods = runMods.map { file(it) }
if (localMods.isNotEmpty()) {
    repositories {
        exclusiveContent {
            forRepository {
                flatDir {
                    name = "Local mods"
                    dirs(localMods.map { it.parentFile })
                }
            }
            filter { includeGroup("mininghelmet.local") }
        }
    }
}
// A local jar's version: the first 16 hex digits of the SHA-256 of what it holds. Loom keeps a mod's remap by its name
// and version, so a jar built again under the same file name, versioned alike, ran the first one's remap: old code
// under the new build's name, on 1.20.1 and Fabric up to 1.21.11 (26 Nov 2026).
fun heldVersion(jar: File) = java.security.MessageDigest.getInstance("SHA-256").digest(jar.readBytes())
    .joinToString("") { "%02x".format(it) }.take(16)
for (jar in localMods) {
    val notation = "mininghelmet.local:${jar.nameWithoutExtension}:${heldVersion(jar)}"
    dependencies { add(runtimeConfiguration, notation) { isTransitive = false } }
}
