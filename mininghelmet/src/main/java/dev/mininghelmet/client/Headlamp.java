package dev.mininghelmet.client;

import dev.luminel.api.LitDrawing;
import dev.luminel.api.LitFrame;
import dev.luminel.api.LuminelApi;
import dev.mininghelmet.MiningHelmet;
import dev.mininghelmet.mc.Lamp;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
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

/** Each client follows the helmets it sees in Minecraft's equipment updates. */
final class Headlamp {
    /** A respawn can replace the player object without changing its UUID or entity ID. */
    private static final Map<Player, Headlamp> ACTIVE = new IdentityHashMap<>();
    /** Draw in tick order so the local lamp gets first use of the frame's shared quad budget. */
    private static final List<Headlamp> WITH_DUST = new ArrayList<>();
    private static final LitDrawing DRAWING = LuminelApi.drawAfterLights(Headlamp::drawDust);

    private final Player wearer;
    private final Beam beam;
    private final Dust dust;
    private float eyeHeight;
    private float oldEyeHeight;
    private int color;
    private boolean seen;

    private Headlamp(Player wearer, boolean local) {
        this.wearer = wearer;
        beam = new Beam(wearer.level(), this::pose, local);
        dust = new Dust(local);
        eyeHeight = wearer.getEyeHeight();
    }

    /** Whether Luminel can draw now. Under a shader pack it doesn't know, it usually can't. */
    static boolean draws() {
        return LuminelApi.drawing();
    }

    /** A null viewer also covers connections where the server doesn't have the mod. */
    static void tick(Player viewer, boolean ownLamp) {
        WITH_DUST.clear();
        if (viewer != null) {
            float share = 1 - Minecraft.getInstance().options.particles().get().ordinal() / 2F;
            if (ownLamp) {
                follow(viewer, true, share);
            }
            List<Player> others = NearbyLamps.find(viewer, viewer.level().players());
            for (int i = 0; i < others.size(); i++) {
                Player other = others.get(i);
                follow(other, false, NearbyLamps.showDust(viewer, other, i) ? share : 0);
            }
        }
        ACTIVE.values().removeIf(Headlamp::retireIfMissing);
    }

    private static void follow(Player player, boolean local, float share) {
        Headlamp lamp = ACTIVE.computeIfAbsent(player, wearer -> new Headlamp(wearer, local));
        lamp.seen = true;
        lamp.easeEyes();
        lamp.color = Lamp.light(MiningHelmet.headItem(player));
        boolean outside = !lamp.behindEyes();
        lamp.beam.shine(lamp.color, outside);
        lamp.tickDust(share, outside);
    }

    /** Whether the camera looks through the wearer's eyes, where the beam in the air would only fog the view. */
    private boolean behindEyes() {
        Minecraft game = Minecraft.getInstance();
        return wearer == game.getCameraEntity() && game.options.getCameraType().isFirstPerson();
    }

    /** Stop renewing and release the player immediately on switch-off, removal, logout or level change. */
    private boolean retireIfMissing() {
        if (!seen) {
            beam.clear();
            return true;
        }
        seen = false;
        return false;
    }

    private void tickDust(float share, boolean outside) {
        if (share == 0 || !DRAWING.calledThisFrame() || !beam.drawn()) {
            dust.clear();
            return;
        }
        Matrix4d pose = new Matrix4d();
        if (!pose(1, pose)) {
            return;
        }
        Vector3d lamp = lamp(pose);
        Vec3 from = new Vec3(lamp.x, lamp.y, lamp.z);
        // From the wearer's own eyes a wall hides what it keeps dark.
        Predicate<Vector3dc> reached = at -> !outside || wearer.level().clip(new ClipContext(from,
            new Vec3(at.x(), at.y(), at.z()), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, wearer)).getType()
            == HitResult.Type.MISS;
        dust.tick(moving(wearer.level()), lamp, aim(pose), share, reached);
        WITH_DUST.add(this);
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
        for (Headlamp light : WITH_DUST) {
            if (light.beam.drawn() && light.pose(frame.partialTick(), pose)) {
                Vector3d lamp = lamp(pose);
                light.dust.draw(frame, lamp, aim(pose), light.color);
            }
        }
    }

    private static Vector3d lamp(Matrix4d pose) {
        return pose.transformPosition(new Vector3d(0, Beam.UP, Beam.FORWARD));
    }

    private static Vector3d aim(Matrix4d pose) {
        return pose.transformDirection(new Vector3d(0, 0, 1));
    }

    /** Follows a crouch or a crawl as gently as the first-person camera does, half the way each tick. */
    private void easeEyes() {
        oldEyeHeight = eyeHeight;
        eyeHeight += (wearer.getEyeHeight() - eyeHeight) * 0.5F;
    }

    private boolean pose(float partialTick, Matrix4d transform) {
        if (wearer.isRemoved() || wearer.level() != Minecraft.getInstance().level) {
            return false;
        }
        Vec3 eye = wearer.getEyePosition(partialTick);
        double eased = eye.y - wearer.getEyeHeight() + Mth.lerp(partialTick, oldEyeHeight, eyeHeight);
        transform.translation(eye.x, eased, eye.z)
            .rotateY(Math.toRadians(-wearer.getViewYRot(partialTick)))
            .rotateX(Math.toRadians(wearer.getViewXRot(partialTick)));
        return true;
    }
}
