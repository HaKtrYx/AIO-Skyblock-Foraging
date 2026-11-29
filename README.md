# AIO: SkyBlock Foraging

Add-on for [AIO](https://github.com/HaKtrYx/AIO) (private Fakepixel SkyBlock Fabric mod, Minecraft 26.3): the Foraging
category with the Whispers tracker (Forest Whispers per hour). See `CLAUDE.md`.

## Build
This mod builds against the published `dev.haktryx:aio` and `dev.haktryx:aio_skyblock` jars (versions in
`gradle/libs.versions.toml`). Publish in this order: AIO, then SkyBlock Core, then build this mod.

1. Publish AIO to your local Maven repository, in a sibling checkout:
   ```
   cd ../AIO && ./gradlew publishToMavenLocal
   ```
2. Publish SkyBlock Core ([HaKtrYx/AIO-Skyblock-Core](https://github.com/HaKtrYx/AIO-Skyblock-Core)), in a sibling checkout:
   ```
   cd ../AIO-Skyblock-Core && ./gradlew publishToMavenLocal
   ```
   Do this again **after any AIO or Core change** (AIO first): this build only sees the jars in `~/.m2`, never their
   sources. Alternatively set `GITHUB_ACTOR` and `GITHUB_TOKEN` (a token with `read:packages`) to pull both from GitHub
   Packages.
3. Build this mod:
   ```
   ./gradlew build
   ```
   If `../AIO/libs/maven` exists, the build also uses AIO's vendored Cascade/Parallax.

Cascade and Parallax come in through the `aio` dependency. Skill mods do not publish anything.

### CI
- Without a sibling `../AIO` checkout there is no vendored `libs/maven`, so Cascade/Parallax must come from
  `maven.starred.foo` (or a copy of AIO's `libs/maven` placed at `../AIO/libs/maven`).
- The default Actions `GITHUB_TOKEN` cannot read another repository's packages. Either grant this repo access to the
  `dev.haktryx:aio` and `dev.haktryx:aio_skyblock` packages (package settings, "Manage Actions access") or use a PAT
  with `read:packages`.

### Dev client
`./gradlew runClient` is configured like AIO's (DevAuth) but has not been verified for this repo (headless build machine).

## Install
Put these jars in `mods/`:
- `aio-<version>.jar` from AIO (`../AIO/build/libs/`; it bundles Cascade and Parallax);
- `aio_skyblock-<version>.jar` from SkyBlock Core (`../AIO-Skyblock-Core/build/libs/`);
- `aio_skyblock_foraging-<version>.jar` from `build/libs/` (not the `-sources` jar);
- Fabric API and Fabric Language Kotlin.
