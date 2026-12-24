package dev.mininghelmet.mc;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
//? if >=1.21.4 {
/*import net.minecraft.world.item.Item;
*///?} else {
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
//?}
//? if >=1.21 <1.21.4
import net.minecraft.core.Holder;
//? if <1.21 {
/*import java.util.List;
import net.minecraft.world.item.DyeableLeatherItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
*///?}

/** Any of the {@linkplain Helmet helmets}. Before 1.21.4 only armor items wear out as their wearer is hit. */
//? if >=1.21 <1.21.4 {
public final class HelmetItem extends ArmorItem {
    HelmetItem(Holder<ArmorMaterial> material, Properties properties) {
        super(material, Type.HELMET, properties);
    }
//?} else if >=1.21.4 {
/*public final class HelmetItem extends Item {
    HelmetItem(Properties properties) {
        super(properties);
    }
*///?} else {
/*public final class HelmetItem extends ArmorItem implements DyeableLeatherItem {
    HelmetItem(ArmorMaterial material, Properties properties) {
        super(material, Type.HELMET, properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(hint());
    }
*///?}

    /** Names the key as the player has it bound, since nothing else in the game does. */
    static Component hint() {
        return Component.translatable("item.mininghelmet.mining_helmet.hint", Component.keybind(Lamp.KEY))
            .withStyle(style -> style.withColor(ChatFormatting.GRAY).withItalic(false));
    }
}
