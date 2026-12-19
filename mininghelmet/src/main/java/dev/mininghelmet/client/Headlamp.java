package dev.mininghelmet.client;

import dev.mininghelmet.MiningHelmet;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4d;

/** The local player's lamp follows the wearer's eyes even in third person. */
public final class Headlamp {
    private static final Beam BEAM = new Beam(Headlamp::pose);

    private Headlamp() {
    }

    public static void tick() {
        Player player = Minecraft.getInstance().player;
        BEAM.tick(player != null && !player.isSpectator() && player.isAlive() && MiningHelmet.wornBy(player));
    }

    private static boolean pose(float partialTick, Matrix4d transform) {
        Player player = Minecraft.getInstance().player;
        if (player == null) {
            return false;
        }
        Vec3 eye = player.getEyePosition(partialTick);
        transform.translation(eye.x, eye.y, eye.z)
            .rotateY(Math.toRadians(-player.getViewYRot(partialTick)))
            .rotateX(Math.toRadians(player.getViewXRot(partialTick)));
        return true;
    }
}
