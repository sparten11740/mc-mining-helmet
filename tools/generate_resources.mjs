#!/usr/bin/env node
// The recipes, dye data and lit model in four formats, plus the item definition required since 1.21.4. Writes
// src/generated afresh, so nothing it no longer makes stays behind.
import { mkdirSync, readFileSync, rmSync, writeFileSync } from "node:fs";
import { dirname, join } from "node:path";
import { TREE, treeProperties } from "./nodes.mjs";

const { mod_id: mod } = treeProperties();
const item = "mining_helmet";
const id = `${mod}:${item}`;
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

/** The dark model with clear glass in it, its tinted faces glowing. Before 1.21.4 it names the dark one itself. */
function litModel(format, modern) {
  const dark = JSON.parse(readFileSync(join(ASSETS, `models/item/${item}_off.json`), "utf8"));
  const tinted = (element) => Object.values(element.faces).some((face) => face.tintindex !== undefined);
  return {
    ...dark,
    textures: { ...dark.textures, glass: `${mod}:item/${item}_glass` },
    elements: dark.elements.map((element) => (tinted(element) ? { ...element, ...GLOW[format] } : element)),
    ...(modern ? {} : { overrides: [{ predicate: { custom_model_data: 1 }, model: `${mod}:item/${item}_off` }] }),
  };
}

/** The item definition: the dark model by the lamp's switch, the glass in the dye's color, the bulb white. */
function definition() {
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

rmSync(GENERATED, { recursive: true, force: true });
for (const format of Object.keys(GLOW)) {
  const old = format === "1.20.1";
  const modern = format === "1.21.4" || format === "26.1";
  const recipes = `data/${mod}/${old ? "recipes" : "recipe"}`;
  const unlocks = `data/${mod}/${old ? "advancements" : "advancement"}/recipes/tools`;
  const [helmet, lantern] = ["minecraft:iron_helmet", "minecraft:lantern"];
  // Both types keep the iron helmet's enchantments. The game has had its own since 1.21.2.
  write(format, `${recipes}/${item}.json`, modern ? {
    type: "minecraft:crafting_transmute",
    category: "equipment",
    input: helmet,
    material: lantern,
    result: { id },
  } : {
    type: `${mod}:upgrade`,
    category: "equipment",
    ingredients: [{ item: helmet }, { item: lantern }],
    result: { [old ? "item" : "id"]: id, count: 1 },
  });
  write(format, `${unlocks}/${item}.json`, unlock(id, [helmet, lantern]));
  write(format, `assets/${mod}/models/item/${item}.json`, litModel(format, modern));
  if (modern) write(format, `assets/${mod}/items/${item}.json`, definition());
  // 1.20.1 asks the item's class whether dye takes. From 26.1 each dyeable item has a recipe of its own.
  if (format === "26.1") {
    write(format, `${recipes}/${item}_dyed.json`, {
      type: "minecraft:crafting_dye",
      category: "misc",
      dye: "#minecraft:dyes",
      target: id,
      result: { id },
    });
    write(format, `${unlocks}/${item}_dyed.json`, unlock(`${id}_dyed`, [id]));
    write(format, "data/minecraft/tags/item/cauldron_can_remove_dye.json", { values: [id] });
  } else if (!old) {
    write(format, "data/minecraft/tags/item/dyeable.json", { values: [id] });
  }
}
