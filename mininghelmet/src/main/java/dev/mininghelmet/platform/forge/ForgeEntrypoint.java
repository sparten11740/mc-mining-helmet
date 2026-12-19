package dev.mininghelmet.platform.forge;

import dev.mininghelmet.MiningHelmet;
import dev.mininghelmet.client.Headlamp;
import dev.mininghelmet.platform.forgelike.ForgeRegistration;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;

/** The no-argument constructor also runs on NeoForge 47.1. */
@Mod(MiningHelmet.MOD_ID)
public final class ForgeEntrypoint {
    public ForgeEntrypoint() {
        ForgeRegistration.init("Forge", FMLJavaModLoadingContext.get().getModEventBus());
        if (FMLEnvironment.dist.isClient() && ModList.get().isLoaded("luminel")) {
            Client.register();
        }
    }

    /** Only the end of the client tick refreshes the light. */
    private static final class Client {
        static void register() {
            MinecraftForge.EVENT_BUS.addListener(Client::tick);
        }

        private static void tick(TickEvent.ClientTickEvent event) {
            if (event.phase == TickEvent.Phase.END) {
                Headlamp.tick();
            }
        }
    }
}
