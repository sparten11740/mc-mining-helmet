package dev.mininghelmet.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.luminel.api.LightOwner;
import dev.luminel.api.LuminelApi;
import dev.luminel.api.SpotLight;
import dev.luminel.testkit.TestLuminel;
import dev.mininghelmet.MiningHelmet;
import dev.mininghelmet.mc.Lamp;
import org.junit.jupiter.api.Test;

/** Exercise the real API without a Minecraft client or a graphics context. */
final class BeamTest {
    private static final int WARM = Lamp.WARM;

    @Test
    void renewsOneSpotlightAndClearsItWhenRemoved() {
        TestLuminel engine = TestLuminel.start();
        engine.enterLevel(new Object());
        LightOwner owner = LuminelApi.owner(MiningHelmet.MOD_ID);
        Beam beam = new Beam((partial, transform) -> true);
        beam.tick(false, WARM);
        assertTrue(engine.lights(owner).isEmpty());
        for (int tick = 0; tick < 30; tick++) {
            beam.tick(true, WARM);
            engine.frame();
            assertEquals(1, engine.lights(owner).size());
            assertInstanceOf(SpotLight.class, engine.lights(owner).get(0));
        }
        beam.tick(false, WARM);
        assertTrue(engine.lights(owner).isEmpty());
        beam.tick(true, WARM);
        assertEquals(1, engine.lights(owner).size());
    }

    @Test
    void shinesAheadInTheColorGiven() {
        TestLuminel engine = TestLuminel.start();
        engine.enterLevel(new Object());
        Beam beam = new Beam((partial, transform) -> true);
        beam.tick(true, 0x20FF10);
        engine.frame();
        SpotLight light = (SpotLight) engine.lights(LuminelApi.owner(MiningHelmet.MOD_ID)).get(0);
        assertEquals(0x20FF10, light.color());
        assertTrue(light.aimZ() > 0.99, "the beam must point along the view, not " + light);
    }
}
