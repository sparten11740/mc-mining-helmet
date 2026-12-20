package dev.mininghelmet.mc;

import net.minecraft.world.item.ItemStack;
//? if >=1.21 {
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.item.component.DyedItemColor;
//?} else {
/*import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.DyeableLeatherItem;
*///?}
//? if >=1.21.4
/*import java.util.List;*/

/** The lamp's switch and color, stored on the helmet so they persist and reach every client with the item. */
public final class Lamp {
    /** The light of a helmet nobody has dyed. */
    public static final int WARM = 0xFFE0B0;
    /** The key binding that switches it, as the language files name it. */
    public static final String KEY = "key.mininghelmet.toggle_lamp";
    //? if <1.21.4
    private static final int OFF = 1;
    //? if <1.21
    /*private static final String MODEL = "CustomModelData";*/

    private Lamp() {
    }

    /** Whether the lamp is on, as a new helmet's is. The same data picks the dark model. */
    public static boolean isOn(ItemStack helmet) {
        //? if >=1.21.4 {
        /*CustomModelData data = helmet.get(DataComponents.CUSTOM_MODEL_DATA);
        return data == null || !Boolean.TRUE.equals(data.getBoolean(0));
        *///?} else if >=1.21 {
        CustomModelData data = helmet.get(DataComponents.CUSTOM_MODEL_DATA);
        return data == null || data.value() != OFF;
        //?} else {
        /*CompoundTag tag = helmet.getTag();
        return tag == null || tag.getInt(MODEL) != OFF;
        *///?}
    }

    public static void set(ItemStack helmet, boolean on) {
        //? if >=1.21 {
        if (on) {
            helmet.remove(DataComponents.CUSTOM_MODEL_DATA);
        } else {
            helmet.set(DataComponents.CUSTOM_MODEL_DATA, off());
        }
        //?} else {
        /*if (on) {
            helmet.removeTagKey(MODEL);
        } else {
            helmet.getOrCreateTag().putInt(MODEL, OFF);
        }
        *///?}
    }

    //? if >=1.21.4 {
    /*private static CustomModelData off() {
        return new CustomModelData(List.of(), List.of(true), List.of(), List.of());
    }
    *///?} else if >=1.21 {
    private static CustomModelData off() {
        return new CustomModelData(OFF);
    }
    //?}

    /**
     * The color the lamp shines in: the dyed one with its strongest channel raised to full. Mixed dyes get darker, but
     * the lamp should not.
     */
    public static int light(ItemStack helmet) {
        return fullBright(color(helmet));
    }

    static int fullBright(int color) {
        int red = color >> 16 & 0xFF;
        int green = color >> 8 & 0xFF;
        int blue = color & 0xFF;
        int most = Math.max(red, Math.max(green, blue));
        if (most == 0) {
            return 0xFFFFFF;
        }
        return red * 255 / most << 16 | green * 255 / most << 8 | blue * 255 / most;
    }

    /** The opaque tint of the model's parts: the glass takes the light's color and the bulb in it stays white. */
    public static int tint(ItemStack helmet, int index) {
        return index == 0 ? 0xFF000000 | light(helmet) : -1;
    }

    /** The dyed color as {@code 0xRRGGBB}, or {@link #WARM}. */
    public static int color(ItemStack helmet) {
        //? if >=1.21 {
        DyedItemColor dyed = helmet.get(DataComponents.DYED_COLOR);
        return dyed == null ? WARM : dyed.rgb() & 0xFFFFFF;
        //?} else {
        /*return helmet.getItem() instanceof DyeableLeatherItem dyeable && dyeable.hasCustomColor(helmet)
            ? dyeable.getColor(helmet) & 0xFFFFFF : WARM;
        *///?}
    }
}
