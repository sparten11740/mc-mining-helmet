package dev.mininghelmet;

import dev.mininghelmet.mc.Lamp;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.slf4j.LoggerFactory;

/** Common identity and equipment rules. The loader supplies the registered item once its registry is ready. */
public final class MiningHelmet {
    public static final String MOD_ID = "mininghelmet";
    public static final String ITEM = "mining_helmet";
    private static Supplier<Item> helmet;

    private MiningHelmet() {
    }

    public static void init(String loader, Supplier<Item> registered) {
        helmet = registered;
        LoggerFactory.getLogger(MOD_ID).info("Mining Helmet loaded on {}", loader);
    }

    public static Item item() {
        return helmet.get();
    }

    public static boolean wornBy(Player player) {
        return headItem(player).is(item());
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
     * be a cheat there. The server comes first: on one without the mod, Forge 1.20.1 unregisters the item.
     */
    public static boolean usable(Player player, BooleanSupplier served) {
        return served.getAsBoolean() && canSwitch(player);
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
