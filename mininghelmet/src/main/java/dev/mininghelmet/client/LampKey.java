package dev.mininghelmet.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.mininghelmet.mc.Lamp;
import net.minecraft.client.KeyMapping;

/** The key that switches the worn helmet's lamp. It works without Luminel too. */
public final class LampKey {
    public static final KeyMapping KEY = new KeyMapping(Lamp.KEY, InputConstants.KEY_H,
        //? if >=1.21.11 {
        /*KeyMapping.Category.GAMEPLAY);
        *///?} else
        "key.categories.gameplay");

    private static boolean held;

    private LampKey() {
    }

    /** Whether the key went down since the last tick. A held key repeats its clicks, which must not count. */
    static boolean pressed() {
        boolean clicked = false;
        while (KEY.consumeClick()) {
            clicked = true;
        }
        boolean fresh = clicked && !held;
        held = KEY.isDown();
        return fresh;
    }
}
