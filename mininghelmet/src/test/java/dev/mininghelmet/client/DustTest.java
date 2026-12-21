package dev.mininghelmet.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.luminel.api.LitFrame;
import dev.luminel.api.LuminelApi;
import dev.luminel.testkit.TestLuminel;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import org.joml.Vector3d;
import org.joml.Vector3dc;
import org.junit.jupiter.api.Test;

/** Where the dust shows, drawn into Luminel's test frame. */
final class DustTest {
    private static final Vector3dc LAMP = new Vector3d(100.5, 65, -20.5);
    private static final Vector3dc SOUTH = new Vector3d(0, 0, 1);
    private static final int RED = 0xFF0000;

    @Test
    void fillsTheBeamAndNothingElse() {
        List<TestLuminel.Corner> corners = corners(1, place -> true);
        assertTrue(corners.size() > 4 * 500 && corners.size() < 4 * 3000, corners.size() / 4 + " specks");
        for (TestLuminel.Corner corner : corners) {
            Vector3d way = new Vector3d(corner.x(), corner.y(), corner.z()).sub(LAMP);
            assertTrue(way.length() < 11 && way.normalize().z > Math.cos(Math.toRadians(42)), "outside: " + corner);
        }
    }

    @Test
    void thinsOutAsAskedAndStaysOutOfTheShade() {
        int all = corners(1, place -> true).size();
        int half = corners(0.5F, place -> true).size();
        assertTrue(half > all / 3 && half < all * 2 / 3, half + " of " + all);
        assertEquals(0, corners(1, place -> false).size());
    }

    @Test
    void checksWallsForAStableSubsetOfRemoteDust() {
        List<Vector3d> full = new ArrayList<>();
        new Dust(true).tick(false, LAMP, SOUTH, 1, place -> full.add(new Vector3d(place)));
        Dust remote = new Dust(false);
        List<Vector3d> sampled = new ArrayList<>();
        remote.tick(false, LAMP, SOUTH, 1, place -> sampled.add(new Vector3d(place)));
        assertTrue(sampled.size() > full.size() / 6 && sampled.size() < full.size() / 3,
            sampled.size() + " wall checks out of " + full.size());
        assertTrue(full.containsAll(sampled));
        assertTrue(corners(remote).size() > 0);
        List<Vector3d> again = new ArrayList<>();
        remote.tick(true, LAMP, SOUTH, 1, place -> again.add(new Vector3d(place)));
        assertEquals(sampled, again);
        remote.tick(true, LAMP, SOUTH, 1, place -> false);
        assertEquals(0, corners(remote).size());
    }

    @Test
    void fadesWithTheBeam() {
        assertTrue(Dust.shine(new Vector3d(0, 0, 3), SOUTH) > 0.9F);
        assertEquals(0, Dust.shine(new Vector3d(3, 0, 1), SOUTH));
        assertEquals(0, Dust.shine(new Vector3d(0, 0, 10), SOUTH));
        assertEquals(0, Dust.shine(new Vector3d(0, 0, -2), SOUTH));
    }

    @Test
    void driftsOnlyWhileTheWorldRuns() {
        Dust dust = new Dust(true);
        dust.tick(true, LAMP, SOUTH, 1, place -> true);
        List<TestLuminel.Corner> before = corners(dust);
        dust.tick(false, LAMP, SOUTH, 1, place -> true);
        assertEquals(before, corners(dust));
        dust.tick(true, LAMP, SOUTH, 1, place -> true);
        assertNotEquals(before, corners(dust));
    }

    private static List<TestLuminel.Corner> corners(float share, Predicate<Vector3dc> lit) {
        Dust dust = new Dust(true);
        dust.tick(true, LAMP, SOUTH, share, lit);
        return corners(dust);
    }

    /** One frame seen from the lamp. */
    private static List<TestLuminel.Corner> corners(Dust dust) {
        TestLuminel engine = TestLuminel.start().status(TestLuminel.Status.ownRenderer());
        engine.enterLevel(new Object());
        LuminelApi.drawAfterLights(frame -> dust.draw(frame, LAMP, SOUTH, RED));
        LitFrame frame = TestLuminel.newFrame(LAMP.x(), LAMP.y(), LAMP.z());
        engine.callAfterLights(frame);
        return TestLuminel.cornersBeforeTranslucents(frame);
    }
}
