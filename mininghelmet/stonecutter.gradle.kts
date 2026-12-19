plugins {
    id("dev.kikugie.stonecutter")
}

// The node the IDE shows and runs; switch with the "Set active project to ..." tasks, and back before committing.
stonecutter active "1.21.1-neoforge"

stonecutter parameters {
    // `//? if fabric`, `//? if neoforge` and `//? if forge` in the sources, from the loader half of the node's name,
    // and `//? if forgelike` for what Forge and NeoForge share.
    val loader = current.project.substringAfterLast('-')
    constants.match(loader, "fabric", "neoforge", "forge")
    constants["forgelike"] = loader == "forge" || loader == "neoforge"

    fun rename(since: String, from: String, to: String) =
        replacements.string(current.parsed >= since) { replace(from, to) }

    rename("1.21.11", "resources.ResourceLocation;", "resources.Identifier;")
    rename("1.21.11", "ResourceLocation ", "Identifier ")
    rename("1.21.11", "ResourceLocation.", "Identifier.")
}
