package dev.mininghelmet.mc;

import dev.mininghelmet.MiningHelmet;
import net.minecraft.resources.ResourceLocation;
//? if >=1.21 {
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
//?}

/** Asks the server to flip the lamp on the sender's own head. It carries nothing, so there is nothing to forge. */
//? if >=1.21 {
public record ToggleLamp() implements CustomPacketPayload {
    public static final Type<ToggleLamp> TYPE = new Type<>(id());
    public static final StreamCodec<ByteBuf, ToggleLamp> CODEC = StreamCodec.unit(new ToggleLamp());

    @Override
    public Type<ToggleLamp> type() {
        return TYPE;
    }
//?} else
/*public record ToggleLamp() {*/

    /**
     * A new name whenever the mod's items change, so no client offers items an older server can't read. Fabric
     * clients take that server for one without the mod. On Forge and NeoForge it turns them away.
     */
    private static final String PATH = "toggle_lamp_2";

    public static ResourceLocation id() {
        //? if <1.21 {
        /*return new ResourceLocation(MiningHelmet.MOD_ID, PATH);
        *///?} else
        return ResourceLocation.fromNamespaceAndPath(MiningHelmet.MOD_ID, PATH);
    }
}
