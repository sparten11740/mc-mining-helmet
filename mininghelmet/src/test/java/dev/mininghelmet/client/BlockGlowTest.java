package dev.mininghelmet.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/** Where the light goes on the wearer's line of sight. */
final class BlockGlowTest {
    private static final Vec3 EYE = new Vec3(0.5, 1.6, 0.5);
    private static final Vec3 WALL = new Vec3(0.5, 1.6, 10);

    @Test
    void landsInFrontOfTheBlockLookedAt() {
        assertEquals(new BlockPos(0, 1, 9), BlockGlow.lastOpen(EYE, WALL, pos -> pos.getZ() < 10));
        assertEquals(new BlockPos(0, 0, 0), BlockGlow.lastOpen(EYE, new Vec3(0.5, 0, 0.5), pos -> pos.getY() >= 0));
    }

    @Test
    void stepsBackPastWhatItCannotReplace() {
        assertEquals(new BlockPos(0, 1, 6), BlockGlow.lastOpen(EYE, WALL, pos -> pos.getZ() < 7));
        assertNull(BlockGlow.lastOpen(EYE, WALL, pos -> false));
    }

    @Test
    void findsTheHeadOnALineWithoutLength() {
        assertEquals(new BlockPos(0, 1, 0), BlockGlow.lastOpen(EYE, EYE, pos -> true));
        assertNull(BlockGlow.lastOpen(EYE, EYE, pos -> false));
    }
}
