package dev.mininghelmet.client;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Stands in for the beam where Luminel can't draw. It puts the game's invisible light blocks where the wearer looks
 * and at their head, in the client's copy of the world only, so any renderer and shader pack lights them. Block light
 * has no color and no direction.
 */
final class BlockGlow {
    private static final double REACH = 24;
    private static final double STEP = 0.5;
    /** How far a piston moves blocks, with one more for where the last one goes. */
    private static final int PUSH = 13;
    /** The ticks in which the server may still refuse a change, long enough for a slow connection. */
    private static final int REFUSAL = 200;
    private final Cell near = new Cell(11);
    private final Cell far = new Cell(15);
    private final List<Overwritten> overwritten = new ArrayList<>();
    private int age;

    /**
     * Lights the way for the wearer, or goes dark without one. It also does with the game's own light block in hand,
     * which makes light blocks solid to the crosshair.
     */
    void tick(Player wearer) {
        age++;
        overwritten.removeIf(this::settled);
        if (wearer == null || wearer.isHolding(Items.LIGHT)) {
            near.clear();
            far.clear();
            return;
        }
        Level level = wearer.level();
        Vec3 eye = wearer.getEyePosition();
        Vec3 end = level.clip(new ClipContext(eye, eye.add(wearer.getViewVector(1).scale(REACH)),
            ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, wearer)).getLocation();
        Predicate<BlockPos> open = pos -> level.isInWorldBounds(pos) && (near.holds(level, pos) || far.holds(level, pos)
            || lit(level.getBlockState(pos), far.brightness) != null) && !pushed(level, pos);
        BlockPos spot = lastOpen(eye, end, open);
        BlockPos head = lastOpen(eye, eye, open);
        head = head != null && head.equals(spot) ? null : head;
        // Both leave before either arrives, as one may take the other's place.
        near.leaveFor(level, head);
        far.leaveFor(level, spot);
        near.arrive(level, head);
        far.arrive(level, spot);
    }

    /** The open block nearest the line's end, or null if there is none on it. */
    static BlockPos lastOpen(Vec3 from, Vec3 to, Predicate<BlockPos> open) {
        double length = from.distanceTo(to);
        // Start just short of the end, which lies on the face of the block it hit.
        for (double at = Math.max(length - 0.05, 0); at >= 0; at -= STEP) {
            BlockPos pos = BlockPos.containing(length == 0 ? from : from.lerp(to, at / length));
            if (open.test(pos)) {
                return pos;
            }
        }
        return null;
    }

    /** The light block that can stand in for this one unseen, or null. Only air and still water have one. */
    private static BlockState lit(BlockState state, int brightness) {
        boolean water = state.is(Blocks.WATER) && state.getFluidState().isSource();
        return water || state.isAir() ? Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, brightness)
            .setValue(LightBlock.WATERLOGGED, water) : null;
    }

    /**
     * Whether a piston points here, directly or through a line of blocks without a gap. Light blocks don't budge, so
     * one would stop the push on this client. A block that slime carries along from the side is not found.
     */
    private static boolean pushed(Level level, BlockPos pos) {
        for (Direction way : Direction.values()) {
            if (pushed(level, pos, way)) {
                return true;
            }
        }
        return false;
    }

    private static boolean pushed(Level level, BlockPos pos, Direction from) {
        for (int away = 1; away <= PUSH; away++) {
            BlockState state = level.getBlockState(pos.relative(from, away));
            // A retracting piston is a moving one until it's done, and may be powered again before that.
            boolean piston = state.getBlock() instanceof PistonBaseBlock || state.is(Blocks.MOVING_PISTON);
            if (state.isAir() || piston && state.getValue(PistonBaseBlock.FACING) == from.getOpposite()) {
                return piston;
            }
        }
        return false;
    }

    /**
     * Removes a light that came back. The client remembers it as the server's block when the player changes it, and
     * restores it if the server refuses.
     */
    private boolean settled(Overwritten light) {
        if (light.level.getBlockState(light.pos) == light.placed && !near.holds(light.level, light.pos)
            && !far.holds(light.level, light.pos)) {
            put(light.level, light.pos, light.before);
            return true;
        }
        return age > light.until;
    }

    /** Changes no neighbor and redraws nothing but what the light reaches. False where the level takes no block. */
    private static boolean put(Level level, BlockPos pos, BlockState state) {
        return level.setBlock(pos, state, Block.UPDATE_KNOWN_SHAPE);
    }

    /** A light block that something else replaced, and what was there before it. */
    private record Overwritten(Level level, BlockPos pos, BlockState before, BlockState placed, int until) {
    }

    /** One light block and what it replaced. */
    private final class Cell {
        private final int brightness;
        private Level level;
        private BlockPos pos;
        private BlockState before;
        private BlockState placed;

        Cell(int brightness) {
            this.brightness = brightness;
        }

        boolean holds(Level where, BlockPos at) {
            return level == where && at.equals(pos) && where.getBlockState(at) == placed;
        }

        void leaveFor(Level where, BlockPos next) {
            if (next == null || !holds(where, next)) {
                clear();
            } else if (where.getBrightness(LightLayer.BLOCK, next) < brightness) {
                // A chunk's light arrives after its blocks and without ours.
                where.getLightEngine().checkBlock(next);
            }
        }

        void arrive(Level where, BlockPos next) {
            BlockState found = next == null || level != null ? null : where.getBlockState(next);
            BlockState light = found == null ? null : lit(found, brightness);
            if (light != null && put(where, next, light)) {
                level = where;
                pos = next;
                before = found;
                placed = light;
            }
        }

        void clear() {
            if (level != null && holds(level, pos)) {
                put(level, pos, before);
            } else if (level != null) {
                overwritten.add(new Overwritten(level, pos, before, placed, age + REFUSAL));
            }
            level = null;
            pos = null;
        }
    }
}
