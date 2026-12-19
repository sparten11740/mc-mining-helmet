package dev.mininghelmet.platform.neoforge;

import dev.mininghelmet.MiningHelmet;
import dev.mininghelmet.client.Headlamp;
import dev.mininghelmet.platform.forgelike.ForgeRegistration;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/** NeoForge supplies the mod bus and distribution to the constructor. */
@Mod(MiningHelmet.MOD_ID)
public final class NeoForgeEntrypoint {
    public NeoForgeEntrypoint(IEventBus modBus, Dist dist) {
        ForgeRegistration.init("NeoForge", modBus);
        if (dist.isClient() && ModList.get().isLoaded("luminel")) {
            Client.register();
        }
    }

    /** Keep client events outside the class loaded on dedicated servers. */
    private static final class Client {
        static void register() {
            NeoForge.EVENT_BUS.addListener(Client::tick);
        }

        private static void tick(ClientTickEvent.Post event) {
            Headlamp.tick();
        }
    }
}
