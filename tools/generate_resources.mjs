#!/usr/bin/env node
// The recipes, dye data and lit model in four formats, plus the item definition required since 1.21.4. Writes
// src/generated afresh, so nothing it no longer makes stays behind.
import { mkdirSync, readFileSync, rmSync, writeFileSync } from "node:fs";
import { dirname, join } from "node:path";
import { HELMETS, TREE, treeProperties } from "./nodes.mjs";

const { mod_id: mod } = treeProperties();
const FIRST = "mining_helmet";
const GENERATED = join(TREE, "src/generated");
const ASSETS = join(TREE, "src/main/resources/assets", mod);
// The undyed light, from the code that shines it, as a signed ARGB number.
const lamp = readFileSync(join(TREE, "src/main/java/dev/mininghelmet/mc/Lamp.java"), "utf8");
const WARM = Number(`0xFF${lamp.match(/int WARM = 0x([0-9A-F]{6});/)[1]}`) | 0;
// How a model says that a part glows. NeoForge 1.21.1 refuses a model that holds Forge's key, so each has only its own.
const FULL = { block_light: 15, sky_light: 15 };
const GLOW = { "1.20.1": { forge_data: FULL }, "1.21.1": { neoforge_data: FULL }, "1.21.4": { light_emission: 15 },
  "26.1": { light_emission: 15 } };

/** JSON with each list of numbers and each face on one line, as the model is written by hand. */
function text(data) {
  return `${JSON.stringify(data, null, 2)
    .replace(/\[\s+([-\d.,\s]+?)\s+\]/g, (_, list) => `[${list.split(/,\s*/).join(", ")}]`)
    .replace(/\{\n\s+("uv": [^{}]*?)\n\s+\}/g, (_, face) => `{ ${face.replace(/\n\s+/g, " ")} }`)}\n`;
}

function write(format, path, data) {
  const file = join(GENERATED, format, path);
  mkdirSync(dirname(file), { recursive: true });
  writeFileSync(file, text(data));
}

/** Before 1.21.4 the lit model itself names the dark one, for a lamp switched off. */
function darkOverride(item) {
  return [{ predicate: { custom_model_data: 1 }, model: `${mod}:item/${item}_off` }];
}

/** The dark model with clear glass in it, its tinted faces glowing. */
function litModel(format, modern) {
  const dark = JSON.parse(readFileSync(join(ASSETS, `models/item/${FIRST}_off.json`), "utf8"));
  const tinted = (element) => Object.values(element.faces).some((face) => face.tintindex !== undefined);
  return {
    ...dark,
    textures: { ...dark.textures, glass: `${mod}:item/${FIRST}_glass` },
    elements: dark.elements.map((element) => (tinted(element) ? { ...element, ...GLOW[format] } : element)),
    ...(modern ? {} : { overrides: darkOverride(FIRST) }),
  };
}

/** The item definition: the dark model by the lamp's switch, the glass in the dye's color, the bulb white. */
function definition(item) {
  const tints = [{ type: "minecraft:dye", default: WARM }, { type: "minecraft:constant", value: -1 }];
  const model = (name) => ({ type: "minecraft:model", model: name, tints });
  return {
    model: {
      type: "minecraft:condition",
      property: "minecraft:custom_model_data",
      on_true: model(`${mod}:item/${item}_off`),
      on_false: model(`${mod}:item/${item}`),
    },
  };
}

/** Puts a recipe in the recipe book once the player has held any of these. */
function unlock(recipe, held) {
  const criteria = Object.fromEntries(held.map((name) => [`has_${name.split(":")[1]}`, {
    trigger: "minecraft:inventory_changed",
    conditions: { items: [{ items: [name] }] },
  }]));
  return { parent: "minecraft:recipes/root", criteria, requirements: [Object.keys(criteria)],
    rewards: { recipes: [recipe] } };
}

/** A helmet's model in its own metal: the first helmet's shape in another texture. */
function recolored(item, suffix, old) {
  return {
    parent: `${mod}:item/${FIRST}${suffix}`,
    textures: { particle: `${mod}:item/${item}`, helmet: `${mod}:item/${item}` },
    ...(old && !suffix ? { overrides: darkOverride(item) } : {}),
  };
}

rmSync(GENERATED, { recursive: true, force: true });
for (const format of Object.keys(GLOW)) {
  const oldest = format === "1.20.1";
  const modern = format === "1.21.4" || format === "26.1";
  const recipes = `data/${mod}/${oldest ? "recipes" : "recipe"}`;
  const unlocks = `data/${mod}/${oldest ? "advancements" : "advancement"}/recipes/tools`;
  const tag = (path, values) => write(format, `data/minecraft/tags/item/${path}.json`, { values });
  const recipe = (name, held, data) => {
    write(format, `${recipes}/${name}.json`, data);
    write(format, `${unlocks}/${name}.json`, unlock(`${mod}:${name}`, held));
  };
  const ingredient = (item) => (modern ? item : { item });
  const lantern = "minecraft:lantern";
  for (const [item, plain] of Object.entries(HELMETS)) {
    const id = `${mod}:${item}`;
    const helmet = `minecraft:${plain}`;
    // Both types keep the plain helmet's enchantments. The game has had its own since 1.21.2.
    recipe(item, [helmet, lantern], modern ? {
      type: "minecraft:crafting_transmute",
      category: "equipment",
      input: helmet,
      material: lantern,
      result: { id },
    } : {
      type: `${mod}:upgrade`,
      category: "equipment",
      ingredients: [{ item: helmet }, { item: lantern }],
      result: { [oldest ? "item" : "id"]: id, count: 1 },
    });
    // 1.20.1 asks the item's class whether dye takes. From 26.1 each dyeable item has a recipe of its own.
    if (format === "26.1") {
      recipe(`${item}_dyed`, [id],
        { type: "minecraft:crafting_dye", category: "misc", dye: "#minecraft:dyes", target: id, result: { id } });
    }
    if (item === FIRST) {
      write(format, `assets/${mod}/models/item/${item}.json`, litModel(format, modern));
    } else {
      for (const suffix of ["", "_off"]) {
        write(format, `assets/${mod}/models/item/${item}${suffix}.json`, recolored(item, suffix, !modern));
      }
    }
    if (modern) write(format, `assets/${mod}/items/${item}.json`, definition(item));
  }
  // Forge 1.20.1 loads a mod's files as a pack only with this beside them.
  if (oldest) {
    write(format, "pack.mcmeta", { pack: { description: "Mining Helmet's assets and data", pack_format: 15 } });
  }
  // The smithing table keeps what is stored on the helmet, as it does for the game's own.
  const netherite = `${mod}:netherite_mining_helmet`;
  recipe("netherite_mining_helmet_smithing", ["minecraft:netherite_ingot"], {
    type: "minecraft:smithing_transform",
    template: ingredient("minecraft:netherite_upgrade_smithing_template"),
    base: ingredient(`${mod}:diamond_mining_helmet`),
    addition: modern ? "#minecraft:netherite_tool_materials" : ingredient("minecraft:netherite_ingot"),
    result: { [oldest ? "item" : "id"]: netherite },
  });
  // 1.20.1 goes by the items' class here too.
  if (!oldest) {
    const all = Object.keys(HELMETS).map((item) => `${mod}:${item}`);
    tag(format === "26.1" ? "cauldron_can_remove_dye" : "dyeable", all);
    tag("enchantable/head_armor", all);
    tag("enchantable/equippable", all);
    // The first never wears out. The helmets don't join #head_armor, as a trim would not show on them.
    tag("enchantable/durability", all.filter((id) => id !== `${mod}:${FIRST}`));
  }
}
