package dev.mininghelmet.client;

import dev.mininghelmet.MiningHelmet;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.world.entity.player.Player;

/** Selects other wearers from the players Minecraft already tracks for this client. */
final class NearbyLamps {
    private static final int LIGHT_DISTANCE = 64;
    private static final int DUST_DISTANCE = 24;
    private static final int DUST_LIMIT = 3;

    private NearbyLamps() {
    }

    /** The local lamp has its own slot even if the player list also includes the viewer. */
    static List<Player> find(Player viewer, List<? extends Player> tracked) {
        List<Player> others = new ArrayList<>();
        for (Player other : tracked) {
            if (other != viewer && !other.isInvisible() && !other.isRemoved()
                && viewer.distanceToSqr(other) <= LIGHT_DISTANCE * LIGHT_DISTANCE
                && MiningHelmet.canSwitch(other) && MiningHelmet.lampOn(other)) {
                others.add(other);
            }
        }
        others.sort(Comparator.comparingDouble(viewer::distanceToSqr));
        return others;
    }

    /** Testing walls along the beam is the expensive part. Bound that work in a crowd. */
    static boolean showDust(Player viewer, Player wearer, int index) {
        return index < DUST_LIMIT && viewer.distanceToSqr(wearer) <= DUST_DISTANCE * DUST_DISTANCE;
    }
}
