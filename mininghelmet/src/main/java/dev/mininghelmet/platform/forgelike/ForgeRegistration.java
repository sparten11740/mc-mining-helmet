package dev.mininghelmet.platform.forgelike;

import dev.mininghelmet.MiningHelmet;
import dev.mininghelmet.mc.HelmetItem;
//? if <1.21.4
import dev.mininghelmet.mc.UpgradeRecipe;
import java.util.function.BooleanSupplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
//? if <1.21.4
import net.minecraft.world.item.crafting.RecipeSerializer;
//? if neoforge {
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
//?} else {
/*import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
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
        //? if <1.21.4 {
        DeferredRegister<RecipeSerializer<?>> recipes =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, MiningHelmet.MOD_ID);
        recipes.register(UpgradeRecipe.ID, () -> UpgradeRecipe.SERIALIZER);
        recipes.register(bus);
        //?}
        bus.addListener(ForgeRegistration::setUp);
    }

    /**
     * Lists the helmet in the creative inventory. A server without the mod throws out a player who takes it, so it
     * isn't listed there.
     *
     * @param served whether the server has this mod
     */
    public static void list(IEventBus bus, BooleanSupplier served) {
        bus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES && served.getAsBoolean()) {
                event.accept(MiningHelmet.item());
            }
        });
    }

    /** The cauldron's and dispenser's maps are shared, so they change on the main thread. */
    private static void setUp(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> HelmetItem.likeLeather(MiningHelmet.item()));
    }
}
