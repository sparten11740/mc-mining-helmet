#!/usr/bin/env node
// One upload per artifact, with every game version its jar serves.
import { LOADER_NAMES, loaderOf, nodeProperties, nodes, supportedReleases } from "./nodes.mjs";

const include = nodes().map((node) => {
  const properties = nodeProperties(node);
  const loader = loaderOf(node);
  return {
    loader,
    loaderName: LOADER_NAMES[loader],
    minecraft: properties.minecraft_version,
    java: properties.java_version,
    games: supportedReleases(properties).map((release) => release.minecraft_version).join(","),
  };
});
console.log(JSON.stringify({ include }));
