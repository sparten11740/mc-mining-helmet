#!/usr/bin/env node
// Audits the jars a build made, before anyone plays them: every node has its jar, and each jar holds
// only what its own loader and game version should load. It carries its loader's metadata and no other's, that
// metadata pins the node's Minecraft versions, and it holds none of the other loaders' classes, no GameTests, nothing
// of Blockpilot's and none of Luminel's API, which Mining Helmet compiles against and never bundles.
//
//   node tools/audit.mjs
//
// Reads build/libs as ./gradlew assemble leaves it. The exit code is 0 when every jar holds up and 1 when one does not.
import { spawnSync } from "node:child_process";
import { existsSync, readdirSync } from "node:fs";
import { basename, join } from "node:path";
import { jarOf, loaderOf, nodeProperties, nodes, ROOT, supportedReleases, treeProperties } from "./nodes.mjs";

const LIBS = join(ROOT, "build", "libs");

// Each loader's metadata file, how it names the Minecraft versions the jar accepts, and the halves of
// dev/mininghelmet/platform its jar must not hold: the other loaders', and forgelike/ outside NeoForge and Forge.
const METADATA = {
  fabric: {
    file: "fabric.mod.json", pins: (text, range) => JSON.parse(text).depends?.minecraft === range,
    foreign: ["neoforge", "forge", "forgelike"],
  },
  neoforge: {
    file: "META-INF/neoforge.mods.toml", pins: (text, range) => dependencyRange(text, "minecraft") === range,
    foreign: ["fabric", "forge"],
  },
  forge: {
    file: "META-INF/mods.toml", pins: (text, range) => dependencyRange(text, "minecraft") === range,
    foreign: ["fabric", "neoforge"],
  },
};
// The most output an unzip may give, in bytes: far more than a jar's listing or any one entry of it.
const UNZIP_OUTPUT = 1 << 26;

// What no jar may hold: the GameTests, which stay in development, Blockpilot, which only plays them, and Luminel's
// classes, which Luminel's own jar brings.
const NEVER = [/^dev\/mininghelmet\/gametest\//, /MiningHelmetGameTests/, /\/structures?\/empty\.nbt$/, /blockpilot/i,
  /^dev\/luminel\//];

const failures = [];

/** Records a jar's fault. */
function fault(jar, what) {
  failures.push(`${jar}: ${what}`);
}

/** Read a loader dependency without matching the jar's own mod declaration. */
function dependencyRange(toml, id) {
  const block = toml.split("[[dependencies.").slice(1).find((part) => part.match(/modId\s*=\s*"([^"]*)"/)?.[1] === id);
  return block?.match(/versionRange\s*=\s*"([^"]*)"/)?.[1];
}

/** A shared jar must admit the oldest tested runtime as well as the version it was built against. */
function auditShared(name, loader, properties, text) {
  const releases = supportedReleases(properties);
  if (releases.length < 2) return;
  const first = releases[0];
  const from = first.minecraft_version;
  const to = releases.at(-1).minecraft_version;
  const fabric = loader === "fabric";
  const range = fabric ? `>=${from} <=${to}` : `[${from},${to}]`;
  if (properties.minecraft_version_range !== range) {
    fault(name, `expected Minecraft ${range} for the advertised versions`);
  }
  const metadata = fabric ? JSON.parse(text) : null;
  const required = fabric ? metadata.depends?.["fabric-api"] : dependencyRange(text, "neoforge");
  const expected = fabric ? `>=${first.fabric_api_version.split("+")[0]}` : `[${first.neo_version},)`;
  if (required !== expected) {
    fault(name, `expected ${fabric ? "Fabric API" : "NeoForge"} ${expected} for Minecraft ${from}, found ${required}`);
  }
}

/** Validate the optional client library on every loader, including the fixed Fabric 26.4 line. */
function auditLuminel(name, loader, properties, text) {
  const fabric = loader === "fabric";
  const metadata = fabric ? JSON.parse(text) : null;
  const minimum = properties.luminel_min_version ?? treeProperties().luminel_api_version;
  if (minimum && (fabric
    ? metadata.suggests?.luminel !== `>=${minimum} <2.0.0-` || !metadata.breaks?.luminel?.includes(`<${minimum}`)
    : dependencyRange(text, "luminel") !== `[${minimum},2-alpha)`)) {
    fault(name, `expected Luminel 1.x from ${minimum} on Minecraft ${properties.minecraft_version}`);
  }
}

/** The icon the mod list shows, under the one key its loader reads: NeoForge 26.2 and later warn about logoFile. */
function auditIcon(name, loader, properties, text) {
  const [major, minor] = properties.minecraft_version.split(".").map(Number);
  const key = loader === "neoforge" && (major > 26 || (major === 26 && minor >= 2)) ? "iconFile" : "logoFile";
  const found = loader === "fabric" ? `icon=${JSON.parse(text).icon}`
    : [...text.matchAll(/^(logoFile|iconFile)="([^"]+)"/gm)].map(([, field, path]) => `${field}=${path}`).join(", ");
  const expected = `${loader === "fabric" ? "icon" : key}=assets/mininghelmet/icon.png`;
  if (found !== expected) fault(name, `expected ${expected}, found ${found || "no icon"}`);
}

/** The classes a loader's half must hold: its entry points, and on old Fabric what makes the glass glow. */
function loaderClasses(loader, format) {
  const old = format === "1.20.1" || format === "1.21.1";
  return {
    fabric: ["fabric/FabricEntrypoint", "fabric/client/FabricClientEntrypoint",
      ...(old ? ["fabric/client/GlowingGlass"] : [])],
    neoforge: ["neoforge/NeoForgeEntrypoint", "neoforge/NeoForgeEntrypoint$Client", "forgelike/ForgeRegistration"],
    forge: ["forge/ForgeEntrypoint", "forge/ForgeEntrypoint$Client", "forgelike/ForgeRegistration"],
  }[loader].map((name) => `platform/${name}`);
}

/** The data files a jar must hold for its game's format. */
function dataFiles(format) {
  const old = format === "1.20.1";
  const unlocks = `data/mininghelmet/${old ? "advancements" : "advancement"}/recipes/tools`;
  const files = [`data/mininghelmet/${old ? "recipes" : "recipe"}/mining_helmet.json`, `${unlocks}/mining_helmet.json`];
  if (format === "1.21.4" || format === "26.1") files.push("assets/mininghelmet/items/mining_helmet.json");
  if (format === "26.1") {
    files.push("data/mininghelmet/recipe/mining_helmet_dyed.json", `${unlocks}/mining_helmet_dyed.json`,
      "data/minecraft/tags/item/cauldron_can_remove_dye.json");
  } else if (!old) {
    files.push("data/minecraft/tags/item/dyeable.json");
  }
  return files;
}

/** Check the classes, recipes and display assets in the final remapped jar. */
function auditItem(jar, name, paths, loader, format) {
  const classes = ["MiningHelmet", "client/Beam", "client/BlockGlow", "client/Dust", "client/Headlamp",
    "client/LampClient", "client/LampKey", "mc/HelmetItem", "mc/Lamp", "mc/ToggleLamp",
    ...loaderClasses(loader, format), ...(["1.20.1", "1.21.1"].includes(format) ? ["mc/UpgradeRecipe"] : [])];
  const assets = ["icon.png", "models/item/mining_helmet.json", "models/item/mining_helmet_off.json",
    "textures/item/mining_helmet.png", "textures/item/mining_helmet_glass.png",
    "textures/item/mining_helmet_glass_off.png", "lang/en_us.json", "lang/de_de.json"];
  const required = [...classes.map((path) => `dev/mininghelmet/${path}.class`),
    ...assets.map((path) => `assets/mininghelmet/${path}`), ...dataFiles(format)];
  required.filter((entry) => !paths.includes(entry)).forEach((entry) => fault(name, `missing ${entry}`));
  // NeoForge 1.21.1 drops a model that holds Forge's key, and a wrong key glows nowhere.
  const glow = { "1.20.1": "forge_data", "1.21.1": "neoforge_data" }[format] ?? "light_emission";
  const model = entryText(jar, "assets/mininghelmet/models/item/mining_helmet.json");
  const found = ["forge_data", "neoforge_data", "light_emission"].filter((key) => model.includes(`"${key}"`));
  if (found.join() !== glow) fault(name, `the lit model glows by ${found.join(" and ") || "nothing"}, not ${glow}`);
}

/** The paths of the entries in a jar. */
function entries(jar) {
  const listing = spawnSync("unzip", ["-Z1", jar], { encoding: "utf8", maxBuffer: UNZIP_OUTPUT });
  return listing.stdout.split("\n").filter(Boolean);
}

/** One entry of a jar, as text. */
function entryText(jar, path) {
  return spawnSync("unzip", ["-p", jar, path], { encoding: "utf8", maxBuffer: UNZIP_OUTPUT }).stdout;
}

/** Audits one node's jar against its node's loader and Minecraft versions. */
function audit(node) {
  const jar = jarOf(node);
  const name = basename(jar);
  if (!existsSync(jar)) {
    fault(name, "missing");
    return;
  }
  const loader = loaderOf(node);
  const properties = nodeProperties(node);
  const range = properties.minecraft_version_range;
  const paths = entries(jar);
  auditItem(jar, name, paths, loader, properties.data_format);
  const own = METADATA[loader];
  if (!paths.includes(own.file)) {
    fault(name, `no ${own.file}`);
  } else {
    const text = entryText(jar, own.file);
    if (!own.pins(text, range)) fault(name, `${own.file} does not pin Minecraft ${range}`);
    auditShared(name, loader, properties, text);
    auditLuminel(name, loader, properties, text);
    auditIcon(name, loader, properties, text);
  }
  const othersMetadata = Object.entries(METADATA).filter(([other]) => other !== loader).map(([, meta]) => meta.file);
  const strays = paths.filter((path) => othersMetadata.includes(path)
    || own.foreign.some((half) => path.startsWith(`dev/mininghelmet/platform/${half}/`))
    || NEVER.some((pattern) => pattern.test(path)));
  strays.forEach((path) => fault(name, `holds ${path}`));
}

function main() {
  const every = nodes();
  every.forEach(audit);
  const expected = new Set(every.map((node) => basename(jarOf(node))));
  const built = existsSync(LIBS) ? readdirSync(LIBS) : [];
  const ofThisVersion = built.filter((name) => name.startsWith(`mininghelmet-${treeProperties().mod_version}+`));
  ofThisVersion.filter((name) => !expected.has(name)).forEach((name) => fault(name, "belongs to no node"));
  console.log(failures.length === 0
    ? `Every jar holds up: ${every.length} nodes.`
    : `${failures.length} faults:\n  ${failures.join("\n  ")}`);
  return failures.length === 0 ? 0 : 1;
}

process.exit(main());
