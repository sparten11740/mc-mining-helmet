// Read the same build targets, runtime ranges and jar names as Gradle.
import { existsSync, readdirSync, readFileSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";

/** The repository's root, and the tree's folder in it. */
export const ROOT = join(dirname(fileURLToPath(import.meta.url)), "..");
export const TREE = join(ROOT, "mininghelmet");

// Startup log marker, followed by its loader's name, and what each loader is called
// there: the boots and the play tests know the mod loaded by it.
export const LOADED_ON = "Mining Helmet loaded on";
export const LOADER_NAMES = { neoforge: "NeoForge", fabric: "Fabric", forge: "Forge" };

/** Each helmet's item, as mc/Helmet names it, and the game's own helmet it is crafted from. */
export const HELMETS = {
  mining_helmet: "iron_helmet",
  diamond_mining_helmet: "diamond_helmet",
  netherite_mining_helmet: "netherite_helmet",
};

/** Every node, by name, in order: each folder in mininghelmet/versions with its gradle.properties, not a leftover. */
export function nodes() {
  return readdirSync(join(TREE, "versions")).filter((node) => existsSync(join(nodeDir(node), "gradle.properties")))
    .sort();
}

/** A node's folder, where its build, runs and recordings are. */
export function nodeDir(node) {
  return join(TREE, "versions", node);
}

/** The node the sources are checked in for, as stonecutter.gradle.kts names it active. */
export function checkedIn() {
  return readFileSync(join(TREE, "stonecutter.gradle.kts"), "utf8").match(/^stonecutter active "([^"]+)"/m)[1];
}

/** A node's loader: the part of its name after the last dash. */
export function loaderOf(node) {
  return node.slice(node.lastIndexOf("-") + 1);
}

/** A node's gradle.properties, as a map. */
export function nodeProperties(node) {
  return readProperties(join(nodeDir(node), "gradle.properties"));
}

/** Each game version this jar supports, with its matching server dependencies, oldest first. */
export function supportedReleases(properties) {
  const releases = [properties];
  for (const [key, version] of Object.entries(properties)) {
    const match = /^(fabric_api_version|neo_version)\.(\d+\.\d+(?:\.\d+)?)$/.exec(key);
    if (match) {
      releases.push({ ...properties, minecraft_version: match[2], [match[1]]: version });
    }
  }
  return releases.sort((a, b) => a.minecraft_version.localeCompare(b.minecraft_version, "en", { numeric: true }));
}

/** The tree's gradle.properties, as a map: the mod's id, name and version. */
export function treeProperties() {
  return readProperties(join(TREE, "gradle.properties"));
}

/** The jar a node's build leaves in build/libs, for the mod's version now. */
export function jarOf(node) {
  return join(ROOT, "build", "libs", `mininghelmet-${treeProperties().mod_version}+${node}.jar`);
}

/** A gradle.properties file as a map, comments left out. */
function readProperties(file) {
  const lines = readFileSync(file, "utf8").split("\n").filter((line) => line.includes("=") && !line.startsWith("#"));
  const pairs = lines.map((line) => [line.slice(0, line.indexOf("=")), line.slice(line.indexOf("=") + 1)]);
  return Object.fromEntries(pairs.map(([key, value]) => [key.trim(), value.trim()]));
}
