package dev.mininghelmet.client;

import dev.luminel.api.LuminelApi;
import dev.mininghelmet.MiningHelmet;
import dev.mininghelmet.mc.Lamp;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4d;

/** The local player's lamp follows the wearer's eyes even in third person. */
final class Headlamp {
    private static final Beam BEAM = new Beam(Headlamp::pose);

    private static float eyeHeight;
    private static float oldEyeHeight;

    private Headlamp() {
    }

    /** Whether Luminel can draw now. Under a shader pack it doesn't know, it usually can't. */
    static boolean draws() {
        return LuminelApi.drawing();
    }

    /** Follows the player, who may be null while the lamp is off. */
    static void tick(Player player, boolean on) {
        if (player != null) {
            easeEyes(player);
        }
        BEAM.tick(on, on ? Lamp.light(MiningHelmet.headItem(player)) : Lamp.WARM);
    }

    /** Follows a crouch or a crawl as gently as the first-person camera does, half the way each tick. */
    private static void easeEyes(Player player) {
        oldEyeHeight = eyeHeight;
        eyeHeight += (player.getEyeHeight() - eyeHeight) * 0.5F;
    }

    private static boolean pose(float partialTick, Matrix4d transform) {
        Player player = Minecraft.getInstance().player;
        if (player == null) {
            return false;
        }
        Vec3 eye = player.getEyePosition(partialTick);
        double eased = eye.y - player.getEyeHeight() + Mth.lerp(partialTick, oldEyeHeight, eyeHeight);
        transform.translation(eye.x, eased, eye.z)
            .rotateY(Math.toRadians(-player.getViewYRot(partialTick)))
            .rotateX(Math.toRadians(player.getViewXRot(partialTick)));
        return true;
    }
}
