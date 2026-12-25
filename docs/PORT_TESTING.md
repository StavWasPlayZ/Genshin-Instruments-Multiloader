# Testing a port to a new Minecraft version

The full in-game run (`IN_GAME_TESTS.md`) takes hours. Most of it doesn't need repeating for every
version port: it tests logic that the port doesn't touch, and that automated tests already cover. This
page sorts the tests so each port only re-tests what can actually break.

## Rule of thumb

A test needs re-doing on a port when the code it exercises **calls Minecraft or loader APIs that changed
between the versions**. Pure GI logic doesn't change; rendering, networking, models, data formats and
mixins do.

## 1. Given - automated, no manual testing

If `./gradlew build` (unit tests) and `./gradlew :fabric:runGametest` pass on the new version, these are
covered:

| Area | Covered by |
|---|---|
| Note maths: transpose, pitch offsets, pitch range, clamping | `NoteSoundTest` |
| `InitiatorID` parsing, length guard, network round-trip | `InitiatorIDTest` |
| Packet ids per mod namespace | `ModPacketHandlerTest` |
| Registrar params (stereo, already-registered, chains), held registrar lengths | `NoteSoundRegistrarTest`, `HeldNoteSoundRegistrarTest` |
| MIDI device selection logic: index/name lookup, built-ins hidden, off/on reopen, failed open, None | `MidiControllerTest` |
| Instrument open state on the server: item held/removed, off-hand, block distance, logout, start-tracking sync | Fabric GameTests |
| Every instrument recipe loads (data-pack folder and format) and crafts its instrument | `RecipeTests` (Fabric GameTest) |
| Creative tabs: GI's tab lists the 7 instruments in order; Tools & Utilities ends with them | `CreativeTabTests` (Fabric GameTest; NeoForge's tab event is still smoke-test item 5) |

Java's MIDI API (`javax.sound.midi`) is part of the JDK, not Minecraft, so MIDI device handling only needs
re-testing if the JDK version changes.

**Worth adding to make more of the list "given":** encode/decode round-trip tests for every packet
(protects the networking rewrite below), and theme-JSON parsing tests (needs the parsing split away from
`InstrumentScreen`, see the unit-test audit).

## 2. Smoke test - every port, about 15 minutes, one loader each

Quick checks that the port's API changes didn't break the obvious paths. Do them on each loader the
version ships for.

1. Client and dedicated server start; the server jar boots; a client joins.
2. Every instrument opens, shows notes and plays a sound (one note each).
3. One note-ring and held note (Nightwind Horn) look and sound right; the Horn's flat GUI model and 3D
   in-hand model are right.
4. Third-person arm pose while playing, item and block instrument.
5. Creative tab lists the instruments, in order (Fabric: `CreativeTabTests`). On NeoForge, also check that every
   vanilla tab still has items: a failing tab event empties all later tabs (Finding 19).
6. Options screen opens; one option of each kind (label type, pitch, volume) applies; config persists
   after a restart; the loader's config button (Mod Menu / mod list) opens it.
7. Theme reload (F3+T) with `gi-test-tint` + `gi-test-sprites` from `tools/test-packs` (section 3, "Themes and
   resource packs").
8. Multiplayer, two clients: the other player sees you playing and hears your notes; walk out of
   range and back.
9. An advancement triggers (recipes are covered by `RecipeTests`).
10. MIDI: one note from a device presses a button.

## 3. Full re-test - only when the port changed that area

Re-run the matching `IN_GAME_TESTS.md` section when the version diff hits it:

| If the port changes... | Re-test |
|---|---|
| Networking (e.g. 1.20.2 configuration phase, 1.20.5 `CustomPacketPayload`/`StreamCodec`) | All multiplayer sections, protocol refusal, held notes remotely |
| Item NBT → data components (1.20.5) | Instrument items, open state from items, save compat (EMI records especially) |
| Data-pack folder renames (1.21: `advancements`→`advancement`, `tags/items`→`tags/item`, `recipes`→`recipe`) | Tags, advancements, recipe viewers (recipes themselves: `RecipeTests`) |
| `ResourceLocation` construction (1.21: `fromNamespaceAndPath`) | Sounds registering per namespace, themes, packets (build catches most) |
| GUI rendering (1.21.2 blit/render types, 1.21.6 GUI render rewrite) | All screens, note rings, accidentals tint, blend state, background, scaling |
| Entity render states (1.21.2+: models pose from render state, not the entity) | Arm poses on both loaders; the Fabric pose mixin and the Forge/NeoForge bridge |
| Item models (1.21.4 item model definitions replace `ItemProperties`) | Horn model swap, `instrument_open` predicate, every item model |
| Sound API or sound engine | Section 1.9 measurements (channel type, distance, volume, held release) |
| Keybinds / key conflict API | Transpose keys, conflict context |
| Creative tab API | Tab order, vanilla tab entries |
| A new loader (NeoForge replacing Forge on 1.21+) | Everything loader-specific: entrypoints, events bridge, config, key context, server boot |

Write down per port which rows applied, so the next port starts from that list.

### Themes and resource packs

The packs, and what each one should show, are in `tools/test-packs/README.md`.

- **Every port:** `gi-test-tint` + `gi-test-sprites`. GUI draw and tint code changes almost every version (shader
  colour on 1.20.1/1.21.1, an ARGB argument from 1.21.11, `GuiPipeline` on 26.4), and a port can rename texture
  paths or `Identifier`s. About 5 minutes per loader: all 7 instruments, a held horn note, the Vintage Lyre's
  flats, the Ukulele chord row, then pack off/on and a reload.
- **Only when the port touches what they test:** `gi-test-global` (the resource-loading or reload-listener API:
  `ReloadListenerRegistry`, `ResourceManager.getResource`, `openAsReader`), `gi-test-lang` (key-mapping
  categories, the translation system, lang key changes), `gi-test-sounds` (the sound API, `sounds.json` or
  `SoundEvent` registration: the same trigger as the "Sound API or sound engine" row above).
- **Never in game:** theme fallbacks and malformed or legacy styles are GI-only logic, covered by
  `InstrumentThemeLoaderTest`. A broken player pack is the player's problem: GI only logs a warning that the
  style was skipped or ignored, then moves on.

## 4. Never-given - always manual

- Anything judged by ear or eye beyond pass/fail: timbre, how the stereo image and fades feel.
- Real MIDI hardware (only if the MIDI code or JDK changed).
- Compatibility with other mods on that version (performance mods, recipe viewers, EMI).
- Save compatibility between the previous and new release on the same version.

## Ports so far

Which section 3 rows applied per port (results in `IN_GAME_TESTS.md`).

### 1.20.1 → 1.21.1 (2026-12-05)

Section 3 rows that applied:

| Row | Why |
|---|---|
| Networking | 1.20.2 configuration phase, 1.20.5 `CustomPacketPayload`/`StreamCodec`; GI packets in `ModPayload`; new NeoForge `ProtocolPayload` |
| Item NBT → data components | 1.20.5; GI items carry no NBT, only save compat; player-data block pos now an int array |
| Data-pack folder renames | 1.21 `recipe`/`advancement`/`tags/item`; recipe results and icons use `id`; trigger id moved to `genshinstrument:`; two `"tag"` item predicates fixed |
| `ResourceLocation` construction | 1.21 factories (sounds, themes, packet ids) |
| GUI rendering | 1.20.2 menu background/blur, 1.21 blur blending, `LinearLayout` → `EqualSpacingLayout`, consent screen |
| Item models | `neoforge:separate_transforms`; Fabric `ItemRendererMixin` signature |
| Keybinds | key conflict context moved to NeoForge |
| Creative tab API | Architectury 13 `CreativeTabRegistry` |
| A new loader | NeoForge replaces Forge: entrypoint, attachment, start-tracking, enum-extension poses, config, protocol |

Not applied: entity render states (1.21.2+), 1.21.2+ GUI render types, item model definitions (1.21.4), sound API.
Section 4 for this port: MIDI hardware applies (game JDK 17 → 21).

### 1.21.1 → 26.3 (2026-12-06)

Section 3 rows that applied:

| Row | Why |
|---|---|
| GUI rendering | 1.21.6 rewrite and 26.1 extraction: every screen, widget and note ring; tint is an ARGB argument (rings, accidentals, layout background, clef, staff); options overlay draws the instrument in its background stratum, then vanilla's blur (1.21.1's blend fix removed) |
| Entity render states | Arm poses from `AvatarRenderState`: new Fabric mixin target, NeoForge render-state modifier with four hook poses and an AT fallback |
| Item models | 1.21.4 `items/` definitions; `instrument_open` is a conditional property registered per loader; the horn's flat model is a display-context select (Fabric mixin and NeoForge `separate_transforms` removed) |
| Keybinds / key conflict API | SDL scancodes, `KeyEvent`, namespaced key category `genshinstrument:keymaps` registered per loader; check bindings from a 1.21.1 `options.txt` carry over |
| `ResourceLocation` construction | `Identifier` everywhere (sounds, themes, packets) |
| Sound API | `getOrResolve`, `SoundEvent` record; check note and held-note playback and section 1.9 |
| Data-pack formats | Recipe ingredients as ids, advancement background asset id, trigger `player` predicate, `pack.mcmeta` `min_format`/`max_format` |
| Creative tab API | Architectury 22; items built with `setId` |
| A new loader version | NeoForge 26.3 (attachment `MapCodec`, protocol payload client handler, `getDist()`), Fabric API renames (`fabric-key-mapping-api-v1`, FCAP v5) |
| Block removal | `onRemove` → `InstrumentBlockEntity.preRemoveSideEffects` (EMI's block instruments closing on break) |

Not applied: networking (payloads unchanged). Section 4 for this port: MIDI hardware applies (game JDK 21 → 25).
Tested in game (see `IN_GAME_TESTS.md`, 26.3): smoke test on both loaders plus every row above except block removal
(no GI block instrument; EMI 26.3). Networking still applied in practice: a client-side static
`Minecraft.getInstance()` broke every S2C note packet on NeoForge (Finding 18).

### 26.3 → 26.4 (2026-12-11)

From `typed-player-state/26.3`. Section 3 rows the port touched:

| Row | Why |
|---|---|
| GUI rendering | Extraction takes only `GuiGraphicsExtractor` (mouse and partial tick read from it, ring animation too); `GuiPipeline.TEXTURED`; note hover uses `isHighlighted` (mouse hover / keyboard focus by last input type); options overlay draws the instrument through `extractWithoutMouse`; cycle buttons' callbacks |
| Item models | `instrument_open` registered into the new client registry (Fabric directly, NeoForge through `RegisterEvent`) |
| Sound API | `resolveAndSelectSound` replaces `getOrResolve` (the play range widening); vanilla's empty sounds are gone: check note and held-note playback, and hearing notes from 16+ blocks away |
| Keybinds | `KeyEvent` gained a `repeat` flag: check holding a note key and the transpose keys behave as on 26.3 |
| Data-pack formats | `pack.mcmeta` `min_format` 104 / `max_format` 129: no incompatible-pack warning, advancements load |
| A new loader version | NeoForge 26.4 beta pinned to 26.4.0.5-beta (Architectury 23.0.1 fails on later builds), Forge Config API Port v6 (config registration rewritten on both loaders): config persists, Mod Menu 22 / mod list config button |

Not touched: networking, data components, attachments (save format unchanged), entity render states (mixin
targets and the NeoForge pose bridge unchanged), creative tab API, block removal.

Tested in game (see `IN_GAME_TESTS.md`, 26.4): smoke test on both loaders plus every row above. No findings. Only
note highlighting (`isHighlighted` depends on the last input type, which the driver can't set) needs a human.
Section 4 for this port: MIDI hardware doesn't apply (JDK 25 as on 26.3).

## Version notes

Notes for 1.21.x are from known Minecraft changes. The 26.x line came out after this page's sources, so
check its changelogs for the areas in section 3 before porting.

- **1.21.1:** NeoForge clients ignore keys sent to an unfocused window, so the driver can't open the inventory there
  (creative tab, F3+T): judge those by hand or on Fabric. The creative screen opens without keys through
  `Minecraft.setScreen(new CreativeModeInventoryScreen(...))` (driver `creative`; how Finding 19's fix was checked). Java Sound doesn't find the driver's MIDI bridge on NeoForge's
  classpath; a real MIDI port needs `snd-virmidi` (root). A version mismatch is testable without old jars: patch
  `GIPacketHandler.PROTOCOL_VERSION`'s inlined constant in a copy of `ProtocolPayload.class`.
- **26.3:** NeoForge constructs mods before `Minecraft` exists: never cache `Minecraft.getInstance()` in a static
  field (GI's `ClientEvents` did; Finding 18): look it up where it's used. Mouse buttons are SDL numbers
  (left = 1). Architectury 22.1.7's `CreativeTabOutput.accept` throws on NeoForge (inserts after an empty stack), so GI
  appends through its `ICreativeTabHelper` service instead (Finding 19).
  NeoForge 26.3 deprecates `logoFile` in `neoforge.mods.toml` (a warning screen on every dev launch): GI uses
  `bannerFile` and `iconFile`, which NeoForge 21.1 doesn't read (Finding 20). The dev clients can be driven unfocused
  for the inventory and advancements through `KeyMapping.click` (driver `keyclick`). ModDevGradle's NeoForge server
  run has no `nogui`, and `--args=nogui` lands before the main class: `neoforge/build.gradle` adds it as a program
  argument (1.21.1 too).
- **26.4:** NeoForge is pinned to 26.4.0.5-beta until Architectury follows the `RenderGuiEvent` rename. Widget hover
  is `isHighlighted`: hover only when the last input was the mouse, focus only when it was the keyboard. The driver
  calls screen handlers directly, so judge note highlighting by hand. `KeyEvent` has a `repeat` flag (the driver always
  sends false). NeoForge orders `resourcePacks` in `options.txt` as written: a test theme pack must come after
  `mod_resources`, or GI's own assets override it.
  **26.4.1** (2026-12-25): common and Fabric build on 26.4.1 (Fabric API 0.170.1+26.4.1, NeoForm 26.4.1-1), and one
  jar per loader keeps `[26.4, 26.5)`. The hotfix changed no API GI uses and kept the pack formats (104 / 129); the
  published minimums don't need it either: Fabric API is `*`, Architectury 23.0.1 and Forge Config API Port 26.4.1 ask
  for `>=26.4` / `~26.4-` and Fabric API 0.169.x, and Fabric API 0.170.1 needs no newer Fabric Loader (`>=0.20.0`).
  The production Fabric jar booted (server and client, instruments played) on both 26.4 and 26.4.1. NeoForge stays
  on 26.4.0.5-beta (a 26.4 build; Architectury 23.0.1 fails on later betas), so the NeoForge jar is only run on 26.4.
- Keep dev-server console FIFOs outside the project tree while IntelliJ is open.
