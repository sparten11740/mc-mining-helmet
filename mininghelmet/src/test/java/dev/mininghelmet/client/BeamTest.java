package dev.mininghelmet.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.luminel.api.LightOwner;
import dev.luminel.api.LuminelApi;
import dev.luminel.api.SpotLight;
import dev.luminel.testkit.TestLuminel;
import dev.mininghelmet.MiningHelmet;
import org.junit.jupiter.api.Test;

/** Exercise the real API without a Minecraft client or a graphics context. */
final class BeamTest {
    @Test
    void renewsOneSpotlightAndClearsItWhenRemoved() {
        TestLuminel engine = TestLuminel.start();
        engine.enterLevel(new Object());
        LightOwner owner = LuminelApi.owner(MiningHelmet.MOD_ID);
        Beam beam = new Beam((partial, transform) -> true);
        beam.tick(false);
        assertTrue(engine.lights(owner).isEmpty());
        for (int tick = 0; tick < 30; tick++) {
            beam.tick(true);
            engine.frame();
            assertEquals(1, engine.lights(owner).size());
            assertInstanceOf(SpotLight.class, engine.lights(owner).get(0));
        }
        beam.tick(false);
        assertTrue(engine.lights(owner).isEmpty());
        beam.tick(true);
        assertEquals(1, engine.lights(owner).size());
    }
}
