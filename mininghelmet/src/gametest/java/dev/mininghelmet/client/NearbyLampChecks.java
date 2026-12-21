package dev.mininghelmet.client;

import dev.mininghelmet.mc.Lamp;
import java.util.List;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
//? if >=1.21
import net.minecraft.world.level.GameType;

/** Check the same equipment and positions a client sees, without loading the optional renderer on a server. */
public final class NearbyLampChecks {
    private NearbyLampChecks() {
    }

    public static void check(GameTestHelper helper, Player wearer, ItemStack helmet) {
        Player viewer = player(helper);
        Player friend = player(helper);
        viewer.setPos(0, 64, 0);
        wearer.setPos(5, 64, 0);
        friend.setPos(12, 64, 0);
        friend.setItemSlot(EquipmentSlot.HEAD, helmet.copy());
        List<Player> tracked = List.of(viewer, friend, wearer);
        expect(viewer, tracked, wearer, friend);
        viewer.setItemSlot(EquipmentSlot.HEAD, helmet.copy());
        expect(viewer, tracked, wearer, friend);
        Lamp.set(helmet, false);
        expect(viewer, tracked, friend);
        Lamp.set(helmet, true);
        friend.setInvisible(true);
        expect(viewer, tracked, wearer);
        friend.setInvisible(false);
        friend.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        expect(viewer, tracked, wearer);
        friend.setItemSlot(EquipmentSlot.HEAD, helmet.copy());
        friend.discard();
        expect(viewer, tracked, wearer);
        wearer.setPos(24, 64, 0);
        if (!NearbyLamps.showDust(viewer, wearer, 0) || NearbyLamps.showDust(viewer, wearer, 3)) {
            throw new IllegalStateException("Only the closest few lamps should show dust");
        }
        wearer.setPos(25, 64, 0);
        expect(viewer, tracked, wearer);
        if (NearbyLamps.showDust(viewer, wearer, 0)) {
            throw new IllegalStateException("A distant lamp should shine without dust");
        }
        wearer.setPos(64, 64, 0);
        expect(viewer, tracked, wearer);
        wearer.setPos(65, 64, 0);
        expect(viewer, tracked);
        wearer.setPos(5, 64, 0);
        expect(viewer, List.of(viewer, friend));
    }

    private static Player player(GameTestHelper helper) {
        //? if >=1.21 {
        return helper.makeMockPlayer(GameType.SURVIVAL);
        //?} else
        /*return helper.makeMockSurvivalPlayer();*/
    }

    private static void expect(Player viewer, List<Player> tracked, Player... expected) {
        List<Player> found = NearbyLamps.find(viewer, tracked);
        if (!found.equals(List.of(expected))) {
            throw new IllegalStateException("Expected lamps from " + List.of(expected) + ", found " + found);
        }
    }
}
