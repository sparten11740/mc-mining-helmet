// node --test tools/*.test.mjs
// The language files naming the same things, each key the code asks for among them, and the models finding each other.

import assert from "node:assert/strict";
import { existsSync, readdirSync, readFileSync } from "node:fs";
import { join } from "node:path";
import { test } from "node:test";
import { LOOKS, looks, VANILLA } from "./models.mjs";
import { HELMETS, TREE } from "./nodes.mjs";

const LANG = join(TREE, "src/main/resources/assets/mininghelmet/lang");
const CODE = join(TREE, "src/main/java");
const read = (name) => JSON.parse(readFileSync(join(LANG, name), "utf8"));

test("every language names what English does, with the same placeholders", () => {
  const english = read("en_us.json");
  for (const file of readdirSync(LANG)) {
    const other = read(file);
    assert.deepEqual(Object.keys(other).sort(), Object.keys(english).sort(), file);
    for (const [key, text] of Object.entries(other)) {
      assert.equal(text.split("%s").length, english[key].split("%s").length, `${file} ${key}`);
    }
  }
});

test("English names every key the code asks for", () => {
  const english = read("en_us.json");
  const sources = readdirSync(CODE, { recursive: true }).filter((file) => file.endsWith(".java"))
    .map((file) => readFileSync(join(CODE, file), "utf8")).join("\n");
  const asked = [...sources.matchAll(/"((?:key|item|message|pack)\.mininghelmet\.[a-z_.]+)"/g)]
    .map((match) => match[1]);
  assert.ok(asked.length >= 2);
  asked.push(...Object.keys(HELMETS).map((item) => `item.mininghelmet.${item}`),
    "pack.mininghelmet.vanilla.description");
  asked.forEach((key) => assert.ok(key in english, key));
});

const RESOURCES = join(TREE, "src/main/resources");
const drawn = "assets/mininghelmet/models/item/mining_helmet_off.json";
const model = (files, path) => files[path] ?? JSON.parse(readFileSync(join(RESOURCES, path), "utf8"));

/** Every value under one of these keys, however deep. */
function named(data, keys) {
  return Object.entries(data ?? {}).flatMap(([key, value]) => {
    if (typeof value === "string") return keys.includes(key) ? [value] : [];
    return typeof value === "object" ? named(value, keys) : [];
  });
}

test("every model and picture of ours that a look names is there, and none is left over", () => {
  const used = new Set();
  for (const format of LOOKS) {
    const files = { ...looks(format), [drawn]: model({}, drawn) };
    for (const [path, data] of Object.entries(files)) {
      // The pack's own files come first, then the default ones below them.
      const roots = path.startsWith(VANILLA) ? [`${VANILLA}/`, ""] : [""];
      const wanted = [
        ...named(data, ["model", "parent"]).map((name) => ["models", name, "json"]),
        ...named(data.textures, Object.keys(data.textures ?? {})).map((name) => ["textures", name, "png"]),
      ].filter(([, name]) => name.startsWith("mininghelmet:"));
      for (const [kind, name, type] of wanted) {
        const file = roots.map((root) => `${root}assets/mininghelmet/${kind}/${name.split(":")[1]}.${type}`)
          .find((each) => each in files || existsSync(join(RESOURCES, each)));
        assert.ok(file, `${format} ${path} names ${name}`);
        used.add(file);
      }
    }
  }
  const pictures = readdirSync(RESOURCES, { recursive: true }).map((file) => file.replaceAll("\\", "/"))
    .filter((file) => file.includes("/textures/") && file.endsWith(".png"));
  assert.deepEqual(pictures.filter((file) => !used.has(file)), []);
});

/** The models the game draws for a helmet in one place, by the same choices the game makes. */
function shown(files, root, item, on, onHead) {
  const definition = files[`${root}assets/mininghelmet/items/${item}.json`];
  if (!definition) {
    // The numbers mc/Lamp gives.
    const number = onHead ? (on ? -1 : 2) : (on ? 0 : 1);
    const { overrides } = files[`${root}assets/mininghelmet/models/item/${item}.json`];
    const fits = overrides.filter(({ predicate }) => number >= predicate.custom_model_data).at(-1);
    return [fits?.model ?? `mininghelmet:item/${item}`];
  }
  const pick = (node) => ({
    "minecraft:model": () => [node.model],
    "minecraft:composite": () => node.models.flatMap(pick),
    "minecraft:condition minecraft:custom_model_data": () => pick(on ? node.on_false : node.on_true),
    "minecraft:select minecraft:display_context": () => (
      pick(node.cases.find((one) => onHead && one.when === "head")?.model ?? node.fallback)),
  })[[node.type, node.property].filter(Boolean).join(" ")]();
  return pick(definition.model);
}

test("the switch and the place pick the right model in every format", () => {
  for (const format of LOOKS) {
    const files = looks(format);
    const modern = "assets/mininghelmet/items/mining_helmet.json" in files;
    for (const [item, plain] of Object.entries(HELMETS)) {
      for (const [on, dark] of [[true, ""], [false, "_off"]]) {
        const what = `${format} ${item}${dark}`;
        const ours = (name) => `mininghelmet:item/${name}${dark}`;
        for (const onHead of [true, false]) {
          assert.deepEqual(shown(files, "", item, on, onHead), [ours(item)], what);
        }
        const [onHead] = shown(files, `${VANILLA}/`, item, on, true);
        assert.equal(onHead, modern || !on ? ours(`worn_${item}`) : ours(item), what);
        assert.deepEqual(shown(files, `${VANILLA}/`, item, on, false), modern
          ? [`minecraft:item/${plain}`, ours("lamp")] : [on ? ours(`${item}_icon`) : ours(item)], what);
        const metal = plain.replace("_helmet", "");
        const worn = files[`${VANILLA}/assets/mininghelmet/models/item/${onHead.split("/")[1]}.json`];
        assert.equal(worn.parent, ours("worn"), what);
        const box = files[`${VANILLA}/assets/mininghelmet/models/item/worn${dark}.json`];
        assert.deepEqual(box.display.head.rotation, [0, 180, 0], what);
        assert.equal(worn.textures.helmet, modern ? `minecraft:entity/equipment/humanoid/${metal}`
          : `minecraft:models/armor/${metal}_layer_1`, what);
      }
    }
  }
});

test("only a lit lamp glows, and the dye colors its glass", () => {
  for (const format of LOOKS) {
    const files = { ...looks(format), [drawn]: model({}, drawn) };
    for (const [path, data] of Object.entries(files).filter(([, each]) => each.elements)) {
      const glass = data.elements.filter((part) => Object.values(part.faces).some((side) => side.texture === "#glass"));
      const glows = data.elements.filter((part) => part.light_emission ?? part.forge_data ?? part.neoforge_data);
      assert.ok(glass.length > 0, path);
      assert.equal(glows.length > 0, !path.endsWith("_off.json"), `${format} ${path}`);
      // The default look's bulb is drawn with the glass's picture, but stays white.
      const tints = glass.flatMap((part) => Object.values(part.faces)).map((side) => side.tintindex);
      assert.ok(tints.includes(2) && tints.every((index) => index === 2 || index === 3), `${path} ${tints}`);
    }
    const icon = files[`${VANILLA}/assets/mininghelmet/models/item/mining_helmet_icon.json`];
    if (icon) {
      const loader = format === "1.20.1" ? "forge" : "neoforge";
      assert.equal(icon.loader, `${loader}:item_layers`);
      assert.deepEqual(Object.keys(icon[`${loader}_data`].layers), ["2", "3"], format);
      assert.equal(icon.textures.layer0, "minecraft:item/iron_helmet", format);
      assert.equal(icon.textures.layer2, "mininghelmet:item/glass", format);
    }
    for (const [path, data] of Object.entries(files).filter(([each]) => each.includes("/items/"))) {
      const tints = JSON.stringify(data).match(/"tints":\[.*?\]/g).map((list) => JSON.parse(list.slice(8)));
      tints.forEach((list) => assert.deepEqual(list.map(({ type }) => type),
        ["minecraft:dye", "minecraft:constant", "minecraft:dye"], path));
    }
  }
});

test("the vanilla pack is described, and loads the armor's pictures its helmets wear", () => {
  for (const format of LOOKS) {
    const files = looks(format);
    assert.equal(files[`${VANILLA}/pack.mcmeta`].pack.description.translate, "pack.mininghelmet.vanilla.description");
    const atlas = "assets/mininghelmet/items/mining_helmet.json" in files ? "items" : "blocks";
    const { sources } = files[`${VANILLA}/assets/minecraft/atlases/${atlas}.json`];
    const worn = Object.entries(files).filter(([path]) => path.startsWith(VANILLA))
      .map(([, data]) => data.textures?.helmet).filter(Boolean);
    assert.deepEqual(new Set(sources.map(({ type, resource }) => `${type} ${resource}`)),
      new Set(worn.map((name) => `minecraft:single ${name}`)), format);
  }
});
