package dev.mininghelmet.mc;

import dev.mininghelmet.MiningHelmet;
import java.util.Arrays;
import java.util.Objects;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
//? if >=1.21 {
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.ItemLore;
//?}
//? if >=1.21.4 {
/*import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorMaterials;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.Equippable;
*///?} else {
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ArmorMaterials;
//?}
//? if >=1.21 <1.21.4
import net.minecraft.core.Holder;
//? if >=26.4
/*import net.minecraft.core.dispenser.DispenseBehaviorIds;*/
//? if <26.1 {
import net.minecraft.core.cauldron.CauldronInteraction;
import net.minecraft.world.item.Items;
//?}

/** The helmets. Each protects as the game's own helmet of its material does. */
public enum Helmet {
    /** Never wears out, so nobody loses a first lamp in the dark. */
    IRON("mining_helmet", ArmorMaterials.IRON, 0),
    DIAMOND("diamond_mining_helmet", ArmorMaterials.DIAMOND, 363),
    NETHERITE("netherite_mining_helmet", ArmorMaterials.NETHERITE, 407);

    private final String path;
    //? if >=1.21 <1.21.4 {
    private final Holder<ArmorMaterial> material;
    //?} else
    /*private final ArmorMaterial material;*/
    /** The hits it takes, or 0 for a helmet that never wears out. */
    private final int durability;
    private Item item;

    //? if >=1.21 <1.21.4 {
    Helmet(String path, Holder<ArmorMaterial> material, int durability) {
    //?} else
    /*Helmet(String path, ArmorMaterial material, int durability) {*/
        this.path = path;
        this.material = material;
        this.durability = durability;
    }

    public String path() {
        return path;
    }

    public ResourceLocation id() {
        //? if <1.21 {
        /*return new ResourceLocation(MiningHelmet.MOD_ID, path);
        *///?} else
        return ResourceLocation.fromNamespaceAndPath(MiningHelmet.MOD_ID, path);
    }

    /** Creates the item, once, when the loader registers it. */
    public Item create() {
        Item.Properties properties = properties().stacksTo(1);
        if (durability > 0) {
            properties.durability(durability);
        }
        if (this == NETHERITE) {
            properties.fireResistant();
        }
        //? if >=1.21
        properties.component(DataComponents.LORE, new ItemLore(List.of(HelmetItem.hint())));
        //? if >=1.21.4 {
        /*properties.setId(ResourceKey.create(Registries.ITEM, id()))
            .attributes(material.createAttributes(ArmorType.HELMET))
            // Without the material's own model the game draws the item on the head.
            .component(DataComponents.EQUIPPABLE,
                Equippable.builder(EquipmentSlot.HEAD).setEquipSound(material.equipSound()).build());
        //? if >=26.4
        /^properties.dispensed(DispenseBehaviorIds.EQUIPMENT);^/
        if (durability > 0) {
            properties.enchantable(material.enchantmentValue()).repairable(material.repairIngredient());
        }
        item = new HelmetItem(properties);
        *///?} else
        item = new HelmetItem(material, properties);
        return item;
    }

    private static Item.Properties properties() {
        //? if <1.21 {
        /*// Armor takes its material's durability here, even where it should have none.
        return new Item.Properties() {
            @Override
            public Item.Properties defaultDurability(int hits) {
                return this;
            }
        };
        *///?} else
        return new Item.Properties();
    }

    public Item item() {
        return Objects.requireNonNull(item, path);
    }

    public static Item[] items() {
        return Arrays.stream(values()).map(Helmet::item).toArray(Item[]::new);
    }

    /** Lists every helmet in the creative inventory. */
    public static void list(CreativeModeTab.Output tab) {
        for (Helmet helmet : values()) {
            tab.accept(helmet.item());
        }
    }

    /** Lets a water cauldron wash the dye out, as it does for leather. A tag does it in later versions. */
    public static void makeWashable() {
        //? if <1.21 {
        /*var water = CauldronInteraction.WATER;
        *///?} else if <26.1
        var water = CauldronInteraction.WATER.map();
        //? if <26.1 {
        for (Item helmet : items()) {
            water.put(helmet, water.get(Items.LEATHER_HELMET));
        }
        //?}
    }
}
