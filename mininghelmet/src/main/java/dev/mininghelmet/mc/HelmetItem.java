package dev.mininghelmet.mc;

import dev.mininghelmet.MiningHelmet;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
//? if >=1.21.5 {
/*import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
*///?} else {
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
//?}

/** Adapts the old Equipable interface and the newer equippable item component to the same head slot. */
public final class HelmetItem {
    private HelmetItem() {
    }

    public static ResourceLocation id() {
        //? if <1.21 {
        /*return new ResourceLocation(MiningHelmet.MOD_ID, MiningHelmet.ITEM);
        *///?} else
        return ResourceLocation.fromNamespaceAndPath(MiningHelmet.MOD_ID, MiningHelmet.ITEM);
    }

    public static Item create() {
        Item.Properties properties = new Item.Properties().stacksTo(1);
        //? if >=1.21.5 {
        /*return new Item(properties.setId(ResourceKey.create(Registries.ITEM, id())).equippable(EquipmentSlot.HEAD));
        *///?} else
        return new Wearable(properties);
    }

    //? if <1.21.5 {
    /** Use the game's own swap logic, including occupied slots and binding curses. */
    private static final class Wearable extends Item implements Equipable {
        private Wearable(Properties properties) {
            super(properties);
        }

        @Override
        public EquipmentSlot getEquipmentSlot() {
            return EquipmentSlot.HEAD;
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            return swapWithEquipmentSlot(this, level, player, hand);
        }
    }
    //?}
}
