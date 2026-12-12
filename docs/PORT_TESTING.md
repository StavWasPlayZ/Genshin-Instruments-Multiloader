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
   after a restart; the loader's config button (Mod Menu / mod list) opens it. For the restart, change only one
   non-volume option (label type): options set directly must be saved on their own (Finding 23).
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

### 1.21.1 → 1.21.11 (2026-12-06)

Section 3 rows that applied:

| Row | Why |
|---|---|
| GUI rendering | 1.21.6 rewrite: every screen, widget and note ring; tint is an ARGB argument (rings, accidentals, layout background, clef, staff); options overlay draws the instrument, then `nextStratum()` and vanilla's blur (1.21.1's blend fix removed) |
| Entity render states | Arm poses from `HumanoidRenderState`: new Fabric mixin target; NeoForge render-state modifier registered by `AvatarRenderer` class, four hook poses, AT fallback |
| Item models | 1.21.4 `items/` definitions; `instrument_open` conditional property registered per loader; the horn's flat model is a display-context select (Fabric mixin and NeoForge `separate_transforms` removed) |
| Keybinds / key conflict API | `KeyEvent`, namespaced key category `genshinstrument:keymaps` registered per loader (key codes stay GLFW); check bindings from a 1.21.1 `options.txt` carry over |
| `ResourceLocation` construction | `Identifier` everywhere (sounds, themes, packets) |
| Sound API | `SoundEvent` record (`location()`); check note and held-note playback and section 1.9 |
| Data-pack formats | Recipe ingredients as ids, advancement background asset id, `criterion` package, `pack.mcmeta` range 34-94 in old and new fields |
| Creative tab API | Architectury 19; items built with `setId` |
| A new loader version | NeoForge 21.11 (attachment `MapCodec`, protocol payload client handler, `getDist()`, arm pose modifier by renderer class), FCAP v5, Fabric entity data through `ValueInput`/`ValueOutput` |
| Block removal | `onRemove` → `InstrumentBlockEntity.preRemoveSideEffects` (EMI's block instruments closing on break) |

Not applied: networking (payloads unchanged). Section 4: MIDI hardware doesn't apply (game JDK stays 21).
The code comes from the tested 26.3 port, walked back to 1.21.11's APIs (`MIGRATION_PLAN.md`); the parts that
differ from 26.3 (NeoForge arm pose registration, GLFW keys, `codec()`, `logoFile`, `pack.mcmeta`) were never run.
Result: one failure, Finding 21 (`Mth.clampedLerp` parameter order: pitch / MIDI octave-shift sliders pinned to max), not
caught by the build because the signature kept its types (fixed, now covered by `SliderButtonTest`). Block removal
and block poses passed with EMI 1.21.11 (a NeoForge pose report, Finding 22, was a front-view misread).

### 1.21.11 → 26.2 (2026-12-12)

The code is the tested 26.3 port with 26.3's own changes walked back (`MIGRATION_PLAN.md`), so these rows apply
to what changed from 1.21.11. Section 3 rows that apply:

| Row | Why |
|---|---|
| GUI rendering | 26.1 extraction: `GuiGraphicsExtractor`, `extractRenderState`/`extractBackground`/`extractContents`, `centeredText`, screens set through `Minecraft.gui`; every screen, widget, note ring and the options overlay |
| Entity render states | NeoForge's arm pose bridge registers through `registerAvatarEntityModifier`; Fabric's pose mixin now runs without a refmap (unobfuscated) |
| Keybinds / key conflict API | Fabric API's `fabric-key-mapping-api-v1`; key codes stay GLFW (`KEYSYM`); check transpose and note keys and bindings from a 1.21.11 `options.txt` |
| Sound API | Play distance from `Vec3.atCenterOf` (stop-music radius, block sounds); `resolve` unchanged; note and held-note playback and the stereo/positional/range distances were checked; the stop-music radius was not run |
| Data-pack formats | `pack.mcmeta` 88-107 in the new fields only; trigger and predicate packages moved; check an advancement triggers |
| Creative tab API | Fabric API `CreativeModeTabEvents.modifyOutputEvent`, Architectury 21 |
| A new loader version | NeoForge 26.2 (`bannerFile`/`iconFile`, may construct mods before `Minecraft`), Fabric without remapping (plain jar, server jar built from it), Architectury 21, FCAP 26.2.1 (plain jar checked: Mojang names, no refmap) |

Not applied: networking (payloads unchanged), item models, block removal (`codec()` kept as on 1.21.11),
`ResourceLocation`. Section 4 for this port: MIDI hardware applies (game JDK 21 → 25).
Result: no failures from the port; Findings 23 (NeoForge options saved only alongside a queued option) and 24
(`he_il.json`) predate it and are fixed since (PR #48); themes (1.7) were run afterwards with `tools/test-packs`
and passed.

## Version notes

Notes for 1.21.x are from known Minecraft changes. The 26.x line came out after this page's sources, so
check its changelogs for the areas in section 3 before porting.

- **1.21.1:** NeoForge clients ignore keys sent to an unfocused window, so the driver can't open the inventory there
  (creative tab, F3+T): judge those by hand or on Fabric. The creative screen opens without keys through
  `Minecraft.setScreen(new CreativeModeInventoryScreen(...))` (driver `creative`; how Finding 19's fix was checked). Java Sound doesn't find the driver's MIDI bridge on NeoForge's
  classpath; a real MIDI port needs `snd-virmidi` (root). A version mismatch is testable without old jars: patch
  `GIPacketHandler.PROTOCOL_VERSION`'s inlined constant in a copy of `ProtocolPayload.class`.
- **1.21.11:** Fabric's Loom 1.13 keeps its launch config in `fabric/.gradle/loom-cache/launch.cfg`, as on 1.21.1.
  The driver's key and mouse commands send GLFW codes (mouse left is 0); it has both `creative` and `keyclick`.
  NeoForge 21.11 still reads `logoFile`, not 26.3's `bannerFile`/`iconFile`.
  `Mth.clampedLerp` is `(delta, start, end)` from 1.21.11 on (1.21.1: `(start, end, delta)`): same types, so only
  behaviour breaks; check every `Mth` lerp call on a port. Gamerule ids are snake_case (`advance_time`). On NeoForge, a
  test resource pack listed alone in `options.txt` (`["file/x"]`) loads below `mod_resources`, so GI's own styles win:
  list it as `["vanilla","mod_resources","file/x"]`. NeoForge clients need ~20 s after a long teleport before a screenshot
  shows the loaded chunks.
- **26.2:** Still GLFW input (SDL comes with 26.3): the driver sends GLFW key codes and mouse button 0, as on
  1.21.11. Loom's launch config is in `.gradle/loom-cache/projects/fabric/launch.cfg`, as on 26.3. NeoForge 26.2
  reads `bannerFile`/`iconFile` and warns about `logoFile`, as 26.3 does. From 26.3's run, worth checking here too:
  other players' notes on NeoForge (Finding 18, `Minecraft` cached in a static field) and the creative inventory
  on NeoForge (Finding 19); both fixes are in this code. Loom has no `runServer` arg file; derive the Fabric server
  argv from the client's (see `IN_GAME_TESTS.md` 26.2). A dedicated dev server's world needs
  `level-type=minecraft\:flat` before it is first created, or `/tp … -60 …` lands underground. The driver's `shot`
  reads a stale frame while workspace 8 isn't on screen (pressed notes appear about 0.5 s late, rings are missed);
  judge rings from a visible window, or set `enableVsync:false` and `inactivityFpsLimit:"minimized"` in
  `options.txt` (`tools/test-driver/README.md`). Check that the `gi_test` sink exists before starting clients: when it doesn't,
  streams targeting it fall back to the speakers.
- Keep dev-server console FIFOs outside the project tree while IntelliJ is open.
