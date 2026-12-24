package dev.mininghelmet.platform.fabric;

import dev.mininghelmet.MiningHelmet;
import dev.mininghelmet.mc.Helmet;
import dev.mininghelmet.mc.ToggleLamp;
//? if <1.21.4
import dev.mininghelmet.mc.UpgradeRecipe;
import net.fabricmc.api.ModInitializer;
//? if >=1.21
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;

/** Fabric registers items immediately. */
public final class FabricEntrypoint implements ModInitializer {
    @Override
    public void onInitialize() {
        MiningHelmet.init("Fabric");
        for (Helmet helmet : Helmet.values()) {
            Registry.register(BuiltInRegistries.ITEM, helmet.id(), helmet.create());
        }
        Helmet.makeWashable();
        //? if <1.21.4 {
        Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, MiningHelmet.MOD_ID + ":" + UpgradeRecipe.ID,
            UpgradeRecipe.SERIALIZER);
        //?}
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
