package dev.mininghelmet.platform.forgelike;

import dev.mininghelmet.MiningHelmet;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotResult;

/** Finds a helmet in Curios' slots, where it shines but doesn't protect. */
final class CuriosSlots {
    private CuriosSlots() {
    }

    /** The stack in the slot itself, so Curios saves and sends what changes on it. */
    static ItemStack helmet(Player player) {
        return CuriosApi.getCuriosInventory(player).map(curios -> curios.findFirstCurio(MiningHelmet::isHelmet)
            .map(SlotResult::stack).orElse(ItemStack.EMPTY)).orElse(ItemStack.EMPTY);
    }
}
