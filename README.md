# Custom API

![Custom API](docs/banner.png)

**An optional Fabric library for shared shortcuts in the Custom family of Minecraft mods.** A participating mod registers its own editor. Custom API places the available shortcuts together and keeps track of which screen to return to.

[Download on Modrinth](https://modrinth.com/mod/custom-api) · [Report an issue](https://github.com/Zazac1/Custom-API/issues) · [Changelog](CHANGELOG.md) · [Developer guide](docs/integration.md)

## Install

1. Use Minecraft Java Edition with Fabric Loader and Java 25. Choose the file for your exact game version.
2. Place one Custom API JAR in the instance’s `mods` folder. Install a mod version that explicitly supports Custom API to see its shortcuts.
3. Start the game. Check the right edge of the title or pause menu. If a provider routes its title action to Mod Menu, use that mod’s settings there. **Ctrl + Shift + M** lists available actions when space is limited.

| Minecraft | Minimum Fabric Loader | Beta file |
| --- | --- | --- |
| 26.3 | 0.19.5 | `customapi-1.0.0-rc.2+26.3.jar` |
| 26.4 | 0.20.1 | `customapi-1.0.0-rc.2+26.4.jar` |

The library runs on the client. A dedicated server needs no installation. Mod Menu is optional. Fabric API is only needed if another mod requires it. Other loaders and older game versions are outside this beta.

**Installed by itself, Custom API adds no buttons.** Older mods keep their existing controls until they opt in. Each mod owns its data, permissions, networking and save behavior. This beta includes a client registry and menu integration. Shared editor widgets and data exchange between editors are still under development.

## In game

These screenshots show integration tests with development builds of four mods on Fabric 26.4. The example editors are separate downloads when their respective authors release compatible versions.

![The lower right column contains four shortcuts in a test instance](docs/title.png)

![The pause menu in a disposable single-player world](docs/pause.png)

[Custom API in Mod Menu on Fabric 26.3](docs/mod-menu.png)

## Build from source

Use `fabric/26.4` (the default branch) for Minecraft 26.4 and `fabric/26.3` for Minecraft 26.3. Both branches share the same source tree for this beta so the two adapters use one contract and test suite. Select the target explicitly with `-Pmc` as shown below. Gradle defaults to 26.4 on both branches. The `fabric263` and `fabric264` directories contain version-specific code. Use JDK 25 and Gradle 9.8 with Fabric Loom for a development build.

```sh
gradle -Pmc=26.3 build
gradle -Pmc=26.4 build
```

Run `python -B build.py --test` with Python 3.11+ and a JDK to check the registry and layout without launching Minecraft. The release packaging script `python -B build.py --api` uses populated Windows x64 Loom and Maven caches for both versions. It compiles with javac and writes reproducible ZIP entries under `dist`. Compare with [SHA-256](SHA256SUMS.txt). Normal Gradle output may have different archive metadata.

## Custom mod family

Explore [Custom Recipe](https://modrinth.com/mod/custom-recipes-mod), [Custom Music Disc](https://modrinth.com/mod/custom-music-disc-cmd) and the [Custom (Modpack Tools) collection](https://modrinth.com/collection/A8UoEtAf). Check each release for explicit support. The family name alone does not imply integration.

## Credits

MIT license for the source code. The CA logo and banner were made in Blockbench using Ewan Howell’s Minecraft Title Generator. Screenshots show Minecraft and the participating mods. Minecraft belongs to Mojang and Microsoft. This project is independent and unofficial.
