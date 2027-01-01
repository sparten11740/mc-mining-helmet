# Contributing

Use Node 24 and the Gradle wrapper, which needs a JDK to start. Stonecutter checks in the 1.21.1 NeoForge view. Keep the loader entry points and event wiring in `platform/`, Minecraft API differences in `mc/`, and rendering in `client/`. Forge and NeoForge share deferred registration. Server code must load without Luminel.

- `./gradlew build` runs unit tests and headless equipment tests across all 15 targets. On Forge and NeoForge the equipment tests run with Curios. Jars land in `build/libs/`.
- `node tools/generate_resources.mjs` writes recipes, dye data, Curios' slot and both of the helmets' looks for the four data formats. `tools/models.mjs` describes the looks. The vanilla one is a resource pack in the jar.
- `node --test tools/*.test.mjs` checks the tooling. `node tools/audit.mjs` checks the jars and their metadata.
- `node tools/boot.mjs` starts the packaged jars on all 21 dedicated server combinations. It downloads server files and writes `eula=true` to the isolated test servers. Run it only if you accept the Minecraft EULA.
- Gradle activates the Git hooks. They lint staged code and commit messages and run `node tools/gate.mjs` on push.

To check the lamp in a muted dev client, run the following.

```sh
node tools/playtest.mjs --node 26.4.1-fabric --mods /absolute/path/to/luminel-1.6.0+26.4.1-fabric.jar
```

Omit `--mods` to check the fallback light. The harness uses Blockpilot in a new flat world. For manual testing use `/give @s mininghelmet:mining_helmet`. With Luminel installed, `/luminel owners` should report two lights for a single lit helmet, one spotlight and one point light.

For multiplayer, join with a second player wearing a dyed helmet. A bareheaded client with Luminel should see both lights follow the other player. Within 40 blocks and without a shader pack each beam shows in the air, except through its wearer's own eyes, spectated or not. Check that switching off, removing the helmet, moving more than 64 blocks away and leaving the world each clear both lights. A client without Luminel should see only its own white light. Luminel's own renderer draws dust for the wearer and up to three other lamps within 24 blocks, subject to the Particles setting.

## Release workflow

The manual build runs the checks and dedicated server boots. A matching version tag builds the release described in [CHANGELOG.md](CHANGELOG.md). Alphas stay on GitHub. Non-alpha releases target CurseForge and optionally Modrinth for the two 26.1.x jars. Configure the `release` environment with `CURSEFORGE_PROJECT_ID` and `CURSEFORGE_TOKEN` before a non-alpha release. To enable the Modrinth uploads add `MODRINTH_PROJECT_ID` and `MODRINTH_TOKEN`. Project IDs are variables and tokens are secrets.

## Supported versions

The beam needs Luminel 1.6.0 or later everywhere.

| Minecraft | Jars | Java |
| --- | --- | --- |
| 1.20.1 | Fabric, Forge (also NeoForge 47.1) | 17 |
| 1.21.1, 1.21.11 | Fabric, NeoForge | 21 |
| 26.1, 26.1.1, 26.1.2 | One 26.1.2 jar per loader for Fabric and NeoForge | 25 |
| 26.2, 26.3 | Fabric, NeoForge | 25 |
| 26.4 | Fabric, NeoForge | 25 |
| 26.4.1 | Fabric, NeoForge (the 26.4 jar) | 25 |
