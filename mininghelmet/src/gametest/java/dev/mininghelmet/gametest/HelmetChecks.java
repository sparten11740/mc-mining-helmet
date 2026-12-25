package dev.mininghelmet.gametest;

import dev.mininghelmet.client.NearbyLampChecks;
import dev.mininghelmet.mc.Helmet;
import dev.mininghelmet.mc.Lamp;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageSources;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmithingRecipe;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
//? if >=1.21 {
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
//?} else
/*import net.minecraft.world.SimpleContainer;*/
//? if >=1.21
import net.minecraft.core.component.DataComponents;
//? if >=1.21 <1.21.4
import net.minecraft.world.item.component.CustomModelData;

/** Compares each helmet with the game's own helmet of its material. */
final class HelmetChecks {
    private HelmetChecks() {
    }

    static void all(GameTestHelper helper) {
        checkMaterials(helper);
        checkSmithing(helper.getLevel());
        //? if <1.21.4
        checkWorn();
        for (Helmet helmet : Helmet.values()) {
            checkDispenser(helper, helmet.item());
        }
    }

    //? if <1.21.4 {
    /** The worn helmet is a copy with the numbers the models know, but one with a number of its own stays as it is. */
    private static void checkWorn() {
        ItemStack helmet = new ItemStack(Helmet.IRON.item());
        for (int[] numbers : new int[][] {{0, -1}, {1, 2}, {7, 7}}) {
            number(helmet, numbers[0]);
            ItemStack expected = helmet.copy();
            number(expected, numbers[1]);
            ItemStack before = helmet.copy();
            if (!ItemStack.matches(expected, Lamp.onHead(helmet)) || !ItemStack.matches(before, helmet)) {
                throw new IllegalStateException("Model " + numbers[0] + " must be worn as " + numbers[1]);
            }
        }
    }

    private static void number(ItemStack helmet, int model) {
        //? if >=1.21 {
        helmet.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(model));
        //?} else
        /*helmet.getOrCreateTag().putInt("CustomModelData", model);*/
    }
    //?}

    /** A dispenser puts the helmet on whoever stands before it. */
    private static void checkDispenser(GameTestHelper helper, Item helmet) {
        BlockPos site = new BlockPos(0, 2, 0);
        helper.setBlock(site, Blocks.AIR);
        helper.setBlock(site, Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, Direction.UP));
        BlockPos pos = helper.absolutePos(site);
        ServerLevel level = helper.getLevel();
        ((DispenserBlockEntity) level.getBlockEntity(pos)).setItem(0, new ItemStack(helmet));
        ArmorStand stand = new ArmorStand(level, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5);
        level.addFreshEntity(stand);
        level.getBlockState(pos).tick(level, pos, level.getRandom());
        if (!stand.getItemBySlot(EquipmentSlot.HEAD).is(helmet)) {
            throw new IllegalStateException("The dispenser did not put on " + helmet);
        }
        stand.discard();
    }

    /** Each helmet matches the game's own of its material, but the iron one never wears out. */
    private static void checkMaterials(GameTestHelper helper) {
        for (Helmet material : Helmet.values()) {
            ItemStack original = new ItemStack(plain(material));
            original.setDamageValue(7);
            ItemStack helmet = MiningHelmetTests.craft(helper.getLevel(),
                List.of(original, new ItemStack(Items.LANTERN)));
            expect(material, "item", material.item(), helmet.getItem());
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                expect(material, "protection as " + slot, attributes(original, slot), attributes(helmet, slot));
            }
            boolean wears = material != Helmet.IRON;
            expect(material, "durability", wears ? original.getMaxDamage() : 0, helmet.getMaxDamage());
            expect(material, "enchanting table", wears, helmet.isEnchantable());
            DamageSources sources = helper.getLevel().damageSources();
            expect(material, "burning", burns(original, sources), burns(helmet, sources));
            List<Enchantment> books = enchantments(helper.getLevel());
            expect(material, "Protection", true, books.get(0).canEnchant(helmet));
            expect(material, "Unbreaking", wears, books.get(1).canEnchant(helmet));
            if (wears) {
                expect(material, "kept wear", 7, helmet.getDamageValue());
                expect(material, "enchantability", enchantability(original), enchantability(helmet));
                Item ingot = material == Helmet.DIAMOND ? Items.DIAMOND : Items.NETHERITE_INGOT;
                expect(material, "repair", true, repairs(helmet, new ItemStack(ingot)));
            }
            int before = helmet.getDamageValue();
            Player wearer = NearbyLampChecks.player(helper);
            wearer.setItemSlot(EquipmentSlot.HEAD, helmet);
            hurt(helper.getLevel(), wearer, sources.cactus());
            expect(material, "wear from a hit", wears, helmet.getDamageValue() > before);
        }
    }

    private static Item plain(Helmet material) {
        return switch (material) {
            case IRON -> Items.IRON_HELMET;
            case DIAMOND -> Items.DIAMOND_HELMET;
            case NETHERITE -> Items.NETHERITE_HELMET;
        };
    }

    private static void expect(Helmet material, String what, Object expected, Object found) {
        if (!expected.equals(found)) {
            throw new IllegalStateException(material + ": expected " + what + " " + expected + ", not " + found);
        }
    }

    /** The smithing table turns diamond into netherite and keeps the wear, enchantments, dye and switch. */
    private static void checkSmithing(ServerLevel level) {
        ItemStack diamond = new ItemStack(Items.DIAMOND_HELMET);
        diamond.setDamageValue(7);
        MiningHelmetTests.protect(level, diamond);
        diamond = MiningHelmetTests.craft(level, List.of(diamond, new ItemStack(Items.LANTERN)));
        diamond = MiningHelmetTests.craft(level, List.of(diamond, new ItemStack(MiningHelmetTests.redDye())));
        Lamp.set(diamond, false);
        ItemStack netherite = smith(level, new ItemStack(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE), diamond,
            new ItemStack(Items.NETHERITE_INGOT));
        if (!netherite.is(Helmet.NETHERITE.item()) || Lamp.isOn(netherite)
            || Lamp.color(netherite) != Lamp.color(diamond) || netherite.getDamageValue() != 7
            || !MiningHelmetTests.enchantments(diamond).equals(MiningHelmetTests.enchantments(netherite))) {
            throw new IllegalStateException("Expected " + diamond + " in netherite, not " + netherite);
        }
    }

    private static ItemStack smith(ServerLevel level, ItemStack template, ItemStack base, ItemStack addition) {
        RecipeManager recipes = level.getServer().getRecipeManager();
        //? if >=1.21 {
        SmithingRecipeInput table = new SmithingRecipeInput(template, base, addition);
        SmithingRecipe recipe = recipes.getRecipeFor(RecipeType.SMITHING, table, level).orElseThrow().value();
        //?} else {
        /*SimpleContainer table = new SimpleContainer(template, base, addition);
        SmithingRecipe recipe = recipes.getRecipeFor(RecipeType.SMITHING, table, level).orElseThrow();
        *///?}
        //? if >=26.1 {
        /*return recipe.assemble(table);
        *///?} else
        return recipe.assemble(table, level.registryAccess());
    }

    private static Map<Object, Double> attributes(ItemStack stack, EquipmentSlot slot) {
        Map<Object, Double> amounts = new HashMap<>();
        //? if <1.21 {
        /*stack.getAttributeModifiers(slot).forEach((attribute, modifier) ->
            amounts.merge(attribute, modifier.getAmount(), Double::sum));
        *///?} else
        stack.forEachModifier(slot, (attribute, modifier) -> amounts.merge(attribute, modifier.amount(), Double::sum));
        return amounts;
    }

    private static Object enchantability(ItemStack stack) {
        //? if >=1.21.4 {
        /*return stack.get(DataComponents.ENCHANTABLE);
        *///?} else
        return stack.getItem().getEnchantmentValue();
    }

    private static boolean repairs(ItemStack stack, ItemStack with) {
        //? if >=1.21.4 {
        /*return stack.isValidRepairItem(with);
        *///?} else
        return stack.getItem().isValidRepairItem(stack, with);
    }

    private static boolean burns(ItemStack stack, DamageSources sources) {
        //? if <1.21 {
        /*return !stack.getItem().isFireResistant();
        *///?} else
        return stack.canBeHurtBy(sources.inFire());
    }

    private static void hurt(ServerLevel level, Player player, DamageSource source) {
        //? if >=1.21.4 {
        /*player.hurtServer(level, source, 4);
        *///?} else
        player.hurt(source, 4);
    }

    /** Protection and Unbreaking, which an anvil adds where they fit. */
    private static List<Enchantment> enchantments(ServerLevel level) {
        //? if <1.21 {
        /*return List.of(Enchantments.ALL_DAMAGE_PROTECTION, Enchantments.UNBREAKING);
        *///?} else {
        var every = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        return List.of(every.getOrThrow(Enchantments.PROTECTION).value(),
            every.getOrThrow(Enchantments.UNBREAKING).value());
        //?}
    }
}
