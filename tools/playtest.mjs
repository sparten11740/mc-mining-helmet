#!/usr/bin/env node
// Run inside the shared GPU queue. Use an isolated, muted dev client and a fresh disposable world.
import assert from "node:assert/strict";
import { spawn, spawnSync } from "node:child_process";
import { existsSync, mkdirSync, readFileSync, writeFileSync } from "node:fs";
import { join, resolve } from "node:path";
import { setTimeout as sleep } from "node:timers/promises";
import { parseArgs } from "node:util";
import { checkedIn, LOADED_ON, LOADER_NAMES, loaderOf, nodeDir, nodes, ROOT, treeProperties } from "./nodes.mjs";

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

function checkLight(equipped) {
  const item = equipped ? `${treeProperties().mod_id}:mining_helmet` : "minecraft:air";
  play(`server item replace entity @p armor.head with ${item}; wait 30t`);
  if (!mods.length) return;
  const since = play("messages limit=1").tick;
  play("cmd luminel owners; wait 5t");
  const pattern = equipped ? "*mininghelmet*1*placed*1*drawn*" : "*no*owner*has*lights*placed*";
  const messages = play(`messages since=${since} match=${pattern}`);
  assert(messages.rows?.length, `Missing Luminel result for ${item}: ${JSON.stringify(messages)}`);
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
  checkLight(true);
  checkLight(false);
  play(`leave; delete world ${world}`);
  console.log(`Passed ${node} with${mods.length ? "" : "out"} Luminel`);
} finally {
  if (ready()) spawnSync(launcher, ["quit"], { timeout: 15000 });
  else if (client.exitCode === null) client.kill();
}
