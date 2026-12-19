package dev.mininghelmet.platform.forgelike;

import dev.mininghelmet.MiningHelmet;
import dev.mininghelmet.mc.HelmetItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.Item;
//? if neoforge {
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
//?} else {
/*import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
*///?}

/** Both Forge loaders defer the item until the registry event. */
public final class ForgeRegistration {
    private ForgeRegistration() {
    }

    public static void init(String loader, IEventBus bus) {
        DeferredRegister<Item> items = DeferredRegister.create(Registries.ITEM, MiningHelmet.MOD_ID);
        MiningHelmet.init(loader, items.register(MiningHelmet.ITEM, HelmetItem::create));
        items.register(bus);
    }
}
