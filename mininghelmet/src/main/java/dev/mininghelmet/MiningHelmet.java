package dev.mininghelmet;

import dev.mininghelmet.mc.HelmetItem;
import dev.mininghelmet.mc.Lamp;
import java.util.function.Function;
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

    /** Finds a helmet in the slots another mod adds. */
    private static Function<Player, ItemStack> otherSlots = player -> ItemStack.EMPTY;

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

    /** Lets a helmet shine from another mod's slots too. */
    public static void addSlots(Function<Player, ItemStack> slots) {
        otherSlots = slots;
    }

    public static boolean isHelmet(ItemStack stack) {
        return stack.getItem() instanceof HelmetItem;
    }

    public static boolean wornBy(Player player) {
        return isHelmet(helmet(player));
    }

    /** The helmet the player wears, or an empty stack. One on the head comes before any in another mod's slots. */
    public static ItemStack helmet(Player player) {
        ItemStack head = player.getItemBySlot(EquipmentSlot.HEAD);
        return isHelmet(head) ? head : otherSlots.apply(player);
    }

    /** Whether the player wears the helmet with its lamp switched on. */
    public static boolean lampOn(Player player) {
        return wornBy(player) && Lamp.isOn(helmet(player));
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
        boolean on = !Lamp.isOn(helmet(player));
        Lamp.set(helmet(player), on);
        player.level().playSound(null, player.getX(), player.getEyeY(), player.getZ(), SoundEvents.LEVER_CLICK,
            SoundSource.PLAYERS, 0.3F, on ? 1.6F : 1.3F);
    }
}
