package dev.mininghelmet.client;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Runs the fallback light in a real level, where it must leave every block as it was. It needs no client classes. */
public final class BlockGlowChecks {
    private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();
    private static final BlockState STONE = Blocks.STONE.defaultBlockState();
    private static final BlockState WATER = Blocks.WATER.defaultBlockState();
    private final BlockGlow glow = new BlockGlow();
    private final ServerPlayer player;
    private final Level level;
    private final BlockPos feet;
    private final BlockPos head;
    private final BlockPos spot;

    /** The player stands at the feet and looks at a wall five blocks south. */
    public BlockGlowChecks(ServerPlayer player, BlockPos feet) {
        this.player = player;
        this.level = player.level();
        this.feet = feet;
        this.head = feet.above();
        this.spot = head.south(4);
    }

    public void all() {
        BlockPos.betweenClosed(feet.offset(-1, 0, -5), feet.offset(1, 2, 5)).forEach(pos -> put(pos, AIR));
        put(spot.south(), STONE);
        put(head.north(5), STONE);
        player.setPos(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5);
        player.setXRot(0);
        look(0);
        lightsAndClears();
        followsTheView();
        keepsWater();
        leavesWhatReplacedIt();
        removesALightTheServerPutBack();
        avoidsPistons();
        yieldsToTheLightItem();
    }

    private void lightsAndClears() {
        glow.tick(player);
        expect(head, light(11, false));
        expect(spot, light(15, false));
        dark();
    }

    private void followsTheView() {
        glow.tick(player);
        look(180);
        glow.tick(player);
        expect(spot, AIR);
        expect(head.north(4), light(15, false));
        look(0);
        glow.tick(player);
        expect(head.north(4), AIR);
        dark();
    }

    private void keepsWater() {
        put(head, WATER);
        glow.tick(player);
        expect(head, light(11, true));
        glow.tick(null);
        expect(head, WATER);
        put(head, AIR);
    }

    private void leavesWhatReplacedIt() {
        glow.tick(player);
        put(spot, STONE);
        glow.tick(player);
        expect(spot, STONE);
        expect(spot.north(), light(15, false));
        glow.tick(null);
        expect(spot, STONE);
        put(spot, AIR);
        dark();
    }

    /** A refused change puts back what the client took for the server's block, which was our light. */
    private void removesALightTheServerPutBack() {
        put(head, WATER);
        glow.tick(player);
        put(head, AIR);
        glow.tick(null);
        put(head, light(11, true));
        glow.tick(null);
        expect(head, WATER);
        put(head, AIR);
    }

    /** A piston under the player reaches the head only through an unbroken line, also while it retracts. */
    private void avoidsPistons() {
        for (Block piston : new Block[] {Blocks.PISTON, Blocks.MOVING_PISTON}) {
            put(feet.below(2), piston.defaultBlockState().setValue(PistonBaseBlock.FACING, Direction.UP));
            put(feet.below(), STONE);
            glow.tick(player);
            expect(head, light(11, false));
            put(feet, STONE);
            glow.tick(player);
            expect(head, AIR);
            expect(spot, light(15, false));
            BlockPos.betweenClosed(feet.below(2), feet).forEach(pos -> put(pos, AIR));
            dark();
        }
    }

    private void yieldsToTheLightItem() {
        glow.tick(player);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.LIGHT));
        glow.tick(player);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        expect(head, AIR);
        expect(spot, AIR);
    }

    private void dark() {
        glow.tick(null);
        expect(head, AIR);
        expect(spot, AIR);
    }

    private void look(float yaw) {
        player.setYRot(yaw);
        player.setYHeadRot(yaw);
    }

    private void put(BlockPos pos, BlockState state) {
        level.setBlock(pos, state, QUIET);
    }

    private void expect(BlockPos pos, BlockState state) {
        if (level.getBlockState(pos) != state) {
            throw new IllegalStateException("Expected " + state + " at " + pos + ", not " + level.getBlockState(pos));
        }
    }

    private static BlockState light(int brightness, boolean water) {
        return Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, brightness)
            .setValue(LightBlock.WATERLOGGED, water);
    }
}
