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
    /** Just in front of the face and above the eyes, so the beam leaves the wearer's own head dark. */
    private static final float UP = 0.15F;
    private static final float FORWARD = 0.3F;
    private static final float INNER_ANGLE = 14;
    private static final float OUTER_ANGLE = 40;
    private static final float REACH = 32;
    /** One light is dim past a few blocks, and intensity stops at 1, so the beam counts as several. */
    private static final float STRENGTH = 5;
    private final LightGroup group = LuminelApi.owner(MiningHelmet.MOD_ID).newGroup()
        .priority(LightPriority.HIGH).lease(10);
    private boolean lit;

    Beam(PoseSource pose) {
        group.follow(pose);
    }

    /** Shines in the given color, or goes dark. */
    void tick(boolean on, int color) {
        if (on) {
            group.set(List.<Light>of(SpotLight.at(0, UP, FORWARD).aim(0, 0, 1).cone(INNER_ANGLE, OUTER_ANGLE)
                .color(color).reach(REACH).countsAs(STRENGTH)));
        } else if (lit) {
            group.clear();
        }
        lit = on;
    }
}
