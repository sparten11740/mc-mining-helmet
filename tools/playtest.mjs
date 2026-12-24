#!/usr/bin/env node
// Run inside the shared GPU queue. Use an isolated, muted dev client and a fresh disposable world.
import assert from "node:assert/strict";
import { spawn, spawnSync } from "node:child_process";
import { existsSync, mkdirSync, readFileSync, writeFileSync } from "node:fs";
import { join, resolve } from "node:path";
import { setTimeout as sleep } from "node:timers/promises";
import { parseArgs } from "node:util";
import {
  checkedIn, HELMETS, LOADED_ON, LOADER_NAMES, loaderOf, nodeDir, nodeProperties, nodes, ROOT, treeProperties,
} from "./nodes.mjs";

const { values } = parseArgs({ options: {
  node: { type: "string", default: checkedIn() },
  "blockpilot-jar": { type: "string" },
  mods: { type: "string" },
} });
const node = values.node;
assert(nodes().includes(node), `Unknown node ${node}`);
const run = join(nodeDir(node), "run");
const launcher = join(run, "blockpilot/blockpilot");
const world = `mininghelmet-test-${Date.now()}`;
const mods = values.mods?.split(",").map((file) => resolve(file)) ?? [];
const blockpilot = values["blockpilot-jar"];
for (const jar of [...mods, ...(blockpilot ? [blockpilot] : [])]) {
  assert(jar.endsWith(".jar") && existsSync(jar), `Missing jar ${jar}`);
}

function ready() {
  return existsSync(launcher) && spawnSync(launcher, ["--json", "status"], { timeout: 5000 }).status === 0;
}

function play(script) {
  const result = spawnSync(launcher, ["--json", "--timeout", "120", script], { encoding: "utf8", timeout: 130000 });
  assert.equal(result.status, 0, `${script}\n${result.stderr}\n${result.stdout}`);
  const replies = JSON.parse(result.stdout).results;
  assert(replies.every((reply) => reply.ok !== false), result.stdout);
  return replies.at(-1);
}

function wear(item) {
  play(`server item replace entity @p armor.head with ${item}; wait 30t`);
}

/** Where the server keeps the worn helmet's switch, which the key must reach with or without Luminel. */
function switchPath() {
  const { data_format: format } = nodeProperties(node);
  if (format === "1.20.1") return "Inventory[{Slot:103b}].tag.CustomModelData";
  const slot = format === "1.21.1" ? "Inventory[{Slot:103b}]" : "equipment.head";
  return `${slot}.components."minecraft:custom_model_data"`;
}

/** Pictures the helmet worn at night, as only a look shows a model that failed to load or glass that does not glow. */
function picture(what) {
  play("?server time set midnight; server tp @p 0.5 -60 0.5 0 0; camera at 1.4,-58,3 look 0.5,-58.3,0.5 fov=40");
  const reply = play("wait 10t; settle; screenshot 1280 hud=off");
  console.log(`Look at ${what}: ${JSON.stringify(reply).match(/[^"]+\.png/)?.[0] ?? JSON.stringify(reply)}`);
  play("camera reset");
}

function press(on) {
  play("key press key.mininghelmet.toggle_lamp; wait 30t");
  play(`server execute ${on ? "unless" : "if"} data entity @p ${switchPath()}`);
}

/** The block light at the wearer's head, which only the fallback changes and only where no beam can show. */
function checkFallback(what, lit) {
  const head = JSON.stringify(play("wait 10t; block ~0,1,0 light"));
  const light = Number(head.match(/block_light\W+(\d+)/)?.[1]);
  assert.equal(light > 0, lit && !mods.length, `Block light ${light} for ${what}: ${head}`);
}

function checkLight(what, lit) {
  checkFallback(what, lit);
  if (!mods.length) return;
  const since = play("messages limit=1").tick;
  play("cmd luminel owners; wait 5t");
  const pattern = lit ? "*mininghelmet*2*placed*2*drawn*" : "*no*owner*has*lights*placed*";
  const messages = play(`messages since=${since} match=${pattern}`);
  assert(messages.rows?.length, `Missing Luminel result for ${what}: ${JSON.stringify(messages)}`);
}

/** The creative inventory must offer the helmet wherever the server has the mod, as a world of one's own does. */
function checkListed() {
  const tabs = play("server gamemode creative @p; key press key.inventory; wait 10t; screen full").rows;
  const search = tabs.find((row) => row.kind === "tab" && row.label === "Search Items");
  const [x, y, width, height] = search.bounds;
  play(`click ${x + Math.floor(width / 2)},${y + Math.floor(height / 2)}; wait 5t; type mining helmet; wait 10t`);
  const found = play("screen full").rows;
  const helmet = `${treeProperties().mod_id}:mining_helmet`;
  assert(found.some((row) => row.item === helmet), `The creative inventory lacks the helmet: ${JSON.stringify(found)}`);
  play("close; wait 5t");
}

assert(!ready(), "Close the existing client for this node first");
mkdirSync(run, { recursive: true });
const file = join(run, "options.txt");
const options = existsSync(file) ? readFileSync(file, "utf8") : "";
const kept = options.split("\n").filter((line) => line && !line.startsWith("soundCategory_master:"));
writeFileSync(file, [...kept, "soundCategory_master:0.0", ""].join("\n"));
const args = [`:mininghelmet:${node}:runClient`, "--console=plain", blockpilot
  ? `-Pmininghelmet.blockpilotJar=${resolve(blockpilot)}` : "-Pmininghelmet.blockpilot=1.10.0"];
if (mods.length) args.push(`-Pmininghelmet.runMods=${mods.join(",")}`);
const client = spawn("./gradlew", args, { cwd: ROOT, stdio: "inherit" });
const deadline = Date.now() + 600000;
try {
  while (!ready()) {
    assert(client.exitCode === null && client.signalCode === null, "Client exited during startup");
    assert(Date.now() < deadline, "Client startup timed out");
    await sleep(2000);
  }
  const log = readFileSync(join(run, "logs/latest.log"), "utf8");
  assert(log.includes(`${LOADED_ON} ${LOADER_NAMES[loaderOf(node)]}`));
  play(`create world ${world} flat peaceful; wait 40t`);
  checkListed();
  wear(`${treeProperties().mod_id}:mining_helmet`);
  checkLight("a worn helmet", true);
  picture("the lit lamp");
  press(false);
  checkLight("a lamp switched off", false);
  picture("the dark lamp");
  press(true);
  checkLight("a lamp switched on again", true);
  for (const helmet of Object.keys(HELMETS).slice(1)) {
    wear(`${treeProperties().mod_id}:${helmet}`);
    checkLight(helmet, true);
    picture(helmet);
  }
  wear("minecraft:air");
  checkLight("a bare head", false);
  // Another dimension and leaving must not trip over a light left burning.
  wear(`${treeProperties().mod_id}:mining_helmet`);
  for (const [dimension, at] of [["the_end", "20.5 100 20.5"], ["overworld", "0.5 -60 0.5"]]) {
    play(`server execute in minecraft:${dimension} run tp @p ${at}; wait 80t`);
    checkFallback(dimension, true);
  }
  play(`leave; delete world ${world}`);
  console.log(`Passed ${node} with${mods.length ? "" : "out"} Luminel`);
} finally {
  if (ready()) spawnSync(launcher, ["quit"], { timeout: 15000 });
  else if (client.exitCode === null) client.kill();
}
