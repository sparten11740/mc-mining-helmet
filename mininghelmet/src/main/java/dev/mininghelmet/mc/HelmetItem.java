package dev.mininghelmet.mc;

import dev.mininghelmet.MiningHelmet;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
//? if <26.1 {
import net.minecraft.core.cauldron.CauldronInteraction;
import net.minecraft.world.item.Items;
//?}
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
//? if >=1.21 {
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.ItemLore;
//?} else {
/*import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import java.util.List;
import java.util.UUID;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.item.DyeableLeatherItem;
import net.minecraft.world.item.TooltipFlag;
*///?}
//? if >=1.21.5 {
/*import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
*///?} else {
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DispenserBlock;
//?}

/** Adapts the old Equipable interface and the newer equippable item component to the same head slot. */
public final class HelmetItem {
    /** The iron helmet's armor points. */
    private static final int ARMOR = 2;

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
        //? if >=1.21
        properties.component(DataComponents.LORE, new ItemLore(List.of(hint()))).attributes(armor());
        //? if >=1.21.5 {
        /*return new Item(properties.setId(ResourceKey.create(Registries.ITEM, id())).equippable(EquipmentSlot.HEAD));
        *///?} else
        return new Wearable(properties);
    }

    //? if >=1.21 {
    private static ItemAttributeModifiers armor() {
        AttributeModifier points = new AttributeModifier(id(), ARMOR, AttributeModifier.Operation.ADD_VALUE);
        return ItemAttributeModifiers.builder().add(Attributes.ARMOR, points, EquipmentSlotGroup.HEAD).build();
    }
    //?}

    /** Names the key as the player has it bound, since nothing else in the game does. */
    private static Component hint() {
        return Component.translatable("item.mininghelmet.mining_helmet.hint", Component.keybind(Lamp.KEY))
            .withStyle(style -> style.withColor(ChatFormatting.GRAY).withItalic(false));
    }

    /**
     * Lets a water cauldron wash the dye out and a dispenser put the helmet on, as they do for leather. Tags and item
     * components cover both in later versions.
     */
    public static void likeLeather(Item helmet) {
        //? if <1.21.5
        DispenserBlock.registerBehavior(helmet, ArmorItem.DISPENSE_ITEM_BEHAVIOR);
        //? if <1.21 {
        /*CauldronInteraction.WATER.put(helmet, CauldronInteraction.WATER.get(Items.LEATHER_HELMET));
        *///?} else if <26.1
        CauldronInteraction.WATER.map().put(helmet, CauldronInteraction.WATER.map().get(Items.LEATHER_HELMET));
    }

    //? if <1.21.5 {
    /** Use the game's own swap logic, including occupied slots and binding curses. */
    private static final class Wearable extends Item implements
        //? if <1.21
        /*DyeableLeatherItem,*/
        Equipable {
        //? if <1.21 {
        /*private static final Multimap<Attribute, AttributeModifier> WORN = ImmutableMultimap.of(Attributes.ARMOR,
            new AttributeModifier(UUID.fromString("f509ec7b-e002-4148-a75d-77abac259f0b"), "Armor modifier", ARMOR,
                AttributeModifier.Operation.ADDITION));
        *///?}

        private Wearable(Properties properties) {
            super(properties);
        }

        //? if <1.21 {
        /*@Override
        public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
            return slot == EquipmentSlot.HEAD ? WORN : super.getDefaultAttributeModifiers(slot);
        }

        @Override
        public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
            lines.add(hint());
        }
        *///?}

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
