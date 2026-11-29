# AIO: SkyBlock Foraging — project rules

Private Fabric add-on for **AIO** on **Fakepixel** (a 1:1 Hypixel SkyBlock copy). Mod id `aio_skyblock_foraging`. It
adds the Foraging category and its features to AIO; it has no client entrypoint of its own and registers through the
`aio` entrypoint (`ForagingAddon : AioAddon`, decision 010 in HaKtrYx/AIO).

## Stack
Same as AIO: Minecraft **26.3** (Fabric, unobfuscated), Java 25, Kotlin 2.4.x, Fabric API, Loom. 2D GUI only through
**Cascade**, world rendering only through **Parallax** (through AIO's `render/` wrappers). Versions live in
`gradle/libs.versions.toml` and match AIO's.

## Dependency rule
- Code here may use base AIO (`dev.haktryx.aio.*` outside `skyblock`), SkyBlock Core (`dev.haktryx.aio.skyblock.*` outside
  the skill packages) and this mod (`dev.haktryx.aio.skyblock.foraging`).
- Never another skill mod: no `skyblock.farming`, `skyblock.mining`, `skyblock.qol`, `skyblock.dungeons`, `skyblock.slayer`.
  `ModBoundaryTest` enforces this (a copy in another skill repo only changes `OWN_PACKAGE`).
- Only public AIO/Core API. If something is `internal` there, change AIO first (one PR per affected repo) and raise the
  `aio` range in `fabric.mod.json`.
- Features never talk to each other directly; they go through AIO's events.

## Package map (`src/main/kotlin/dev/haktryx/aio/skyblock/foraging/`)
- `ForagingAddon` — the add-on: registers the `foraging` category and the feature, and runs the one-time migration from
  Mining's `powder_tracker` in `afterConfigLoad` (read by id from the config file, so Mining is never imported).
- `WhispersTracker` — Forest Whispers per hour, built on Core's `CurrencyTracker` (`CurrencyGroup.WHISPERS`).
- Mixins, if ever needed: Java only, in `dev.haktryx.aio.skyblock.foraging.mixin`, listed in `aio_skyblock_foraging.mixins.json`.
- Resources keep the `aio` namespace (`assets/aio/...`); lang keys of this mod go to `assets/aio/lang/en_us.json` here.

## Features owned
| Feature id | Name |
|---|---|
| `whispers_tracker` | Whispers tracker ("Whispers /h"), built on Core's `CurrencyTracker` |

Feature, setting and keybind ids (`key.aio.whispers_tracker.reset`, `/aio whispers reset`) must never change (config files are shared with AIO).

## Hard rules (short form of AIO's CLAUDE.md)
1. Automation needs an obvious on/off keybind, a HUD state, and stops immediately on world change, disconnect or the kill
   switch. On GUI open it stops too, unless it declares `pausesOnScreen` (decision 007); then it pauses and sends no input
   while paused. An automation that must act inside its own menus may declare `worksInScreen` for those menu titles only
   (decision 008).
2. Re-implement features from scratch; never copy code from other mods.
3. Every feature has a config toggle (off by default if intrusive), a GUI entry and an entry in AIO's `docs/FEATURES.md`.
4. The build below must pass before a task counts as done.
5. ktlint official style, 4 spaces, 140 columns, no wildcard imports, no `!!` outside tests, explicit visibility.

## Build
Publish in this order: AIO (`./gradlew publishToMavenLocal` in `../AIO`), SkyBlock Core (`./gradlew publishToMavenLocal`
in `../AIO-Skyblock-Core`), then build this mod (again after any AIO or Core change):
```
export JAVA_HOME=/opt/jdk25 PATH=/opt/jdk25/bin:$PATH && ./gradlew --no-daemon --max-workers=1 -Dorg.gradle.parallel=false -Dorg.gradle.internal.repository.max.tentatives=12 -Dorg.gradle.internal.repository.initial.backoff=3000 -Porg.gradle.java.installations.paths=/opt/jdk25 --continue ktlintCheck build
```
Only one Gradle build at a time on the shared machine. This mod does not publish. In game it needs the `aio`,
`aio_skyblock` and this mod's jar. Agent roles: `.claude/agents/`; tooling: `docs/DEV.md`.
