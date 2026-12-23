package dev.mininghelmet.gametest;

import dev.mininghelmet.MiningHelmet;
import dev.mininghelmet.client.BlockGlowChecks;
import dev.mininghelmet.client.NearbyLampChecks;
import dev.mininghelmet.mc.Lamp;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.ServerAdvancementManager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
//? if >=1.21 {
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.CraftingInput;
//?} else {
/*import net.minecraft.core.NonNullList;
import net.minecraft.world.inventory.TransientCraftingContainer;
*///?}
//? if >=26.2
/*import net.minecraft.world.item.DyeColor;*/

/** Runs in a real server without any client classes or Luminel installed. */
public final class MiningHelmetTests {
    public static final String SITE = "empty";
    public static final int MAX_TICKS = 100;

    private MiningHelmetTests() {
    }

    public static void all(GameTestHelper helper, Function<ServerLevel, ServerPlayer> players) {
        ServerPlayer player = players.apply(helper.getLevel());
        ItemStack stack = checkCraft(helper.getLevel());
        if (stack.getMaxStackSize() != 1 || stack.isDamageableItem()
            || player.getEquipmentSlotForItem(stack) != EquipmentSlot.HEAD) {
            throw new IllegalStateException("The helmet must be a non-stackable head item that never wears out");
        }
        checkArmor(stack);
        player.setItemSlot(EquipmentSlot.MAINHAND, stack);
        check(player, false);
        player.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        player.setItemSlot(EquipmentSlot.HEAD, stack);
        check(player, true);
        if (!MiningHelmet.usable(player, true) || MiningHelmet.usable(player, false)) {
            throw new IllegalStateException("The lamp must work only where the server has the mod");
        }
        checkSwitch(player);
        NearbyLampChecks.check(helper, player, stack);
        new BlockGlowChecks(player, helper.absolutePos(new BlockPos(0, 4, 0))).all();
        checkDye(helper, player, stack);
        checkUnlock(helper.getLevel());
        player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        MiningHelmet.toggleLamp(player);
        check(player, false);
        markPlayed();
        helper.succeed();
    }

    /** An iron helmet and a lantern make the helmet in either order, and it keeps any enchantments. */
    private static ItemStack checkCraft(ServerLevel level) {
        ItemStack lantern = new ItemStack(Items.LANTERN);
        ItemStack plain = craft(level, List.of(new ItemStack(Items.IRON_HELMET), lantern));
        ItemStack iron = new ItemStack(Items.IRON_HELMET);
        protect(level, iron);
        ItemStack enchanted = craft(level, List.of(lantern, iron));
        if (!plain.is(MiningHelmet.item()) || plain.isEnchanted() || !enchanted.is(MiningHelmet.item())
            || !enchanted.isEnchanted() || !enchantments(iron).equals(enchantments(enchanted))) {
            throw new IllegalStateException("Expected a plain and an enchanted helmet: " + plain + ", " + enchanted);
        }
        return enchanted;
    }

    /** On the head it gives as many armor points as an iron helmet, and none in the hand. */
    private static void checkArmor(ItemStack helmet) {
        double iron = armor(new ItemStack(Items.IRON_HELMET), EquipmentSlot.HEAD);
        double worn = armor(helmet, EquipmentSlot.HEAD);
        double held = armor(helmet, EquipmentSlot.MAINHAND);
        if (iron <= 0 || worn != iron || held != 0) {
            throw new IllegalStateException("Expected " + iron + " armor worn and 0 held, not " + worn + ", " + held);
        }
    }

    private static double armor(ItemStack stack, EquipmentSlot slot) {
        //? if <1.21 {
        /*return stack.getAttributeModifiers(slot).get(Attributes.ARMOR).stream()
            .mapToDouble(modifier -> modifier.getAmount()).sum();
        *///?} else {
        double[] points = {0};
        stack.forEachModifier(slot, (attribute, modifier) -> {
            if (attribute.equals(Attributes.ARMOR)) {
                points[0] += modifier.amount();
            }
        });
        return points[0];
        //?}
    }

    private static Object enchantments(ItemStack stack) {
        //? if <1.21 {
        /*return stack.getEnchantmentTags();
        *///?} else
        return stack.getEnchantments();
    }

    private static void protect(ServerLevel level, ItemStack iron) {
        //? if <1.21 {
        /*iron.enchant(Enchantments.ALL_DAMAGE_PROTECTION, 3);
        *///?} else {
        iron.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .getOrThrow(Enchantments.PROTECTION), 3);
        //?}
    }

    private static void check(ServerPlayer player, boolean expected) {
        if (MiningHelmet.wornBy(player) != expected) {
            throw new IllegalStateException("Expected helmet in head slot to be " + expected);
        }
    }

    /** The lamp starts on, and each press flips it. Back on, the helmet is as good as new. */
    private static void checkSwitch(ServerPlayer player) {
        for (boolean expected : new boolean[] {true, false, true}) {
            if (MiningHelmet.lampOn(player) != expected) {
                throw new IllegalStateException("Expected the lamp to be " + (expected ? "on" : "off"));
            }
            MiningHelmet.toggleLamp(player);
        }
        MiningHelmet.toggleLamp(player);
    }

    /** Crafts the switched-off helmet with red dye: the light turns red and the switch stays as it was. */
    private static void checkDye(GameTestHelper helper, ServerPlayer player, ItemStack helmet) {
        ServerLevel level = helper.getLevel();
        ItemStack off = helmet.copy();
        Lamp.set(off, false);
        ItemStack dyed = craft(level, List.of(off, new ItemStack(redDye())));
        int color = Lamp.color(dyed);
        int red = color >> 16 & 0xFF;
        if (Lamp.color(helmet) != Lamp.WARM || !dyed.is(MiningHelmet.item()) || Lamp.isOn(dyed)
            || !dyed.isEnchanted() || red <= 2 * (color >> 8 & 0xFF) || red <= 2 * (color & 0xFF)) {
            throw new IllegalStateException("Expected a red, switched-off helmet, not " + dyed + " in " + color);
        }
        checkWash(helper, player, dyed);
    }

    /** A water cauldron takes the dye out of the helmet in the player's hand. */
    private static void checkWash(GameTestHelper helper, ServerPlayer player, ItemStack dyed) {
        BlockPos site = new BlockPos(0, 2, 0);
        helper.setBlock(site, Blocks.WATER_CAULDRON);
        BlockPos cauldron = helper.absolutePos(site);
        player.setItemSlot(EquipmentSlot.MAINHAND, dyed);
        player.gameMode.useItemOn(player, helper.getLevel(), dyed, InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(cauldron), Direction.UP, cauldron, false));
        ItemStack washed = player.getItemBySlot(EquipmentSlot.MAINHAND);
        if (!washed.is(MiningHelmet.item()) || Lamp.color(washed) != Lamp.WARM || Lamp.isOn(washed)) {
            throw new IllegalStateException("Expected the dye washed out and the switch kept, not " + washed);
        }
        player.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
    }

    /** The recipe book learns the recipe from an advancement, which a parse error would only log. */
    private static void checkUnlock(ServerLevel level) {
        ServerAdvancementManager advancements = level.getServer().getAdvancements();
        //? if <1.21 {
        /*ResourceLocation id = new ResourceLocation(MiningHelmet.MOD_ID, "recipes/tools/" + MiningHelmet.ITEM);
        boolean known = advancements.getAdvancement(id) != null;
        *///?} else {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(MiningHelmet.MOD_ID,
            "recipes/tools/" + MiningHelmet.ITEM);
        boolean known = advancements.get(id) != null;
        //?}
        if (!known) {
            throw new IllegalStateException("No advancement unlocks the recipe");
        }
    }

    private static Item redDye() {
        //? if >=26.2 {
        /*return Items.DYE.pick(DyeColor.RED);
        *///?} else
        return Items.RED_DYE;
    }

    private static ItemStack craft(ServerLevel level, List<ItemStack> items) {
        RecipeManager recipes = level.getServer().getRecipeManager();
        //? if >=1.21 {
        CraftingInput grid = CraftingInput.of(items.size(), 1, items);
        CraftingRecipe recipe = recipes.getRecipeFor(RecipeType.CRAFTING, grid, level).orElseThrow().value();
        //? if >=26.1 {
        /*return recipe.assemble(grid);
        *///?} else
        return recipe.assemble(grid, level.registryAccess());
        //?} else {
        /*NonNullList<ItemStack> slots = NonNullList.of(ItemStack.EMPTY, items.toArray(ItemStack[]::new));
        TransientCraftingContainer grid = new TransientCraftingContainer(null, items.size(), 1, slots);
        CraftingRecipe recipe = recipes.getRecipeFor(RecipeType.CRAFTING, grid, level).orElseThrow();
        return recipe.assemble(grid, level.registryAccess());
        *///?}
    }

    private static void markPlayed() {
        Path file = Path.of(System.getProperty("mininghelmet.played"));
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, "1");
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
