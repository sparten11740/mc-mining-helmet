package dev.mininghelmet.platform.fabric.client;

import dev.mininghelmet.MiningHelmet;
import dev.mininghelmet.client.LampClient;
import dev.mininghelmet.client.LampKey;
import dev.mininghelmet.client.VanillaPack;
import dev.mininghelmet.mc.Helmet;
import dev.mininghelmet.mc.ToggleLamp;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
//? if >=26.1 {
/*import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
*///?} else
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
//? if >=26.1 {
/*import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
*///?} else
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
//? if <1.21
/*import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;*/
//? if >=1.21.11 {
/*import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.resource.v1.pack.PackActivationType;
*///?} else {
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.ResourcePackActivationType;
//?}
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;

/** Fabric's client entry point is the only place that attaches the lamp on this loader. */
public final class FabricClientEntrypoint implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        //? if >=26.1 {
        /*KeyMappingHelper.registerKeyMapping(LampKey.KEY);
        *///?} else
        KeyBindingHelper.registerKeyBinding(LampKey.KEY);
        boolean luminel = FabricLoader.getInstance().isModLoaded("luminel");
        ClientTickEvents.END_CLIENT_TICK.register(client ->
            LampClient.tick(luminel, FabricClientEntrypoint::served, FabricClientEntrypoint::toggleLamp));
        //? if >=26.1 {
        /*CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES)
        *///?} else
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES)
            .register(FabricClientEntrypoint::fillTab);
        //? if <1.21.4
        GlowingGlass.register();
        ModContainer mod = FabricLoader.getInstance().getModContainer(MiningHelmet.MOD_ID).orElseThrow();
        //? if >=1.21.11 {
        /*ResourceLoader.registerBuiltinPack(VanillaPack.ID, mod, VanillaPack.NAME, PackActivationType.NORMAL);
        *///?} else {
        ResourceManagerHelper.registerBuiltinResourcePack(VanillaPack.ID, mod, VanillaPack.NAME,
            ResourcePackActivationType.NORMAL);
        //?}
    }

    /** A server without the mod throws out a player who takes a helmet, so they aren't listed there. */
    private static void fillTab(CreativeModeTab.Output tab) {
        if (served()) {
            Helmet.list(tab);
        }
    }

    private static boolean served() {
        //? if <1.21 {
        /*return ClientPlayNetworking.canSend(ToggleLamp.id());
        *///?} else
        return ClientPlayNetworking.canSend(ToggleLamp.TYPE);
    }

    private static void toggleLamp() {
        //? if <1.21 {
        /*ClientPlayNetworking.send(ToggleLamp.id(), PacketByteBufs.create());
        *///?} else
        ClientPlayNetworking.send(new ToggleLamp());
    }
}
