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

    public static ResourceLocation id() {
        //? if <1.21 {
        /*return new ResourceLocation(MiningHelmet.MOD_ID, "toggle_lamp");
        *///?} else
        return ResourceLocation.fromNamespaceAndPath(MiningHelmet.MOD_ID, "toggle_lamp");
    }
}
