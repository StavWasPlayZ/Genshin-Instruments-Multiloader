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
5. Creative tab lists the instruments, in order.
6. Options screen opens; one option of each kind (label type, pitch, volume) applies; config persists
   after a restart; the loader's config button (Mod Menu / mod list) opens it.
7. Theme reload (F3+T) with `gi-test-tint` + `gi-test-sprites` from `tools/test-packs` (section 3, "Themes and
   resource packs").
8. Multiplayer, two clients: the other player sees you playing and hears your notes; walk out of
   range and back.
9. A recipe crafts the instrument; an advancement triggers.
10. MIDI: one note from a device presses a button.

## 3. Full re-test - only when the port changed that area

Re-run the matching `IN_GAME_TESTS.md` section when the version diff hits it:

| If the port changes... | Re-test |
|---|---|
| Networking (e.g. 1.20.2 configuration phase, 1.20.5 `CustomPacketPayload`/`StreamCodec`) | All multiplayer sections, protocol refusal, held notes remotely |
| Item NBT → data components (1.20.5) | Instrument items, open state from items, save compat (EMI records especially) |
| Data-pack folder renames (1.21: `advancements`→`advancement`, `tags/items`→`tags/item`, `recipes`→`recipe`) | Recipes, tags, advancements, recipe viewers |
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

## Version notes

Notes for 1.21.x are from known Minecraft changes. The 26.x line came out after this page's sources, so
check its changelogs for the areas in section 3 before porting.
