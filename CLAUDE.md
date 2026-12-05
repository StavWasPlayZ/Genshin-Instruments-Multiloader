# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## What this is

Genshin Instruments (mod id `genshinstrument`) for Minecraft, built for NeoForge and Fabric from one codebase
(MultiLoader template + Architectury API). It is a **porting-only** repo: one branch per Minecraft version
(`1.20.1` is the default), no new features. Releases continue from v5.1 of the archived loader-specific repos
(Forge `Genshin-Instruments`, Fabric `Genshin-Instruments-Fabric`, NeoForge `Genshin-Instruments-NeoForge`).
Versioning: the major number follows the Genshin Impact instrument version; breaking changes bump the second
number (e.g. 5.2). Community addons (notably Even More Instruments) build on the common API, so public
API changes are addon breaks and belong in the changelog.

## Commands

JDK 21 to run the game on 1.21.1 (newer Minecraft versions need newer JDKs, so check the branch's
`java_version` in `gradle.properties`); builds here use `JAVA_HOME=$HOME/.jdks/openjdk-23.0.2`.

```sh
./gradlew build                                  # all modules + unit tests (common/src/test, JUnit 5)
./gradlew :common:test --tests '*NoteSoundTest'  # single test class
./gradlew :fabric:runGametest                    # headless Fabric GameTests (fabric/src/gametest)
./gradlew :fabric:runClient / :neoforge:runClient   # dev clients
./gradlew :fabric:runServer / :neoforge:runServer   # dev servers
./gradlew publishToMavenLocal                    # what Even More Instruments builds against locally
```

Scripted in-game testing: `tools/test-driver/` (see its README; Linux only). Results of in-game runs are
kept in `docs/IN_GAME_TESTS.md`; `docs/PORT_TESTING.md` sorts which checks a version port must redo.
`docs/MIGRATION_PLAN.md` records how the port was done (platform "seams", phases).

## Architecture

- **Modules:** `common` holds nearly all code; `neoforge` and `fabric` only do loader-specific wiring
  (entrypoints, mixins, model hooks). `common` can't see loader code.
- **Source sets:** `common/src/main` is server-safe; client-only code lives in `common/src/client` (and
  `fabric/src/client`). Server-side classes reach client behaviour through `ClientBridge` instead of
  referencing client classes. Loader specifics go through Architectury APIs or `platform/Services`.
- **Events:** GI declares its own events with Architectury; mixins only fire events, and the logic lives in
  listeners (`ClientEvents`, `ServerEvents`).
- **Networking:** `ModPacketHandler` is the generic per-mod packet handler addons reuse; `GIPacketHandler`
  is GI's. Held notes and other players' notes identify their initiator with `InitiatorID`.
- **Instrument screens** (`client/gui/screen/instrument/partial`) are composed, not inherited:
  `InstrumentScreen` picks parts through factory methods (`createLayout`, `addNotes`, `createResources`,
  `createMidiReceiver`, ...). `InstrumentResources` (textures/theme), `Transposition`, `InstrumentNotes`
  (notes in insertion order, keys, sound slots), per-note `INotePlayBehavior` (`TapPlayBehavior` /
  `HeldPlayBehavior`), static helpers `HeldNotes` / `SharedScreen`, layouts (`NoteGrid`, drum layouts),
  injected `IInstrumentDefaults`. Visual state (pressed/held/foreign, held rings) belongs to the
  `NoteAnimationController`s; nothing non-visual may depend on it. `NoteButtonRenderer` stays generic.
- **Sounds:** `NoteSound` / `HeldNoteSound` registered through `NoteSoundRegistrar` / `HeldNoteSoundRegistrar`;
  held sounds chain attack/hold/release `HeldNoteSoundInstance`s tracked in `HeldNoteSounds`.

## Conventions

- Braces on every body except one-line flow guards (`return`/`continue`/`break`/`throw`).
- Interfaces classes implement get an `I` prefix (`IInstrumentLayout`); events and suppliers don't.
- Javadoc `{@link}`: import the class, don't write fully qualified names.
- Run IntelliJ inspections on changed files. Suppress real false positives (`//noinspection` for one line,
  `@SuppressWarnings` otherwise) rather than contorting code; no comment unless the reason isn't obvious.
- Utility classes are `final` with a private constructor.
- Commits: Conventional Commits, prose body; credit the maintainer's part in a `Stav's input:` line.
- Work lands as one branch + PR per job, squash-merged on GitHub: the squash commit is only
  `<title> (#N)` (no body); the PR description holds the summary and `Stav's input:`, no commit list.
  Wrap anything starting with `@` (annotations, Javadoc tags) in backticks in GitHub text.
