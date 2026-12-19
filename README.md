# Mining Helmet

Combine an iron helmet and a lantern in any crafting grid. Equip the result in your head slot to cast a warm beam where you look. Take it off to switch the light off.

Install Mining Helmet on the client and server. Install [Luminel](https://github.com/sparten11740/mc-luminel) on the client for the light. On Fabric, install Fabric API too.

This first build lights the local player's view. The lamp follows the wearer in third person. It has no armor points or fuel cost. The light is visual and leaves mob spawning unchanged.

## Supported versions

| Minecraft | Jars | Java | Minimum Luminel for lighting |
| --- | --- | --- | --- |
| 1.20.1 | Fabric, Forge (also NeoForge 47.1) | 17 | 1.2.2 |
| 1.21.1, 1.21.11 | Fabric, NeoForge | 21 | 1.0.0 |
| 26.1, 26.1.1, 26.1.2 | One 26.1.2 jar per loader for Fabric and NeoForge | 25 | 1.2.5 |
| 26.2, 26.3 | Fabric, NeoForge | 25 | 1.0.0 |
| 26.4 | Fabric, NeoForge | 25 | 1.2.3 on Fabric, 1.2.0 on NeoForge |
| 26.4.1 | Fabric | 25 | 1.2.3 |

## Development

Use Node 24 and the Gradle wrapper. Stonecutter checks in the 1.21.1 NeoForge view. Keep the loader entry points and event wiring in `platform/`, Minecraft API differences in `mc/`, and rendering in `client/`. Forge and NeoForge share deferred registration. Server code must load without Luminel.

- `./gradlew build` runs unit tests and headless equipment tests across all 15 targets. Jars land in `build/libs/`.
- `node tools/generate_resources.mjs` writes recipes and item definitions for the three data formats.
- `node --test tools/*.test.mjs` checks the tooling. `node tools/audit.mjs` checks the jars and their metadata.
- `node tools/boot.mjs` starts the packaged jars on all 20 dedicated server combinations. It downloads server files and writes `eula=true` to the isolated test servers. Run it only if you accept the Minecraft EULA.
- Gradle activates the Git hooks. They lint staged code and commit messages and run `node tools/gate.mjs` on push.

To check the lamp in a muted dev client, run the following inside the shared GPU queue on shared machines.

```sh
node tools/playtest.mjs --node 26.4.1-fabric --mods /absolute/path/to/luminel-1.2.5+26.4.1-fabric.jar
```

Omit `--mods` to exercise the item without the lighting library. The harness uses Blockpilot in a new flat world. For manual testing use `/give @s mininghelmet:mining_helmet`. With Luminel installed, `/luminel owners` should report one drawn light for `mininghelmet` while the helmet is equipped.

## Release workflow

The manual build runs the checks and dedicated server boots. A matching version tag builds the release described in [CHANGELOG.md](CHANGELOG.md). Alphas stay on GitHub. Like Glowline, non-alpha releases target CurseForge and optionally Modrinth for the two 26.1.x jars. Configure the `release` environment with `CURSEFORGE_PROJECT_ID` and `CURSEFORGE_TOKEN` before a non-alpha release. To enable the Modrinth uploads add `MODRINTH_PROJECT_ID` and `MODRINTH_TOKEN`. Project IDs are variables and tokens are secrets.

## License

Choose [Apache 2.0](LICENSE-APACHE) or [MIT](LICENSE-MIT).

Not an official Minecraft product. Not approved by or associated with Mojang or Microsoft.
