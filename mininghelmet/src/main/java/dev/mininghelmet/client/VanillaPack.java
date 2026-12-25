package dev.mininghelmet.client;

import dev.mininghelmet.MiningHelmet;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** The resource pack in the jar that makes the helmets look like the game's own. It is off until a player picks it. */
public final class VanillaPack {
    public static final ResourceLocation ID = MiningHelmet.id("vanilla");
    /** Where the jar holds it, which is also where Fabric looks for it by its name. */
    public static final String FOLDER = "resourcepacks/vanilla";
    public static final Component NAME = Component.translatable("pack.mininghelmet.vanilla");

    private VanillaPack() {
    }
}
