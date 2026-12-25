package dev.mininghelmet.client;

import dev.luminel.api.LightGroup;
import dev.luminel.api.LightPriority;
import dev.luminel.api.LuminelApi;
import dev.luminel.api.PointLight;
import dev.luminel.api.PoseSource;
import dev.luminel.api.SpotLight;
import dev.mininghelmet.MiningHelmet;
import java.util.List;

/** One helmet's spotlight and soft light at eye level, both following the same pose. */
final class Beam {
    /** The lens sits just in front of the face and above the eyes. */
    static final float UP = 0.15F;
    static final float FORWARD = 0.3F;
    static final float INNER_ANGLE = 14;
    static final float OUTER_ANGLE = 40;
    private static final float REACH = 32;
    /** One light is dim past a few blocks, and intensity stops at 1, so the beam counts as several. */
    private static final float STRENGTH = 5;
    /** How thick the air looks in the beam. Much more is a cone from the side, but fog to who looks at the lamp. */
    private static final float HAZE = 0.15F;
    /** The radius of the lamp's glass, which the beam in the air starts as wide as. */
    private static final float LENS = 0.1F;
    /** Lights the floor and walls a few blocks around the wearer, softly enough that the beam stays the brightest. */
    static final float GLOW_REACH = 10;
    private final LightGroup group;

    Beam(Object level, PoseSource pose, boolean local) {
        group = LuminelApi.owner(MiningHelmet.MOD_ID).newGroup(level).follow(pose).lease(10)
            .priority(local ? LightPriority.HIGH : LightPriority.NORMAL);
    }

    /** @param inAir whether the beam shows in the air too */
    void shine(int color, boolean inAir) {
        group.set(List.of(
            SpotLight.at(0, UP, FORWARD).aim(0, 0, 1).cone(INNER_ANGLE, OUTER_ANGLE)
                .color(color).reach(REACH).countsAs(STRENGTH).haze(inAir ? HAZE : 0).lens(LENS),
            PointLight.at(0, 0, 0).color(color).reach(GLOW_REACH)));
    }

    boolean drawn() {
        return group.drawn(0);
    }

    void clear() {
        group.clear();
    }
}
