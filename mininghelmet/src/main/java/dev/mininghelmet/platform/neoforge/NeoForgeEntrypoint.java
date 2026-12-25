package dev.mininghelmet.platform.neoforge;

import dev.mininghelmet.MiningHelmet;
import dev.mininghelmet.client.LampClient;
import dev.mininghelmet.client.LampKey;
import dev.mininghelmet.client.VanillaPack;
//? if <1.21.4 {
import dev.mininghelmet.mc.Helmet;
import dev.mininghelmet.mc.Lamp;
//?}
import dev.mininghelmet.mc.ToggleLamp;
import dev.mininghelmet.platform.forgelike.ForgeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
//? if <1.21.4
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
//? if >=1.21.11
/*import net.neoforged.neoforge.client.network.ClientPacketDistributor;*/
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddPackFindersEvent;
//? if <1.21.11
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** NeoForge supplies the mod bus and distribution to the constructor. */
@Mod(MiningHelmet.MOD_ID)
public final class NeoForgeEntrypoint {
    private static final String PROTOCOL = "1";

    public NeoForgeEntrypoint(IEventBus modBus, Dist dist) {
        ForgeRegistration.init("NeoForge", modBus);
        modBus.addListener((RegisterPayloadHandlersEvent event) -> packets(event, dist));
        if (dist.isClient()) {
            Client.register(modBus);
        }
    }

    /**
     * A client may join servers without the mod, where the lamp does nothing. A server with it needs clients to know
     * the items.
     */
    private static void packets(RegisterPayloadHandlersEvent event, Dist dist) {
        PayloadRegistrar registrar = event.registrar(PROTOCOL);
        (dist.isClient() ? registrar.optional() : registrar).playToServer(ToggleLamp.TYPE, ToggleLamp.CODEC,
            (payload, context) -> MiningHelmet.toggleLamp(context.player()));
    }

    /** Keep client events outside the class loaded on dedicated servers. */
    private static final class Client {
        private static final boolean LUMINEL = ModList.get().isLoaded("luminel");

        static void register(IEventBus modBus) {
            ForgeRegistration.list(modBus, Client::served);
            modBus.addListener(Client::keys);
            modBus.addListener(Client::packs);
            //? if <1.21.4
            modBus.addListener(Client::colors);
            NeoForge.EVENT_BUS.addListener(Client::tick);
        }

        private static void keys(RegisterKeyMappingsEvent event) {
            event.register(LampKey.KEY);
        }

        private static void packs(AddPackFindersEvent event) {
            event.addPackFinders(MiningHelmet.id(VanillaPack.FOLDER), PackType.CLIENT_RESOURCES, VanillaPack.NAME,
                PackSource.BUILT_IN, false, Pack.Position.TOP);
        }

        //? if <1.21.4 {
        private static void colors(RegisterColorHandlersEvent.Item event) {
            event.register(Lamp::tint, Helmet.items());
        }
        //?}

        private static void tick(ClientTickEvent.Post event) {
            LampClient.tick(LUMINEL, Client::served, Client::toggleLamp);
        }

        private static boolean served() {
            ClientPacketListener connection = Minecraft.getInstance().getConnection();
            return connection != null && connection.hasChannel(ToggleLamp.TYPE);
        }

        private static void toggleLamp() {
            //? if >=1.21.11 {
            /*ClientPacketDistributor.sendToServer(new ToggleLamp());
            *///?} else
            PacketDistributor.sendToServer(new ToggleLamp());
        }
    }
}
