package dev.mininghelmet.platform.fabric.client;

import dev.mininghelmet.client.Headlamp;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;

/** Fabric's client entry point is the only place that attaches the lamp on this loader. */
public final class FabricClientEntrypoint implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        if (FabricLoader.getInstance().isModLoaded("luminel")) {
            ClientTickEvents.END_CLIENT_TICK.register(client -> Headlamp.tick());
        }
    }
}
