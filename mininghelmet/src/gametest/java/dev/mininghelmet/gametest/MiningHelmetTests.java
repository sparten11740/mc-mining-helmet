package dev.mininghelmet.gametest;

import dev.mininghelmet.MiningHelmet;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Function;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

/** Runs in a real server without any client classes or Luminel installed. */
public final class MiningHelmetTests {
    public static final String SITE = "empty";
    public static final int MAX_TICKS = 100;

    private MiningHelmetTests() {
    }

    public static void all(GameTestHelper helper, Function<ServerLevel, ServerPlayer> players) {
        ServerPlayer player = players.apply(helper.getLevel());
        ItemStack stack = new ItemStack(MiningHelmet.item());
        if (stack.getMaxStackSize() != 1 || player.getEquipmentSlotForItem(stack) != EquipmentSlot.HEAD) {
            throw new IllegalStateException("The helmet must be a non-stackable head item");
        }
        player.setItemSlot(EquipmentSlot.MAINHAND, stack);
        check(player, false);
        player.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        player.setItemSlot(EquipmentSlot.HEAD, stack);
        check(player, true);
        player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        check(player, false);
        markPlayed();
        helper.succeed();
    }

    private static void check(ServerPlayer player, boolean expected) {
        if (MiningHelmet.wornBy(player) != expected) {
            throw new IllegalStateException("Expected helmet in head slot to be " + expected);
        }
    }

    private static void markPlayed() {
        Path file = Path.of(System.getProperty("mininghelmet.played"));
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, "1");
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
