package dev.mininghelmet;

import dev.mininghelmet.mc.HelmetItem;
import dev.mininghelmet.mc.Lamp;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.slf4j.LoggerFactory;

/** The mod's identity and what a worn helmet does, on every loader. */
public final class MiningHelmet {
    public static final String MOD_ID = "mininghelmet";

    private MiningHelmet() {
    }

    public static void init(String loader) {
        LoggerFactory.getLogger(MOD_ID).info("Mining Helmet loaded on {}", loader);
    }

    /** A name of this mod's own, as the game wants it. */
    public static ResourceLocation id(String path) {
        //? if <1.21 {
        /*return new ResourceLocation(MOD_ID, path);
        *///?} else
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    public static boolean wornBy(Player player) {
        return headItem(player).getItem() instanceof HelmetItem;
    }

    public static ItemStack headItem(Player player) {
        return player.getItemBySlot(EquipmentSlot.HEAD);
    }

    /** Whether the player wears the helmet with its lamp switched on. */
    public static boolean lampOn(Player player) {
        return wornBy(player) && Lamp.isOn(headItem(player));
    }

    /** Whether the player has a lamp on and a hand to switch it with, which spectators and the dead have not. */
    public static boolean canSwitch(Player player) {
        return wornBy(player) && player.isAlive() && !player.isSpectator();
    }

    /**
     * Whether a client may work its player's lamp. On a server without the mod the others can't have one, so it would
     * be a cheat there.
     */
    public static boolean usable(Player player, boolean served) {
        return served && canSwitch(player);
    }

    /** Flips the worn helmet's lamp with a click others can hear. Runs on the server. */
    public static void toggleLamp(Player player) {
        if (!canSwitch(player)) {
            return;
        }
        boolean on = !Lamp.isOn(headItem(player));
        Lamp.set(headItem(player), on);
        player.level().playSound(null, player.getX(), player.getEyeY(), player.getZ(), SoundEvents.LEVER_CLICK,
            SoundSource.PLAYERS, 0.3F, on ? 1.6F : 1.3F);
    }
}
