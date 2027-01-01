#!/usr/bin/env node
// The recipes, dye data, Curios' slot and the helmets' looks in four formats. Writes src/generated afresh, so nothing
// it no longer makes stays behind.
import { mkdirSync, rmSync, writeFileSync } from "node:fs";
import { dirname, join } from "node:path";
import { LOOKS, looks } from "./models.mjs";
import { HELMETS, TREE, treeProperties } from "./nodes.mjs";

const { mod_id: mod } = treeProperties();
const FIRST = "mining_helmet";
const GENERATED = join(TREE, "src/generated");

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
for (const format of LOOKS) {
  Object.entries(looks(format)).forEach(([path, data]) => write(format, path, data));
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
  const all = Object.keys(HELMETS).map((item) => `${mod}:${item}`);
  // Curios gives players its head slot, and our helmets fit in it. Without Curios nothing uses these.
  write(format, `data/${mod}/curios/entities/player.json`, { entities: ["player"], slots: ["head"] });
  write(format, `data/curios/tags/${oldest ? "items" : "item"}/head.json`, { values: all });
  // 1.20.1 goes by the items' class here too.
  if (!oldest) {
    tag(format === "26.1" ? "cauldron_can_remove_dye" : "dyeable", all);
    tag("enchantable/head_armor", all);
    tag("enchantable/equippable", all);
    // The first never wears out. The helmets don't join #head_armor, as a trim would not show on them.
    tag("enchantable/durability", all.filter((id) => id !== `${mod}:${FIRST}`));
  }
}
