package dev.mininghelmet.platform.fabric;

import dev.mininghelmet.MiningHelmet;
import dev.mininghelmet.mc.HelmetItem;
import net.fabricmc.api.ModInitializer;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;

/** Fabric registers items immediately. */
public final class FabricEntrypoint implements ModInitializer {
    @Override
    public void onInitialize() {
        Item item = Registry.register(BuiltInRegistries.ITEM, HelmetItem.id(), HelmetItem.create());
        MiningHelmet.init("Fabric", () -> item);
    }
}
