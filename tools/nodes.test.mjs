import assert from "node:assert/strict";
import { test } from "node:test";
import { loaderOf, nodeProperties, nodes, supportedReleases } from "./nodes.mjs";

test("the 26.1.2 jars use the matching runtime for every advertised game version", () => {
  for (const [loader, key, runtimes] of [
    ["fabric", "fabric_api_version", ["0.145.1+26.1", "0.145.4+26.1.1", "0.155.3+26.1.2"]],
    ["neoforge", "neo_version", ["26.1.0.19-beta", "26.1.1.15-beta", "26.1.2.124"]],
  ]) {
    const build = nodeProperties(`26.1.2-${loader}`);
    const releases = supportedReleases(build);
    assert.deepEqual(releases.map((release) => release.minecraft_version), ["26.1", "26.1.1", "26.1.2"]);
    assert.deepEqual(releases.map((release) => release[key]), runtimes);
    assert.equal(build.minecraft_version, "26.1.2");
    assert.equal(build.luminel_min_version, "1.2.5");
  }
});

test("the 26.4 NeoForge jar also serves 26.4.1, with that version's NeoForge", () => {
  const releases = supportedReleases(nodeProperties("26.4-neoforge"));
  assert.deepEqual(releases.map((release) => release.minecraft_version), ["26.4", "26.4.1"]);
  assert.deepEqual(releases.map((release) => release.neo_version), ["26.4.0.34-beta", "26.4.1.5-beta"]);
});

test("unrelated version properties leave a single-release jar unchanged", () => {
  const build = nodeProperties("1.20.1-forge");
  assert.deepEqual(supportedReleases(build), [build]);
});

test("every supported loader and game combination belongs to exactly one artifact", () => {
  const versions = ["1.21.1", "1.21.11", "26.1", "26.1.1", "26.1.2", "26.2", "26.3", "26.4", "26.4.1"];
  const expected = ["1.20.1-fabric", "1.20.1-forge", "1.20.1-neoforge",
    ...versions.flatMap((game) => [`${game}-fabric`, `${game}-neoforge`])];
  const targets = nodes();
  assert.equal(targets.length, 15);
  const served = targets.flatMap((target) => {
    const build = nodeProperties(target);
    const loaders = build.boot_neoforge_version ? ["forge", "neoforge"] : [loaderOf(target)];
    return supportedReleases(build).flatMap((release) =>
      loaders.map((loader) => `${release.minecraft_version}-${loader}`));
  });
  assert.deepEqual(served.sort(), expected.sort());
});

test("Builds for 26.4 and 26.4.1 exclude the Luminel versions that crash there", () => {
  for (const node of ["26.4-fabric", "26.4-neoforge", "26.4.1-fabric"]) {
    assert.equal(nodeProperties(node).luminel_min_version, "1.2.6");
  }
});
