package dev.mininghelmet.client;

import dev.luminel.api.Light;
import dev.luminel.api.LightGroup;
import dev.luminel.api.LightPriority;
import dev.luminel.api.LuminelApi;
import dev.luminel.api.PoseSource;
import dev.luminel.api.SpotLight;
import dev.mininghelmet.MiningHelmet;
import java.util.List;

/** A single leased spotlight. Its local +Z axis points along the player's view. */
final class Beam {
    private static final List<Light> LIGHTS = List.of(SpotLight.at(0, 0, 0).aim(0, 0, 1)
        .cone(12, 25).color(0xFFF4E0).reach(24));
    private final LightGroup group = LuminelApi.owner(MiningHelmet.MOD_ID).newGroup()
        .priority(LightPriority.HIGH).lease(10);
    private boolean lit;

    Beam(PoseSource pose) {
        group.follow(pose);
    }

    void tick(boolean worn) {
        if (worn) {
            group.set(LIGHTS);
        } else if (lit) {
            group.clear();
        }
        lit = worn;
    }
}
