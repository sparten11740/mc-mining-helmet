package dev.mininghelmet.client;

import dev.mininghelmet.MiningHelmet;
import java.util.function.BooleanSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;

/** What each loader runs at the end of a client tick. It touches Luminel's classes only where that is installed. */
public final class LampClient {
    private static final BlockGlow GLOW = new BlockGlow();

    private LampClient() {
    }

    /**
     * Sends the key presses and lights the local player's lamp.
     *
     * @param served whether the server has this mod
     * @param send asks the server to switch the lamp
     */
    public static void tick(boolean luminel, BooleanSupplier served, Runnable send) {
        Player player = Minecraft.getInstance().player;
        boolean usable = player != null && MiningHelmet.usable(player, served);
        if (LampKey.pressed() && usable) {
            send.run();
        }
        boolean on = usable && MiningHelmet.lampOn(player);
        if (luminel) {
            Headlamp.tick(player, on);
        }
        GLOW.tick(on && !(luminel && Headlamp.draws()) ? player : null);
    }
}
