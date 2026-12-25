package dev.mininghelmet.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.luminel.api.LightGroup;
import dev.luminel.api.LightOwner;
import dev.luminel.api.LightPriority;
import dev.luminel.api.LuminelApi;
import dev.luminel.api.PointLight;
import dev.luminel.api.SpotLight;
import dev.luminel.testkit.TestLuminel;
import dev.mininghelmet.MiningHelmet;
import dev.mininghelmet.mc.Lamp;
import java.util.List;
import org.joml.Matrix4d;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Exercise the real API without a Minecraft client or a graphics context. */
final class BeamTest {
    private static final int CYAN = 0x00FFFF;
    private final Object level = new Object();
    private TestLuminel engine;
    private LightOwner owner;

    @BeforeEach
    void start() {
        engine = TestLuminel.start().status(TestLuminel.Status.ownRenderer()).enterLevel(level);
        owner = LuminelApi.owner(MiningHelmet.MOD_ID);
    }

    @Test
    void renewsBothLightsAndClearsThemTogether() {
        Beam beam = new Beam(level, (partial, transform) -> true, true);
        for (int tick = 0; tick < 30; tick++) {
            beam.shine(tick < 15 ? Lamp.WARM : CYAN, false);
            engine.tick().frame();
            assertEquals(2, engine.lights(owner).size());
            assertTrue(beam.drawn());
        }
        SpotLight spot = assertInstanceOf(SpotLight.class, engine.lights(owner).get(0));
        PointLight glow = assertInstanceOf(PointLight.class, engine.lights(owner).get(1));
        assertEquals(CYAN, spot.color());
        assertEquals(CYAN, glow.color());
        assertEquals(32, spot.reach());
        assertEquals(Beam.GLOW_REACH, glow.reach());
        assertTrue(glow.intensity() > 0 && glow.countsAs() < spot.countsAs());
        assertFalse(glow.hasFacing());
        assertTrue(spot.aimZ() > 0.99);
        beam.clear();
        assertTrue(engine.lights(owner).isEmpty());
    }

    @Test
    void eachWearerHasAnIndependentPoseSwitchAndCone() {
        Beam local = new Beam(level, (partial, transform) -> true, true);
        Beam other = new Beam(level, (partial, transform) -> move(transform, partial), false);
        // One's own in third person, and a wearer spectated through their eyes.
        local.shine(Lamp.WARM, true);
        other.shine(CYAN, false);
        engine.frame();
        assertEquals(4, engine.lights(owner).size());
        SpotLight own = assertInstanceOf(SpotLight.class, engine.lights(owner).get(0));
        SpotLight theirs = assertInstanceOf(SpotLight.class, engine.lights(owner).get(2));
        assertTrue(own.haze() > 0 && own.lens() > 0);
        assertEquals(0, theirs.haze());
        assertEquals(LightPriority.HIGH, engine.groups(owner).get(0).priority());
        LightGroup remote = (LightGroup) engine.groups(owner).get(1);
        assertEquals(LightPriority.NORMAL, remote.priority());
        Matrix4d pose = new Matrix4d();
        assertTrue(remote.pose().orElseThrow().pose(0.5F, pose));
        assertEquals(8.5, pose.m30());
        local.clear();
        assertEquals(List.of(remote), engine.groups(owner));
        assertEquals(2, engine.lights(owner).size());
        assertTrue(engine.lights(owner).stream().allMatch(light -> light.color() == CYAN));
        engine.visibility(remote, 0, 0).frame();
        assertFalse(other.drawn());
        other.clear();
        assertTrue(engine.lights(owner).isEmpty());
    }

    private static boolean move(Matrix4d transform, float partial) {
        transform.translation(8 + partial, 65, 0);
        return true;
    }

    @Test
    void stopsOnMissedTicksAndCannotRelightTheNextWorld() {
        Beam other = new Beam(level, (partial, transform) -> true, false);
        other.shine(CYAN, true);
        engine.tick(14);
        assertTrue(engine.lights(owner).isEmpty());
        other.shine(CYAN, true);
        assertEquals(2, engine.lights(owner).size());
        engine.leaveLevel().enterLevel(new Object());
        other.shine(CYAN, true);
        assertTrue(engine.lights(owner).isEmpty());
    }
}
