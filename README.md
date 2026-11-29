# AIO: SkyBlock Foraging

Add-on for [AIO](https://github.com/HaKtrYx/AIO) (private Fakepixel SkyBlock Fabric mod, Minecraft 26.3): the Foraging
category with the Whispers tracker (Forest Whispers per hour). See `CLAUDE.md`.

## Build
This mod builds against the published `dev.haktryx:aio` jar (version in `gradle/libs.versions.toml`).

1. Publish AIO to your local Maven repository, in a sibling checkout:
   ```
   cd ../AIO && ./gradlew publishToMavenLocal
   ```
   Do this again **after any AIO change**: this build only sees the AIO jar in `~/.m2`, never the AIO sources.
   Alternatively set `GITHUB_ACTOR` and `GITHUB_TOKEN` (a token with `read:packages`) to pull AIO from GitHub Packages.
2. Build this mod:
   ```
   ./gradlew build
   ```
   If `../AIO/libs/maven` exists, the build also uses AIO's vendored Cascade/Parallax.

Cascade and Parallax come in through the `aio` dependency. Skill mods do not publish anything.

### CI
- Without a sibling `../AIO` checkout there is no vendored `libs/maven`, so Cascade/Parallax must come from
  `maven.starred.foo` (or a copy of AIO's `libs/maven` placed at `../AIO/libs/maven`).
- The default Actions `GITHUB_TOKEN` cannot read another repository's packages. Either grant this repo access to the
  `dev.haktryx:aio` package (package settings, "Manage Actions access") or use a PAT with `read:packages`.

### Dev client
`./gradlew runClient` is configured like AIO's (DevAuth) but has not been verified for this repo (headless build machine).

## Install
Put these jars in `mods/`:
- `aio-<version>.jar` from AIO (`../AIO/build/libs/`; it bundles Cascade and Parallax);
- `aio_skyblock_foraging-<version>.jar` from `build/libs/` (not the `-sources` jar);
- Fabric API and Fabric Language Kotlin.

<!-- TODO(070b2): SkyBlock Core still lives inside the aio jar. When it moves to HaKtrYx/AIO-Skyblock-Core, add
     "aio_skyblock" to "depends" in fabric.mod.json, depend on dev.haktryx:aio_skyblock in the build, and list the
     aio_skyblock jar above. -->
