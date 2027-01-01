package dev.mininghelmet.platform.forgelike;

import dev.mininghelmet.MiningHelmet;
import dev.mininghelmet.mc.Helmet;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;

/** Wears helmets in Curios' head slot. */
public final class CuriosChecks {
    private static final String SLOT = "head";

    private CuriosChecks() {
    }

    public static void all(ServerPlayer player) {
        ICuriosItemHandler curios = CuriosApi.getCuriosInventory(player)
            .orElseThrow(() -> new IllegalStateException("Curios gives players no slot"));
        // Curios fills a real player's slots at the login, which a make-believe one never has.
        curios.reset();
        SlotContext slot = new SlotContext(SLOT, player, 0, false, true);
        for (Helmet helmet : Helmet.values()) {
            expect(true, CuriosApi.isStackValid(slot, new ItemStack(helmet.item())), helmet + " fits");
        }
        curios.setEquippedCurio(SLOT, 0, new ItemStack(Helmet.IRON.item()));
        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET));
        expect(true, MiningHelmet.lampOn(player), "The lamp shines beside another helmet");
        MiningHelmet.toggleLamp(player);
        expect(false, MiningHelmet.lampOn(player), "The lamp shines after the key");
        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Helmet.NETHERITE.item()));
        expect(true, MiningHelmet.lampOn(player), "The helmet on the head comes first");
        player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        curios.setEquippedCurio(SLOT, 0, ItemStack.EMPTY);
        expect(false, MiningHelmet.wornBy(player), "An emptied slot counts as worn");
    }

    private static void expect(boolean expected, boolean found, String what) {
        if (expected != found) {
            throw new IllegalStateException(what + ": expected " + expected);
        }
    }
}
