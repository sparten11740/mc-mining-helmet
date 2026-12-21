package dev.mininghelmet.client;

import dev.luminel.api.LitFrame;
import dev.luminel.api.LitQuads;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import org.joml.Matrix4fc;
import org.joml.Vector3d;
import org.joml.Vector3dc;
import org.joml.Vector3f;

/**
 * The dust that shows the beam in the air. Each block of air holds a few specks that wander round their own place in
 * the world, so turning the head sweeps the light over them. Luminel draws them over its lighting.
 */
final class Dust {
    private static final int REACH = 9;
    private static final int PER_BLOCK = 4;
    /** Where the dust starts to show and shows in full, in blocks from the camera, so no speck fills the view. */
    private static final float CLEAR = 0.7F;
    private static final float FULL = 2;
    private static final float WANDER = 0.4F;
    private static final float STRONGEST = 0.9F;
    private static final float FAINTEST = 0.02F;
    /** How much wider than the beam the specks are gathered, as the head turns on between two ticks. */
    private static final double SPARE = 0.25;
    /** The blocks this close to the lamp all count, as the beam may touch one without reaching its middle. */
    private static final int AROUND = 2;
    private static final double EDGE = Math.cos(Math.toRadians(Beam.OUTER_ANGLE));
    private static final double CORE = Math.cos(Math.toRadians(Beam.INNER_ANGLE));
    private final boolean local;
    private final List<Speck> specks = new ArrayList<>();
    private int age;

    Dust(boolean local) {
        this.local = local;
    }

    /**
     * Gathers the specks round the beam.
     *
     * @param moving whether they drift on, or hang still as the world does in a paused game
     * @param share how many of them to show, from 0 to 1
     * @param lit whether the lamp's light reaches a place
     */
    void tick(boolean moving, Vector3dc lamp, Vector3dc aim, float share, Predicate<Vector3dc> lit) {
        age += moving ? 1 : 0;
        specks.clear();
        Vector3d middle = new Vector3d();
        Vector3d way = new Vector3d();
        int side = 2 * REACH + 1;
        for (int block = 0; block < side * side * side; block++) {
            int x = (int) Math.floor(lamp.x()) - REACH + block % side;
            int y = (int) Math.floor(lamp.y()) - REACH + block / side % side;
            int z = (int) Math.floor(lamp.z()) - REACH + block / side / side;
            double far = middle.set(x + 0.5, y + 0.5, z + 0.5).sub(lamp, way).length();
            boolean near = far < AROUND || way.dot(aim) > (EDGE - SPARE) * far;
            if (far < REACH && near && sample(x, y, z) && lit.test(middle)) {
                gather(x, y, z, share);
            }
        }
    }

    /** Check walls for a stable quarter of the blocks in other players' beams, so the dust never flickers. */
    private boolean sample(int x, int y, int z) {
        return local || (scatter(x, y, z, PER_BLOCK) & 3) == 0;
    }

    private void gather(int x, int y, int z, float share) {
        for (int speck = 0; speck < PER_BLOCK; speck++) {
            long seed = scatter(x, y, z, speck);
            if (part(seed, 3) < share) {
                Vector3d home = new Vector3d(x + part(seed, 0), y + part(seed, 1), z + part(seed, 2));
                specks.add(new Speck(home, part(seed, 4), part(seed, 5)));
            }
        }
    }

    void clear() {
        specks.clear();
    }

    /** Draws the specks the beam is on now, as squares that face the camera. */
    void draw(LitFrame frame, Vector3dc lamp, Vector3dc aim, int color) {
        LitQuads quads = frame.additiveBeforeTranslucents();
        Matrix4fc view = frame.view();
        Vector3f right = new Vector3f(view.m00(), view.m10(), view.m20()).normalize();
        Vector3f up = new Vector3f(view.m01(), view.m11(), view.m21()).normalize();
        Vector3d place = new Vector3d();
        Vector3d way = new Vector3d();
        for (Speck speck : specks) {
            speck.at(age + frame.partialTick(), place);
            float shine = shine(place.sub(lamp, way), aim) * speck.glint(age + frame.partialTick());
            place.sub(frame.cameraX(), frame.cameraY(), frame.cameraZ());
            shine *= ramp((float) place.length(), CLEAR, FULL);
            if (shine > FAINTEST && quads.room(1)) {
                square(quads, place.get(new Vector3f()), right, up, speck.size(),
                    Math.round(255 * STRONGEST * shine) << 24 | color);
            }
        }
    }

    /** How strongly the beam lights a place that far from the lamp, from 0 to 1. */
    static float shine(Vector3dc way, Vector3dc aim) {
        float far = (float) way.length();
        float spread = ramp((float) (way.dot(aim) / Math.max(far, 1.0E-4)), (float) EDGE, (float) CORE);
        return spread * (1 - ramp(far, REACH * 0.4F, REACH));
    }

    private static void square(LitQuads quads, Vector3f at, Vector3f right, Vector3f up, float size, int argb) {
        for (int corner = 0; corner < 4; corner++) {
            float across = corner == 0 || corner == 3 ? -size : size;
            float along = corner < 2 ? -size : size;
            quads.cornerFromCamera(at.x + right.x * across + up.x * along, at.y + right.y * across + up.y * along,
                at.z + right.z * across + up.z * along, argb);
        }
    }

    /** Rises smoothly from 0 to 1 between two values. */
    private static float ramp(float value, float from, float to) {
        float part = Math.max(0, Math.min(1, (value - from) / (to - from)));
        return part * part * (3 - 2 * part);
    }

    /** The same number for the same speck each time, with nothing alike between neighbors. */
    private static long scatter(int x, int y, int z, int speck) {
        long mixed = x * 0x9E3779B97F4A7C15L ^ y * 0xC2B2AE3D27D4EB4FL ^ z * 0x165667B19E3779F9L
            ^ speck * 0xD6E8FEB86659FD93L;
        mixed = (mixed ^ mixed >>> 30) * 0xBF58476D1CE4E5B9L;
        mixed = (mixed ^ mixed >>> 27) * 0x94D049BB133111EBL;
        return mixed ^ mixed >>> 31;
    }

    /** One of the six parts of a number, each from 0 to 1. */
    private static float part(long seed, int which) {
        return (seed >>> 10 * which & 0x3FF) / 1024F;
    }

    /** A speck's place, and what sets its drift and its size apart from the others'. */
    private record Speck(Vector3dc home, float phase, float bulk) {
        void at(float time, Vector3d place) {
            float turn = phase * 100;
            place.set(home).add(WANDER * Math.sin(time * (0.011 + 0.01 * bulk) + turn),
                WANDER * Math.sin(time * (0.007 + 0.008 * phase) + 2 * turn),
                WANDER * Math.cos(time * (0.009 + 0.01 * bulk) + 3 * turn));
        }

        /** Specks turn and catch the light. */
        float glint(float time) {
            return (float) (0.6 + 0.4 * Math.sin(time * (0.05 + 0.08 * phase) + bulk * 40));
        }

        float size() {
            return 0.006F + 0.014F * bulk * bulk * bulk;
        }
    }
}
