package dev.mininghelmet.platform.fabric;

import dev.mininghelmet.MiningHelmet;
import dev.mininghelmet.mc.HelmetItem;
import dev.mininghelmet.mc.ToggleLamp;
//? if <1.21.4
import dev.mininghelmet.mc.UpgradeRecipe;
import net.fabricmc.api.ModInitializer;
//? if >=26.1 {
/*import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
*///?} else
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
//? if >=1.21
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;

/** Fabric registers items immediately. */
public final class FabricEntrypoint implements ModInitializer {
    @Override
    public void onInitialize() {
        Item item = Registry.register(BuiltInRegistries.ITEM, HelmetItem.id(), HelmetItem.create());
        MiningHelmet.init("Fabric", () -> item);
        HelmetItem.likeLeather(item);
        //? if <1.21.4 {
        Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, MiningHelmet.MOD_ID + ":" + UpgradeRecipe.ID,
            UpgradeRecipe.SERIALIZER);
        //?}
        //? if >=26.1 {
        /*CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES)
            .register(entries -> entries.accept(item));
        *///?} else
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(tab -> tab.accept(item));
        //? if <1.21 {
        /*ServerPlayNetworking.registerGlobalReceiver(ToggleLamp.id(), (server, player, connection, buffer, reply) ->
            server.execute(() -> MiningHelmet.toggleLamp(player)));
        *///?} else {
        //? if >=26.1 {
        /*PayloadTypeRegistry.serverboundPlay().register(ToggleLamp.TYPE, ToggleLamp.CODEC);
        *///?} else
        PayloadTypeRegistry.playC2S().register(ToggleLamp.TYPE, ToggleLamp.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(ToggleLamp.TYPE,
            (payload, context) -> MiningHelmet.toggleLamp(context.player()));
        //?}
    }
}
