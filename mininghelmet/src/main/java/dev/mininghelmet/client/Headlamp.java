package dev.mininghelmet.client;

import dev.luminel.api.LitDrawing;
import dev.luminel.api.LitFrame;
import dev.luminel.api.LuminelApi;
import dev.mininghelmet.MiningHelmet;
import dev.mininghelmet.mc.Lamp;
import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4d;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/** The local player's lamp follows the wearer's eyes even in third person. */
final class Headlamp {
    private static final Beam BEAM = new Beam(Headlamp::pose);
    private static final Dust DUST = new Dust();
    /** Luminel keeps calling it for as long as the game runs. */
    private static final LitDrawing DRAWING = LuminelApi.drawAfterLights(Headlamp::drawDust);
    private static final double OWN_EYES = 0.5;

    private static float eyeHeight;
    private static float oldEyeHeight;
    private static boolean lit;
    private static int color;
    /** Whether the camera was away from the wearer's eyes in the last frame. */
    private static boolean outside;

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
        lit = on;
        color = on ? Lamp.light(MiningHelmet.headItem(player)) : Lamp.WARM;
        BEAM.tick(on, color);
        tickDust(player);
    }

    /** Shows as much dust as the player wants particles: all, half or none. */
    private static void tickDust(Player player) {
        float share = 1 - Minecraft.getInstance().options.particles().get().ordinal() / 2F;
        Matrix4d pose = new Matrix4d();
        if (!lit || share == 0 || !DRAWING.calledThisFrame() || !pose(1, pose)) {
            DUST.clear();
            return;
        }
        Vector3d lamp = lamp(pose);
        Vec3 from = new Vec3(lamp.x, lamp.y, lamp.z);
        // From the wearer's own eyes a wall hides what it keeps dark.
        Predicate<Vector3dc> reached = at -> !outside || player.level().clip(new ClipContext(from,
            new Vec3(at.x(), at.y(), at.z()), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, player)).getType()
            == HitResult.Type.MISS;
        DUST.tick(moving(player.level()), lamp, aim(pose), share, reached);
    }

    /** Whether the world runs, which it doesn't while the game is paused or its ticks are frozen. */
    private static boolean moving(Level level) {
        //? if >=1.21 {
        return !Minecraft.getInstance().isPaused() && level.tickRateManager().runsNormally();
        //?} else
        /*return !Minecraft.getInstance().isPaused();*/
    }

    private static void drawDust(LitFrame frame) {
        Matrix4d pose = new Matrix4d();
        if (lit && pose(frame.partialTick(), pose)) {
            Vector3d lamp = lamp(pose);
            outside = lamp.distance(frame.cameraX(), frame.cameraY(), frame.cameraZ()) > OWN_EYES;
            DUST.draw(frame, lamp, aim(pose), color);
        }
    }

    private static Vector3d lamp(Matrix4d pose) {
        return pose.transformPosition(new Vector3d(0, Beam.UP, Beam.FORWARD));
    }

    private static Vector3d aim(Matrix4d pose) {
        return pose.transformDirection(new Vector3d(0, 0, 1));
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
