package dev.mininghelmet;

import java.util.function.Supplier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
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
        return player.getItemBySlot(EquipmentSlot.HEAD).is(item());
    }
}
