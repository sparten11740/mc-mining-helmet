#!/usr/bin/env node
// The three recipe formats, plus the item definition required since 1.21.4.
import { mkdirSync, writeFileSync } from "node:fs";
import { dirname, join } from "node:path";
import { TREE, treeProperties } from "./nodes.mjs";

const { mod_id: mod } = treeProperties();
const item = "mining_helmet";

function write(format, path, data) {
  const file = join(TREE, "src/generated", format, path);
  mkdirSync(dirname(file), { recursive: true });
  writeFileSync(file, JSON.stringify(data, null, 2) + "\n");
}

for (const format of ["1.20.1", "1.21.1", "1.21.4"]) {
  const old = format === "1.20.1";
  const modern = format === "1.21.4";
  const ingredients = ["minecraft:iron_helmet", "minecraft:lantern"];
  write(format, `data/${mod}/${old ? "recipes" : "recipe"}/${item}.json`, {
    type: "minecraft:crafting_shapeless",
    category: "equipment",
    ingredients: modern ? ingredients : ingredients.map((item) => ({ item })),
    result: { [old ? "item" : "id"]: `${mod}:${item}`, count: 1 },
  });
  if (modern) {
    write(format, `assets/${mod}/items/${item}.json`, {
      model: { type: "minecraft:model", model: `${mod}:item/${item}` },
    });
  }
}
