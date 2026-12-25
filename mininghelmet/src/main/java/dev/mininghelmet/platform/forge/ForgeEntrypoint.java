package dev.mininghelmet.platform.forge;

import dev.mininghelmet.MiningHelmet;
import dev.mininghelmet.client.LampClient;
import dev.mininghelmet.client.LampKey;
import dev.mininghelmet.client.VanillaPack;
import dev.mininghelmet.mc.Helmet;
import dev.mininghelmet.mc.Lamp;
import dev.mininghelmet.mc.ToggleLamp;
import dev.mininghelmet.platform.forgelike.ForgeRegistration;
import java.nio.file.Path;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.AddPackFindersEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

/** The no-argument constructor also runs on NeoForge 47.1. */
@Mod(MiningHelmet.MOD_ID)
public final class ForgeEntrypoint {
    private static final String PROTOCOL = "1";
    /**
     * A client may join servers without the mod, where the lamp does nothing. A server with it needs clients to know
     * the items.
     */
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(ToggleLamp.id(), () -> PROTOCOL,
        NetworkRegistry.acceptMissingOr(PROTOCOL), PROTOCOL::equals);

    public ForgeEntrypoint() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ForgeRegistration.init("Forge", modBus);
        CHANNEL.messageBuilder(ToggleLamp.class, 0, NetworkDirection.PLAY_TO_SERVER)
            .encoder((message, buffer) -> { })
            .decoder(buffer -> new ToggleLamp())
            .consumerMainThread(ForgeEntrypoint::toggleLamp).add();
        if (FMLEnvironment.dist.isClient()) {
            Client.register(modBus);
        }
    }

    private static void toggleLamp(ToggleLamp message, Supplier<NetworkEvent.Context> context) {
        ServerPlayer player = context.get().getSender();
        if (player != null) {
            MiningHelmet.toggleLamp(player);
        }
    }

    /** Only the end of the client tick reads the key and refreshes the light. */
    private static final class Client {
        private static final boolean LUMINEL = ModList.get().isLoaded("luminel");

        static void register(IEventBus modBus) {
            ForgeRegistration.list(modBus, Client::served);
            modBus.addListener(Client::keys);
            modBus.addListener(Client::packs);
            modBus.addListener(Client::colors);
            MinecraftForge.EVENT_BUS.addListener(Client::tick);
        }

        private static void keys(RegisterKeyMappingsEvent event) {
            event.register(LampKey.KEY);
        }

        private static void packs(AddPackFindersEvent event) {
            if (event.getPackType() != PackType.CLIENT_RESOURCES) {
                return;
            }
            Path folder = ModList.get().getModFileById(MiningHelmet.MOD_ID).getFile()
                .findResource(VanillaPack.FOLDER);
            Pack pack = Pack.readMetaAndCreate(VanillaPack.ID.toString(), VanillaPack.NAME, false,
                id -> new PathPackResources(id, folder, true), PackType.CLIENT_RESOURCES, Pack.Position.TOP,
                PackSource.BUILT_IN);
            event.addRepositorySource(packs -> packs.accept(pack));
        }

        private static void colors(RegisterColorHandlersEvent.Item event) {
            event.register(Lamp::tint, Helmet.items());
        }

        private static void tick(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END) {
                return;
            }
            LampClient.tick(LUMINEL, Client::served, () -> CHANNEL.sendToServer(new ToggleLamp()));
        }

        private static boolean served() {
            ClientPacketListener connection = Minecraft.getInstance().getConnection();
            return connection != null && CHANNEL.isRemotePresent(connection.getConnection());
        }
    }
}
