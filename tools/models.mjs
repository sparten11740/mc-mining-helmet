// The helmets' looks in four formats, as files for tools/generate_resources.mjs to write. The default is realistic: one
// detailed 3D model, drawn by hand without its light in src/main/resources. The vanilla pack holds the game's own
// helmet with a lamp on it, flat as an item and a box on the head.
import { readFileSync } from "node:fs";
import { join } from "node:path";
import { HELMETS, TREE, treeProperties } from "./nodes.mjs";

const { mod_id: mod } = treeProperties();
const FIRST = "mining_helmet";
export const VANILLA = "resourcepacks/vanilla";
const ours = (name) => `${mod}:item/${name}`;
const metalOf = (plain) => plain.replace("_helmet", "");

// What the code and the models must agree on: the undyed light, as a signed ARGB number, the tint index of the glass,
// with the white bulb after it, and the numbers that pick another model before 1.21.4.
const lampCode = readFileSync(join(TREE, "src/main/java/dev/mininghelmet/mc/Lamp.java"), "utf8");
const constant = (name) => Number(lampCode.match(new RegExp(`int ${name} = (-?\\w+);`))[1]);
const WARM = 0xFF000000 | constant("WARM");
const GLASS = constant("GLASS");
const BULB = GLASS + 1;
const OFF = constant("OFF");
const WORN = constant("WORN");
const WORN_OFF = constant("WORN_OFF");

// How a model says that a part glows. NeoForge 1.21.1 refuses a model that holds Forge's key, so each has only its own.
const FULL = { block_light: 15, sky_light: 15 };
const layers = { layers: { [GLASS]: FULL, [BULB]: FULL } };
// A format's last pack number grows with each game version that joins it, or the game calls the pack incompatible.
const FORMATS = {
  "1.20.1": { pack: { pack_format: 15 }, glow: { forge_data: FULL },
    glowingLayers: { loader: "forge:item_layers", forge_data: layers } },
  "1.21.1": { pack: { pack_format: 34 }, glow: { neoforge_data: FULL },
    glowingLayers: { loader: "neoforge:item_layers", neoforge_data: layers } },
  "1.21.4": { pack: { min_format: 75, max_format: 75 }, glow: { light_emission: 15 }, modern: true },
  "26.1": { pack: { min_format: 84, max_format: 104 }, glow: { light_emission: 15 }, modern: true },
};
export const LOOKS = Object.keys(FORMATS);

const face = (uv, texture, tintindex) => ({ uv, texture, ...(tintindex === undefined ? {} : { tintindex }) });
const faces = (names, ...rest) => Object.fromEntries(names.map((name) => [name, face(...rest)]));

/**
 * The box the game draws armor on, in the armor's own 64x32 texture. Its walls show from both sides, as the helmet is
 * open in front and below. They are just thick enough that an enchantment's shimmer isn't drawn twice.
 */
function shell() {
  const [near, far] = [0.02, 15.98];
  const wall = (from, to, outside, inside, x) => ({ from, to, faces: {
    [outside]: face([x, 4, x + 2, 8], "#helmet"),
    [inside]: face([x + 2, 4, x, 8], "#helmet"),
  } });
  return [
    wall([0, 0, 0], [near, 16, 16], "west", "east", 0),
    wall([0, 0, far], [16, 16, 16], "south", "north", 2),
    wall([far, 0, 0], [16, 16, 16], "east", "west", 4),
    wall([0, 0, 0], [16, 16, near], "north", "south", 6),
    { from: [0, far, 0], to: [16, 16, 16],
      faces: { up: face([2, 0, 4, 4], "#helmet"), down: face([2, 4, 4, 0], "#helmet") } },
  ];
}

/** The worn helmet and its lamp. The metal's own model names its texture. */
function worn(on, glow) {
  const lit = on ? glow : {};
  return {
    textures: { lamp: ours("worn_lamp"), glass: ours(on ? "worn_glass" : "worn_glass_off"),
      ...(on ? { bulb: ours("bulb") } : {}) },
    display: { head: { rotation: [0, 180, 0] } },
    elements: [
      ...shell(),
      { from: [5, 10, 16], to: [11, 16, 19], faces: { south: face([0, 0, 6, 6], "#lamp"),
        ...faces(["east", "west"], [7, 0, 10, 6], "#lamp"), ...faces(["up", "down"], [0, 7, 6, 10], "#lamp") } },
      { from: [6, 11, 19.05], to: [10, 15, 19.05], ...lit, faces: { south: face([0, 0, 4, 4], "#glass", GLASS) } },
      ...(on ? [{ from: [7, 12, 19.1], to: [9, 14, 19.1], ...lit,
        faces: { south: face([6, 6, 8, 7], "#bulb", BULB) } }] : []),
    ],
  };
}

/**
 * The lamp alone, to lay over the game's own flat helmet, in the same pictures {@link layeredIcon} stacks. A flat
 * model can't glow since 1.21.4, so it has parts, each a little in front of the last, on both sides.
 */
function iconLamp(on, glow) {
  const lit = on ? glow : {};
  const part = (box, front, texture, tint, more) => {
    const [left, top, right, bottom] = box;
    return { from: [left, 16 - bottom, 8 - front], to: [right, 16 - top, 8 + front], ...more,
      faces: faces(tint === undefined ? ["north", "east", "south", "west", "up", "down"] : ["north", "south"],
        box, texture, tint) };
  };
  return {
    parent: "minecraft:item/generated",
    textures: { particle: "#rim", rim: ours("rim"), glass: ours(on ? "glass" : "glass_off"),
      ...(on ? { bulb: ours("bulb") } : {}) },
    elements: [
      ...[[5, 6, 6, 8], [10, 6, 11, 8], [6, 8, 10, 9]].map((box) => part(box, 0.55, "#rim")),
      part([6, 6, 10, 8], 0.6, "#glass", GLASS, lit),
      ...(on ? [part([6, 6, 8, 7], 0.65, "#bulb", BULB, lit)] : []),
    ],
  };
}

/** The icon as pictures on top of each other, each tinted by its place, from before models could be combined. */
function layeredIcon(plain, on, glowingLayers) {
  return {
    parent: "minecraft:item/generated",
    ...(on ? glowingLayers : {}),
    textures: { layer0: `minecraft:item/${plain}`, layer1: ours("rim"), layer2: ours(on ? "glass" : "glass_off"),
      ...(on ? { layer3: ours("bulb") } : {}) },
  };
}

/**
 * Before 1.21.4 an item's model itself names the others, each by the least number it takes. The last that fits wins,
 * and the item's own model takes what is below them all.
 */
function overrides(...models) {
  return { overrides: models.map(([number, model]) => (
    { predicate: { custom_model_data: number }, model: ours(model) })) };
}

/** The item definition since 1.21.4: a dark or a lit look by the lamp's switch. */
function definition(look) {
  return { model: { type: "minecraft:condition", property: "minecraft:custom_model_data",
    on_true: look("_off"), on_false: look("") } };
}

/** A model whose glass takes the dye's color, also at index 0, where other packs' models from before 1.4.0 have it. */
function tinted(name) {
  const dye = { type: "minecraft:dye", default: WARM };
  return { type: "minecraft:model", model: ours(name), tints: [dye, { type: "minecraft:constant", value: -1 }, dye] };
}

/** The default look: one model everywhere, the other metals in its shape. */
function realistic(format) {
  const { glow, modern } = FORMATS[format];
  const dark = JSON.parse(readFileSync(join(TREE, "src/main/resources/assets", mod, `models/item/${FIRST}_off.json`),
    "utf8"));
  const glows = (element) => Object.values(element.faces).some((side) => side.tintindex >= GLASS);
  const models = { [FIRST]: {
    ...dark,
    textures: { ...dark.textures, glass: ours(`${FIRST}_glass`) },
    elements: dark.elements.map((element) => (glows(element) ? { ...element, ...glow } : element)),
  } };
  const files = {};
  for (const item of Object.keys(HELMETS)) {
    if (item !== FIRST) {
      for (const suffix of ["", "_off"]) {
        models[item + suffix] = { parent: ours(FIRST + suffix),
          textures: { particle: ours(item), helmet: ours(item) } };
      }
    }
    if (modern) {
      files[`assets/${mod}/items/${item}.json`] = definition((suffix) => tinted(item + suffix));
    } else {
      Object.assign(models[item], overrides([OFF, `${item}_off`]));
    }
  }
  return { ...files, ...modelFiles(models) };
}

/** The optional look. */
function vanilla(format) {
  const { pack, glow, glowingLayers, modern } = FORMATS[format];
  const armor = (metal) => (modern ? `minecraft:entity/equipment/humanoid/${metal}`
    : `minecraft:models/armor/${metal}_layer_1`);
  const models = {};
  const files = {
    "pack.mcmeta": { pack: { description: { translate: `pack.${mod}.vanilla.description` }, ...pack } },
    // The armor's pictures aren't among the items' unless named here. Other packs' lists add to this one.
    [`assets/minecraft/atlases/${modern ? "items" : "blocks"}.json`]: { sources: Object.values(HELMETS).map((plain) => (
      { type: "minecraft:single", resource: armor(metalOf(plain)) })) },
  };
  for (const suffix of ["", "_off"]) {
    models[`worn${suffix}`] = worn(!suffix, glow);
    if (modern) models[`lamp${suffix}`] = iconLamp(!suffix, glow);
  }
  for (const [item, plain] of Object.entries(HELMETS)) {
    const onHead = (suffix) => ({ parent: ours(`worn${suffix}`),
      textures: { particle: `minecraft:item/${plain}`, helmet: armor(metalOf(plain)) } });
    models[`worn_${item}_off`] = onHead("_off");
    if (modern) {
      models[`worn_${item}`] = onHead("");
      files[`assets/${mod}/items/${item}.json`] = definition((suffix) => ({
        type: "minecraft:select",
        property: "minecraft:display_context",
        cases: [{ when: "head", model: tinted(`worn_${item}${suffix}`) }],
        fallback: { type: "minecraft:composite",
          models: [{ type: "minecraft:model", model: `minecraft:item/${plain}` }, tinted(`lamp${suffix}`)] },
      }));
    } else {
      // A lit worn helmet has the lowest number, so it is the item's own model.
      models[item] = { ...onHead(""),
        ...overrides([WORN + 1, `${item}_icon`], [OFF, `${item}_off`], [WORN_OFF, `worn_${item}_off`]) };
      models[`${item}_icon`] = layeredIcon(plain, true, glowingLayers);
      models[`${item}_off`] = layeredIcon(plain, false, glowingLayers);
    }
  }
  return { ...files, ...modelFiles(models) };
}

function modelFiles(models) {
  return Object.fromEntries(Object.entries(models)
    .map(([name, model]) => [`assets/${mod}/models/item/${name}.json`, model]));
}

/** Every file of both looks for one format, by its path in the jar. */
export function looks(format) {
  const pack = Object.entries(vanilla(format)).map(([path, data]) => [`${VANILLA}/${path}`, data]);
  return { ...realistic(format), ...Object.fromEntries(pack) };
}
