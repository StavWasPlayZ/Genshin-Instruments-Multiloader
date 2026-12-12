# Genshin Instruments — 1.20.1 Multiloader Migration Plan

**Decision: vanilla MultiLoader-Template. No Architectury (not the API, not the Loom fork, not the hybrid).**

> **Superseded in part:** the build stays vanilla MultiLoader-Template, but Architectury **API** is now a
> hard dependency. See "Architectury migration" near the end.

Rationale in `scratchpad/architectury-research.md`. Short version: the loader-bound code is only ~950 LOC
(Forge) / ~1140 LOC (Fabric) in ~15 isolated seams; the mod already ships its own event/tab/packet
abstractions that Architectury cannot express; Forge currently has **zero** runtime deps and Architectury API
would break that; and the template's Forge module runs on `net.neoforged.moddev.legacyforge`, the same plugin
family that builds NeoForge on later branches — so this build logic carries forward to every future branch.

Scope: **1.20.1 = two loaders (Forge + Fabric).** No Quilt code exists anywhere. NeoForge starts at 1.20.5.

### Does "more loaders, more versions later" change the verdict? No — it reinforces it.

- **NeoForge** is the case that matters, and the template already wins it: its Forge module runs
  `net.neoforged.moddev.legacyforge`, the *same plugin family* as `net.neoforged.moddev`. A `neoforge/` module
  on later branches is a near-copy of `../forge`, and the `buildSrc` convention plugins carry over untouched.
  Under Architectury you'd instead be on a Loom fork for all three loaders, permanently off the toolchain
  NeoForge itself ships.
- **Quilt costs ~zero either way** — quilt-loader loads Fabric mods natively, so "Quilt support" is a
  `quilt.mod.json` and a CurseForge tag, not a module. It is not an argument for Architectury.
- **More versions makes Architectury's downside worse, not better.** Each new MC version gates on
  architectury-loom *and* architectury-api shipping before you can start; historically weeks of lag. With
  ~10 live branches, that's ~10 blocked branches from one upstream stall, and one Loom-fork regression breaks
  all of them at once. The vanilla path's per-version cost is `../gradle.properties` edits plus genuine MC API
  breaks — which you pay under Architectury too.
- **On 1.21+ the divergence *shrinks*.** Forge fades, branches become common + fabric + neoforge, and
  NeoForge's API shapes are close enough to Forge's that most `forge/*Impl` files port with import swaps. The
  15-seam `platform/` layer is the thing that scales here — it is loader-count-agnostic by construction, and
  adding a loader means implementing 15 known interfaces, with the compiler enumerating them for you.

The one thing to genuinely re-evaluate later: if you ever add a 4th+ loader **and** the seam count grows past
~30, revisit. At 15 seams and 3 loaders, hand-rolled wins.

---

## Design principles (so this is pleasant to work in)

1. **Common owns the mod. Loaders own the plumbing.** A loader module should contain only: entrypoint,
   `*Impl` service classes, event-bus bridges, mixins. If real mod logic ends up in `../forge` or `../fabric`,
   that's a bug in the abstraction.
2. **One chokepoint: `platform/Services.java`.** Every platform capability is reached as
   `Services.REGISTRY.of(...)`, `Services.NETWORK.sendToServer(...)`. No scattered `ServiceLoader.load()`.
3. **Interfaces, not string-convention codegen.** Moving a class breaks the *compile*, not the runtime.
4. **Fabric's version is canonical where the two diverged** — its abstractions are already loader-neutral.
5. **Unify on `@Environment` in common, backed by a real client source set.** See "Side separation" below.
6. **Package stays `com.cstav.genshinstrument` for all common code** so `evenmoreinstruments` imports don't
   move. Loader code lives under `.fabric` / `.forge`.

---

## Side separation (client/server)

All three things asked for here are worth doing.

### ✅ `@Environment` in common, on both loaders — yes, and it costs nothing

`net.fabricmc.api.Environment` is declared `@Retention(RetentionPolicy.CLASS)`. Class-retention annotations are
**not** resolved by the JVM at runtime, so on Forge — where `net/fabricmc/api/Environment` does not exist —
the annotation is silently skipped. No `NoClassDefFoundError`, no `TypeNotPresentException`. This is exactly
why the cross-platform setups you've seen do it, and it does **not** require Architectury; Architectury merely
*rewrites* `@Environment`→`@OnlyIn` as a nicety.

Wiring: add to `common/build.gradle`

```groovy
compileOnly "net.fabricmc:fabric-loader:${fabric_loader_version}"
```

`compileOnly`, so nothing leaks into the published jar. Common keeps all 85 `@Environment` annotations
verbatim from the Fabric source — which means **Phase 1's annotation-stripping pass disappears entirely**,
and the Fabric tree copies over untouched. Forge's `*Impl` classes keep using `@OnlyIn` locally if you prefer;
inside `forge/` either works.

Caveat, stated plainly: on 1.20.1 **neither annotation is enforced**. Forge stopped stripping client classes,
and Fabric only strips in production remap. They are documentation. Real enforcement is the next item.

### ✅ Source-set split — yes, and it's the actual win

Restructure common as:

```
common/src/main/java/…      # server-safe + shared
common/src/client/java/…    # the ~90 GUI/MIDI/screen files
```

Wiring is small because the template consumes common by **source inclusion**, not by jar:

1. `common/build.gradle` — declare a `client` source set, and expose it as a new consumable configuration
   `commonClientJava` alongside the existing `commonJava`/`commonResources` artifacts.
2. `buildSrc/multiloader-loader.gradle` — add a resolvable `commonClientJava` and append it to
   `compileJava.source`, `javadoc.source`, `sourcesJar`, mirroring the existing `commonJava` block.

**Where the enforcement actually comes from:** `common`'s own build uses
`net.neoforged.moddev.legacyforge` with a *merged* client+server MC artifact, so `common:compileJava` alone
can't catch a stray client import. Get the guarantee from Fabric instead — enable Loom's native split:

```groovy
loom { splitEnvironmentSourceSets() }
```

in `fabric/build.gradle`, feeding `commonJava` to `sourceSets.main` and `commonClientJava` to
`sourceSets.client`. Loom gives `sourceSets.main` a genuinely **server-only** Minecraft classpath, so any
client reference from server-side common becomes a **compile error on the Fabric module**. Fabric becomes the
oracle: if `./gradlew :fabric:build` is green, common's side separation is provably correct — and that
guarantee transfers to Forge and to every future NeoForge module for free. `fabric.mod.json` then splits its
entrypoints into `main` / `client` blocks accordingly.

This subsumes the annotations: `@Environment` becomes redundant documentation once directories enforce it.
Keep both — the annotation reads well at the call site, the source set is what actually holds the line.

Cost: ~half a day of build wiring, and moving ~90 files. Do it in **Phase 1.5**, after common lands and before
the platform seams — the seam interfaces then land on the correct side from the start
(`platform/client/IClientHelper` etc. belong in `src/client`).

### ✅ Separate server-only jar — yes. Earlier reasoning was wrong.

The first pass of this plan argued against it on the grounds that stripping client *classes* saves nothing.
That was the wrong thing to measure. Actual resource footprint:

| Path | Size | Needed by dedicated server |
|---|---:|---|
| `assets/…/sounds/` | **7.0 MB** | no |
| `assets/…/textures/` | 304 KB | no |
| `assets/…/models/` | 88 KB | no |
| `assets/…/lang/` | 44 KB | no — servers send translation *keys*, clients resolve them |
| `data/` | 128 KB | **yes** (advancements, tags, recipes) |
| **total** | **7.6 MB** | **~130 KB** |

A server jar is **~98% smaller**. For a sound-heavy instrument mod that is the whole jar, and the argument
compounds exactly as you say across Genshin Instruments + Even More Instruments — an admin running both drops
double-digit MB. That matters for paid server hosting, modpack server-pack downloads, and container images.
Concede the point; CurseForge's server-pack designation and Modrinth's per-version environment flags are
adequate UX, and you're the one publishing.

**Build it by excluding resources, not classes.** `serverJar` = `jar` minus `assets/**`. Keep every class,
including client ones:

- Nothing to trim from the entrypoint lists, so no `NoClassDefFoundError` risk from a half-stripped graph.
- The Fabric `client` source set already gates client classes behind a client-only entrypoint, so they are
  loaded on a dedicated server exactly never — they're inert bytes, and they're the cheap part anyway.
- Excluding `assets/**` is a one-line, obviously-correct rule with no cross-class reachability analysis behind
  it. Excluding classes is not.

The failure mode of someone running a server jar on a client is then *loud and immediate* — missing sound and
texture resources, not subtly-degraded behaviour — which is the right way for that mistake to surface.

Implement as a `serverJar` task in `../buildSrc/src/main/groovy/multiloader-loader.gradle` so both loader
modules inherit it, and so the whole thing lifts into the EMI repo unchanged. Artifact naming:
`${mod_id}-${loader}-${minecraft_version}-${version}-server.jar`. **Phase 5 work** — it depends on nothing
except a working build, so it can't block anything.

---

## Phase 0 — Baseline the template *(half a day)*

Get a green build before a single line of mod code lands.

1. `../gradle.properties`: `group=com.cstav`, `mod_id=genshinstrument`, `mod_name`, `mod_author=StavWasPlayZ`,
   `version`, `description`, `license`. Add `forgeconfigapiport_version=8.0.0`.
2. `../settings.gradle`: `rootProject.name = 'Genshin-Instruments-Multiloader'`.
3. **Add every new key to the `expandProps` map** in `../buildSrc/src/main/groovy/multiloader-common.gradle` —
   silent-failure trap #1. `fabric.mod.json`'s `id` is not expandable; set it by hand.
4. `../common/build.gradle`: `compileOnly` on Forge Config API Port's `-common` artifact (common code uses
   `ForgeConfigSpec` directly). `../fabric/build.gradle`: `modApi` the `-fabric` artifact.
5. Run `./gradlew build` and both `runClient` configs on the untouched example mod. **Do not proceed until
   both loaders launch.**

**Gate: vanilla template builds and runs on both loaders.**

## Phase 1 — Land common, verbatim, from Fabric *(1 day)*

Fabric is the donor because its abstractions are already loader-neutral.

1. Copy all 123 shared files from the Fabric repo into `common/src/main/java/com/cstav/genshinstrument/`.
2. Copy `src/main/resources` wholesale (assets, data, lang, sounds.json, advancements, tags) into
   `../common/src/main/resources`. Exclude `fabric.mod.json` and the mixin configs.
3. **Keep every `@Environment(EnvType.CLIENT)` as-is** — `compileOnly fabric-loader` in common makes them
   compile, and class retention makes them harmless on Forge. No stripping pass.
4. **Mechanical pass:** delete every `net.fabricmc.*` loader import *except* `net.fabricmc.api.{EnvType,
   Environment}`; leave the call sites broken. The compiler is now your worklist.
5. Rename `client/gui/screen/instrument/ukelele/` → `ukulele/` (Fabric spelling already correct — verify).
   Keep `GloriousDrumNoteLabel` at Fabric's `client/config/enumType/label/`.

**Gate: `common` compiles except for the ~15 known platform seams. Note the exact error list — it *is* the
Phase 2 checklist.**

## Phase 1.5 — Split the client source set *(half a day)*

Do this **before** Phase 2, so the seam interfaces land on the correct side from the start.

1. `../common/build.gradle`: declare the `client` source set; expose `commonClientJava` as a consumable
   configuration next to the existing `commonJava`/`commonResources` artifacts.
2. `../buildSrc/src/main/groovy/multiloader-loader.gradle`: add the resolvable `commonClientJava` and append
   it to `compileJava.source`, `javadoc.source`, and `sourcesJar` — mirror the existing `commonJava` block.
3. `../fabric/build.gradle`: `loom { splitEnvironmentSourceSets() }`; feed `commonJava` → `sourceSets.main`,
   `commonClientJava` → `sourceSets.client`. Split `fabric.mod.json` entrypoints into `main` / `client`.
4. Move the ~90 GUI/MIDI/screen files (everything under `client/`) to `common/src/client/java/`.
5. `../forge/build.gradle` consumes both configurations into its single source set — 1.20.1 Forge has no
   split, and needs none; Fabric is where the rule is enforced.

**Gate: `./gradlew :fabric:build` green. That is the proof that no server-path class references client code —
a property Forge and future NeoForge modules then inherit for free.**

## Phase 2 — Build the platform layer *(2 days — the core of the work)*

Create `common/.../platform/` with interfaces only, each loaded through `Services`. One PR-sized commit per
seam, in this order (dependency-ordered — earlier ones unblock later ones):

| # | Seam | Interface | Forge backend | Fabric backend |
|---|---|---|---|---|
| 1 | Platform basics | `IPlatformHelper` — `isClient`, `isDev`, `isModLoaded`, `configDir` | `FMLEnvironment`, `ModList` | `FabricLoader` |
| 2 | **Registries** | `IRegistryHelper` → `RegistrationProvider<T>` returning `Supplier<T>` | `DeferredRegister` + `RegistryObject` | `Registry.register`, wrapped in a `Supplier` |
| 3 | Config | `IConfigHelper.register(type, spec)` | `ModLoadingContext.registerConfig` | `ForgeConfigRegistry` |
| 4 | Networking | `INetworkHelper` — `register(class, dir)`, `sendToServer`, `sendToClient` | `SimpleChannel` + `PacketDistributor` | `Server/ClientPlayNetworking` |
| 5 | Entity data | `IEntityDataHelper` — `isOpen/setOpen/getHand/isItem` | Capability (`InstrumentOpenProvider`) | `EntityNBTInjector` mixin + `IEntityModData` |
| 6 | Creative tabs | `addToTab(priority, key, item, appearsBefore)` — **Fabric's API, verbatim** | `BuildCreativeModeTabContentsEvent` | `ItemGroupEvents.modifyEntriesEvent` |
| 7 | Game events | `ClientEvents`/`ServerEvents` bodies in common; loaders only *bridge* | `@SubscribeEvent` bridge class | `ServerTickEvents` etc. bridge class |
| 8 | Keybinds | `IClientHelper.registerKey(KeyMapping)` | `RegisterKeyMappingsEvent` (+ conflict context) | `KeyBindingHelper` |
| 9 | Reload listener | `IClientHelper.registerReloadListener(...)` | `RegisterClientReloadListenersEvent` | `ResourceManagerHelper` |
| 10 | Model predicates | `IClientHelper.registerModelPredicate(...)` | `ModItemPredicates` | `ItemRendererMixin` |
| 11 | Extra models | `IClientHelper.registerExtraModel(...)` | `ModelEvent` | `ModelBakeryMixin` |
| 12 | Item arm pose | `IItemPoseHelper` / common `ItemPoseModifier` | `IClientItemExtensions` | `InstrumentAnimMixin` |
| 13 | Dist execution | `Services.PLATFORM.runOnClient(Supplier<Runnable>)` | `DistExecutor` | `EnvType` check |
| 14 | Config screen | *loader-only, no interface* | `ConfigScreenHandler` | ModMenu `ModMenuApi` |
| 15 | Perspective model swap | `IModelHelper.registerPerspectiveOverride(item, perspectives, model)` | `ModelEvent` + `BakedModel#applyTransform` | `ItemRendererMixin` |

Registries (#2) is the biggest mechanical edit — it forces `.get()` on every use site across `GIItems`,
`ModBlocks`, `ModBlockEntities`, `GISounds`, `ModCriteria`. **Do it as one deliberate pass**, not drip-fed.

**Gate: `common` compiles clean. Both loader modules compile with all `*Impl` + `META-INF/services` wired.**

## Phase 3 — Reconcile the real divergences *(1 day)*

These are genuine behavioural differences, not API differences. Each needs a decision, not a mechanical edit.

1. **`InstrumentPlayedEvent` (227 diff-lines).** Adopt Fabric's `ModEvent`/`EventArgs` model into common.
   Same for `HeldNoteSoundPlayedEvent`, `NoteSoundPlayedEvent`, `MidiEvent`,
   `InstrumentOpenStateChangedEvent`. **This is a breaking change for Forge-side addons** — coordinate with
   the `evenmoreinstruments` author. (No major version bump - see Decisions.)
2. **`GICreativeModeTabs`.** Port Fabric's priority API to common unchanged. Its javadoc encodes a cross-mod
   contract ("0 is designated to the GI mod, 1 to EMI"). Forge gains a feature it never had. Do not simplify.
3. **`NoteRing.java` — resolved: Fabric bug, Forge is correct.** `isForeign` is read by
   `NoteRing.playAnim()` and by `HeldNoteRing.playAnim()` (4-way alpha branch), but Fabric's constructor never
   assigns it, so it is permanently `false` — foreign (other players') note rings render at the local-player
   alpha on Fabric. Not a loader difference; nothing to isolate. **Take Forge's line into common** and note the
   Fabric-side visual fix in the changelog.
4. **`ServerUtil.java`** is Forge-only; Fabric split the logic into `InstrumentEntityData` + inline code.
   Merge into one common util.
5. **Nightwind Horn models — resolved: unify, resources stay 100% common.** Diagnosis confirmed: Forge's
   `nightwind_horn.json` uses `"loader":"genshinstrument:separate_transforms"` to swap in the flat
   `nightwind_horn_item` model for `gui`/`ground`/`fixed` perspectives. That `loader` key is a Forge-only JSON
   extension with no vanilla equivalent, so Fabric hand-rolled `ModelBakeryMixin` + `ItemRendererMixin`
   instead — and, notably, Fabric's JSON has **no perspective swap at all**, so the horn currently renders as
   the full 3D model in inventory/item-frames there. That's a second live Fabric regression.

   Fix: **common ships Fabric's plain vanilla JSON** (parent + `instrument_open` override — no `loader` key),
   and the perspective swap becomes seam #15, `IModelHelper.registerPerspectiveOverride(item, perspectives,
   modelLocation)`. Forge backs it with `BakedModel#applyTransform` via `ModelEvent` (no mixin needed —
   keeps Forge's zero-mixin property); Fabric backs it with the existing `ItemRendererMixin`. The 3 divergent
   JSONs collapse to one, `nightwind_horn_item` becomes a plain extra model registered through seam #11, and
   `processResources` needs no per-loader overrides anywhere in the project.
6. Fold Fabric-only hook events (`ModifyItemRendersModelEvent`, `PosePlayerArmEvent`,
   `RegisterAdditionalModelsEvent`, `ModModels`) into common with a Forge backend.

## Phase 3.5 — Triage the old repos' GitHub issues

The donor repos are archived, but their issue trackers still hold known bugs. Before Phase 4, go
through the open (and recently closed) issues of `Genshin-Instruments`, `Genshin-Instruments-Fabric`
and `Genshin-Instruments-NeoForge`, and for each one decide: already fixed by the port, fix here, or
out of scope. Check later-version branches for fixes that were never backported to 1.20.1 (the
remote-player open-state sync was one).

Open bug reports as of 2026-11-28:

- `Genshin-Instruments#30` — crash when opening MIDI settings after disconnecting the selected device (1.20.1).
- `Genshin-Instruments#26` — repeated acknowledgement at game restart.
- `Genshin-Instruments-Fabric#6` — client crash when the instrument is removed while its settings screen is open.

Also skim `Genshin-Instruments#21` (public TODO list) for bug items.

### Triage (2026-11-29)

Fixed here:

- **`Genshin-Instruments#30`** - `MidiController.getInfoFromIndex` returns null for an index with no device,
  and `MidiOptionsScreen` shows "None" when the saved device is gone instead of crashing.
- **`Genshin-Instruments#26`** - the consent screen saved the config value without writing the file
  (diagnosed by the Forge Config API Port author in the thread). It now calls `CONFIGS.save()`.
- **`Genshin-Instruments-Fabric#6`** - crash log expired, so fixed by reading the code: an abrupt close with
  the options screen open called `optionsScreen.onClose()`, which reopens and re-initializes the
  instrument screen for an instrument that is gone, before closing it. `InstrumentScreen.onClose` now
  saves the options and closes directly. **Verify in-game.**
- From `#21`: unbalanced `RenderSystem.enableBlend()` in `GridInstrumentScreen.renderInstrument` and
  `NoteButtonRenderer` now paired with `disableBlend()` (the staff/clef item was already done here);
  item tag translations (`tag.item.genshinstrument.*`) added for the Fabric tag-conventions warning.

Already fixed by the port: `#21`'s open-state sync items (see "Open-state sync on start tracking"),
and making `notifyOpenStateToPlayer` public (superseded by the start-tracking push).

Out of scope for the port (features, assets or in-game checks): MIDI pedal-then-key release bug,
Nightwind Horn model Z-fighting, consent screen under Linux scaling (`annoyingY`), transposition hint,
separate instrument volume slider, pedal-sustained held instruments, the label "fixed" toggle.

## Phase 4 — Verify *(1 day)*

1. Both `runClient` + both `runServer` launch.
2. Play each of the 5 instruments end-to-end; MIDI in; held notes; note rings.
3. Config screen opens on both (ModMenu / Forge config UI) - now through Architectury.
4. Keybinds register and conflict-check correctly.
5. **Save-compat matrix — the highest-risk item.** Instrument-open state moved storage mechanism. Load a
   world saved by the *old Forge jar* and by the *old Fabric jar*, on both new loaders. Check NBT keys in
   `mixin/util/MixinConstants.java` against the old capability serialization.
6. Nightwind Horn renders correctly in first-person, third-person, and in the GUI on both loaders.
7. Creative tab ordering matches the old Fabric build.

## Phase 5 — Cut over

1. ~~Add the `serverJar` task~~ **Done.** `serverJar` in `buildSrc/.../multiloader-loader.gradle` copies the
   shipped jar (`remapJar` on Fabric, `reobfJar` on Forge) minus `assets/**`, manifest first; `assemble`
   builds it. 7.1 MB → 440 KB on both loaders; entries otherwise identical. **Still to verify in-game:** a
   `-server` jar boots a dedicated server on both loaders and a client can join it.
2. ~~Archive the two source repos~~ Already archived. Left as they are - no README pointer, so the archive
   date stays (maintainer decision).
3. Publish **without** a major version bump (maintainer decision - see Decisions).
4. Changelog must call out: Forge event API change, `ukelele`→`ukulele`, Forge gaining the tab priority API,
   the two Fabric visual fixes (`NoteRing.isForeign`, Nightwind Horn GUI model), and the new server jars.
5. On CurseForge, attach the `-server` jars via the server-pack designation; on Modrinth, flag their
   environment as server-only.

---

## Known traps

- `expandProps` in `multiloader-common.gradle` must list every `../gradle.properties` key you add.
- `common` is consumed by **source inclusion**, not jar-in-jar — it compiles *twice* against two remapped MC
  artifacts. A loader import in common breaks the *other* loader's build, sometimes confusingly.
- Access transformers, if ever added, go at `common/src/main/resources/META-INF/accesstransformer.cfg` so both
  `common` and `forge` pick them up. `validateAccessTransformers = true` is already set.
- Fabric keeps a hard dep on Forge Config API Port. Already true today; no regression.
- Fabric's 4 mixins stay entirely in `../fabric`. Common must never reference them except via
  `IEntityDataHelper`.

**Estimated total: ~6.5 working days.**

---

# Execution log — gaps, deviations, open items

Written while executing the plan. Everything above is the original spec; this section records
where reality diverged from it. Carry this forward to the other branches.

## Gaps in the plan itself

- **Nobody writes the entrypoints.** The plan references entrypoints three times (design principle 1;
  Phase 1.5 "split `fabric.mod.json` entrypoints"; the server-jar reasoning) but **no phase creates
  them**. Phase 1.5 *edits* them, assuming they exist. Phase 2's gate is compile-only, so they are not
  needed to pass it; Phase 4's launch gate is the first hard requirement.
  **Resolution: write both entrypoints as the closing commit of Phase 2**, after the seams they must
  invoke exist. Two things depend on it: `ForgeRegistryHelper.attachAll()` has no other legal caller,
  and `fabric.mod.json` + the mixin configs still name the deleted template classes.

- **Phase 1.5's gate cannot be met in plan order.** Its gate is `:fabric:build` green, but Phase 1 ends
  red by design and Phase 2 is what clears it. Doing 1.5 first means ~82 file moves plus Loom
  `splitEnvironmentSourceSets` wiring with no compiler to check any of it.
  **Resolution: Phase 2 first, then 1.5.** Cost is relocating the ~15 seam interfaces into
  `src/client` afterwards, which is mechanical. The plan's stated reason for 1.5-first (interfaces
  land on the correct side) is worth much less than having a working verifier.

- **"The error list *is* the Phase 2 checklist" is not true.** Seam #2 (registries) produces **zero**
  compile errors: Fabric registers through vanilla `Registry.register`, which compiles fine in common
  but is wrong on Forge, where registries are frozen outside `DeferredRegister`. The largest seam is
  invisible to the compiler and fails only at runtime, on Forge only. Treat the error list as a lower
  bound.

- **Two access transformers are required and unscheduled.** `CriteriaTriggers.register` and
  `CreativeModeTabs.TOOLS_AND_UTILITIES` are private; the donor compiled only because Fabric API
  widens them. See `common/src/main/resources/META-INF/accesstransformer.cfg`.

- **`.gitattributes` corrupts the sound assets.** The template's catch-all `* text eol=lf` does not
  list `.ogg`, so git line-ending-normalises all 193 sound files. Fixed here; **the same trap exists
  on every branch and in the EMI repo.**

## Deviations from the spec (deliberate)

- **`Services` resolves lazily**, via accessors (`Services.registry()`) rather than the plan's public
  fields. Required for correctness, not tidiness: after Phase 1.5, Fabric's client-only implementations
  and their `META-INF/services` entries live in the client source set, so a dedicated server has no
  provider and eager static init would throw for services it would never call.
- **Seam #5 is narrower than specified.** The plan put `isOpen/setOpen/getHand/isItem` on
  `IEntityDataHelper`; those are pure NBT logic and would have been duplicated into both loaders,
  violating design principle 1. The interface is just `getModTag(entity)`.
- **Seam #2 is smaller than feared.** `ModBlocks`/`ModBlockEntities` are entirely commented out, and
  `ModCriteria` uses a static map rather than a `Registry`, so it is not part of this seam. Only
  `GIItems` and the sound registrars were affected, with 2 external use sites.
- **`IModPacket.handle` lost its `PacketSender` parameter** — present in all six signatures, used by
  none. Breaking for addons implementing `IModPacket`.
- **Packet registration is side-agnostic.** `GIPacketHandler.register()` registers everything on both
  sides, matching what the Forge donor already did. Forge's `registerMessage` also supplies the
  *encoder*, so a side must register a packet even just to send it. The resulting per-side registration
  set is identical to the Fabric donor's.
- **Commit discipline**: broken intermediate commits are accepted through Phase 2, since common cannot
  compile until the last seam lands. Maintainer decision.

## Forge is the higher-risk side — audit it accordingly

Fabric's platform calls are **imperative** (`Registry.register`, `registerGlobalReceiver`): wrong usage
throws at the call. Every Forge equivalent is **deferred** — queue now, hope the right event fires —
and four of the five fail **silently**:

| Seam | Forge mechanism | Failure mode if ordering is wrong |
|---|---|---|
| #2 registries | `DeferredRegister` (attached at creation) | silent — empty registry |
| #4 networking | `registerMessage` index | silent — misdecoded packet |
| #5 entity data | `AttachCapabilitiesEvent` | silent — empty tag |
| #8 keybinds | `RegisterKeyMappingsEvent` | logged as error |
| #9 reload | `RegisterClientReloadListenersEvent` | logged as error |

**Diff every Forge `*Impl` against the Forge donor line by line.** That is how the one regression found
so far was caught: seam #4 initially dropped the `Optional<NetworkDirection>` argument the donor passed
to `registerMessage`, which is what makes Forge reject a packet arriving from the wrong side. Without
it a spoofed S2C packet would be handled server-side with a null player. Fixed in `589a13a`. Seams #2,
#5, #8 and #9 have donor counterparts that have **not** been compared this closely yet.

Done: `ForgeRegistryHelper` now attaches each provider to the active mod's bus when it is created
(throwing if no mod is loading), and `verifyAll` throws at `FMLCommonSetupEvent` if any entry it
handed out is still unfilled. `attachAll` is gone.
**Since replaced:** registries, networking and keybind/reload registration now go through
Architectury (see "Architectury migration"). `ForgeRegistryHelper`, `verifyAll` and its assertion
are gone; the failures it guarded are loud elsewhere now.

## Phase 2 complete - what the first launches showed

Both loaders now build and reach the main menu. Seams #6, #7 and #10 landed, the entrypoints were
written, and the loader modules compiled for the first time. Findings from that:

- **`@Environment` does not compile on Forge.** The plan's reasoning - class retention makes it
  harmless - holds at *runtime* but misses compile time: Forge recompiles common's **sources** under
  source inclusion, against a classpath with no fabric-loader. This is the plan's own "loader import
  in common breaks the other loader" trap, triggered by its own instruction to keep the annotations.
  Fixed with `compileOnly fabric-loader` on the forge module. **Every future loader module needs
  this line.**

- **Forge's client registration events fire BEFORE its setup events.** `ClientModLoader.begin`
  registers a resource-reload listener, and the setup events run off that first reload - whereas
  `RegisterKeyMappingsEvent` and `RegisterClientReloadListenersEvent` are posted from inside
  `Minecraft`'s constructor, earlier. So anything queued from `FMLClientSetupEvent` is already too
  late. Common's client init therefore runs from **mod construction**. The previous Forge build used
  client setup, so copying it would have silently dropped every keybind and the theme reload
  listener. This is the second ordering bug of exactly this shape.

- **Seam #7 was far smaller than Phase 3.1 assumed.** `ModEvent`, `EventArgs` and `Cancelable` were
  already plain common interfaces owing nothing to either loader; only Fabric API's
  `Event`/`EventFactory` plumbing underneath had to be replaced. There is **no platform seam and no
  service** for the event model - it is common by construction. Only the *game* lifecycle events
  needed loader bridges.

- **Seam #10 needed no seam either.** `ItemProperties` is vanilla and identical on both loaders. The
  only obstacle was that its `registerGeneric` has two overloads, and a method reference resolves to
  the **private** one; the public overload is a Forge addition, so steering to it would break Fabric.
  Widened by AT instead - a third entry.

- **Three build-config bugs in the template**, all latent until now: the forge module checked for the
  AT in common but passed a path relative to itself; `validateAccessTransformers` fails on *Forge's
  own* stale entry once you supply any AT; and a declared-but-empty mixin config makes `reobfJar`
  demand a refmap that is never generated. Forge is deliberately mixin-free, so its mixin wiring was
  removed outright.

**Still unverified.** Reaching the main menu exercises construction, registration ordering and the
reload listener, but *not* whether items actually landed in the registry - an empty registry and a
correct one look identical there. Phase 4's in-game checks remain the real gate.

## Seams #11-#15 - loader backends

- **#11 extra models + #15 perspective swap - moved out of common entirely.** The first pass
  bridged `RegisterAdditionalModelsEvent`/`ModifyItemRendersModelEvent` into Forge (a model
  wrapper firing from `applyTransform`). That was a general-purpose public API with exactly one
  user - GI's own Nightwind Horn GUI model; EMI uses neither. So both events and `ModModels`
  were deleted, and each loader uses its native mechanism:
  - **Forge: zero code.** `nightwind_horn.json` uses Forge's built-in
    `forge:separate_transforms` (the old Forge build registered a redundant copy under
    `genshinstrument:`).
  - **Fabric:** `ModifyItemRendersModelEvent` moved into the fabric module, still fired by
    `ItemRendererMixin` (every mixin only fires an event); `NightwindHornModels` listens and
    swaps in the flat model for GUI/ground/fixed. The flat model is loaded via Fabric API's
    `ModelLoadingPlugin`, replacing `ModelBakeryMixin`.
  - **Resources stay 100% common:** one `nightwind_horn.json` carries both forms. Vanilla's model
    deserializer ignores unknown keys, so Fabric reads `parent` + `overrides`, and Forge reads
    `loader` + `base` + `perspectives` (+ `overrides`). Verified in-game on both loaders.
  - On 1.21.4+, vanilla item model definitions can `select` on `display_context` - replace all of
    this with plain data there.
- **#12 arm pose** - `ForgeArmPoseBridge` swaps both arm poses for a custom `ArmPose` at
  `RenderPlayerEvent.Pre`; its transformer fires `PosePlayerArmEvent`, and if nothing cancels,
  restores the original pose and calls vanilla `poseLeftArm`/`poseRightArm` (two more AT
  entries). Two hook poses, one- and two-handed, so `setupAnim`'s arm ordering - which decides
  whose Nightwind Horn pose wins - matches Fabric. **Narrower than Fabric**: only swaps while an
  instrument is open. Kept as an event because `ItemPoseModifier` is real addon API.
- **#13 dist execution** - no seam needed. Common never branches on side; the only
  `DistExecutor` calls live inside the forge module.
- **#14 config screen** - `ForgeClientInit` registers `ConfigScreenFactory` at mod construction,
  alongside common's client init.

**Verified in-game on both loaders:** horn model swap, third-person arm poses.
**Not yet verified:** Forge config button.

## Decisions

- **No major version bump.** The API removals here (`IModPacket.handle`'s `PacketSender`, the
  two model events) ship without one - maintainer decision.
- **The multiloader release is 5.2** (5.0 and 5.1 already exist): only the second number goes up. GI's major
  version follows the Genshin Impact version its instruments come from, not API changes.
- **`PROTOCOL_VERSION` = `"6.0"`**, now `GIPacketHandler.PROTOCOL_VERSION` in common. Fresh
  number to mark the multiloader move; old Forge was `"5.1"`, so old and new refuse each other
  by design. Independent of the mod version; bump by hand when the wire format changes.

## Forward-port rule: `genshinstrument_` prefixes become namespaces

Where an API takes a bare, un-namespaced name, the mod fakes a namespace with a
`genshinstrument_` prefix. **On any future version where that API accepts a namespaced id,
drop the prefix and use the real namespace (`GInstrumentMod.MODID`) instead.**

Current sites:

- `ForgeArmPoseBridge` - `ArmPose.create("genshinstrument_pose_hook...", ...)`. Forge's
  extensible-enum names are plain strings on 1.20.1. NeoForge's enum extensions are
  namespaced, so the `neoforge/` module should register them under the mod id.
  **Done on 1.21.1:** `GENSHINSTRUMENT_POSE_HOOK` / `_TWO_HANDED` in `enumextensions.json`.
- `InstrumentPlayedTrigger.ID` - `new ResourceLocation("genshinstrument_instrument_played")`,
  i.e. `minecraft:genshinstrument_instrument_played`. This one already *could* be namespaced;
  it is a donor-era leftover. **Changing it is a data break:** the 7 advancement JSONs under
  `data/genshinstrument/advancements/genshin_instruments/` name the trigger by that id, and so
  may addon or datapack advancements. Move it together with those files, on a major version.
  **Done on 1.21.1:** `genshinstrument:instrument_played`, the id both 1.21.1 donors already used,
  so 1.21.1 data packs written for the donors keep working.

## Phase 1.5 complete - client source sets

`common/src/client` and Fabric's `src/client` exist; `:fabric:build` and `:forge:build` are green,
so no server-side class references client code.

- **Wiring.** common exposes `commonClientJava`; `multiloader-loader.gradle` resolves it and adds it
  to javadoc and the sources jar only. Each loader compiles it where it fits: Forge in `compileJava`,
  Fabric in `compileClientJava` (`splitEnvironmentSourceSets`). Loom gives the client mixins their
  own refmap and writes it into their config - no manual change.
- **The plan undercounted the work.** It said to move ~90 files. The donors leaned on
  `@Environment` *methods* inside server-side classes, which a source split cannot express - a
  class lives on one side. That forced the decisions below.
- **`ClientBridge`** (main) / `ClientBridgeImpl` (client, installed by `ClientInitiator`). Methods
  whose *signature* is server-safe but whose *body* needs the client keep their place in the API and
  forward to it: `NoteSound` playback and `getByPreference`, `HeldNoteSound.startPlaying`/
  `playFromServer`, the `OpenInstrumentPacket`/`NotifyInstrumentOpenPacket` handlers,
  `InitiatorID.getEither`, and `LabelUtil.formatNoteName`'s config read. `ClientDistExec` is
  deleted - the bridge replaces it.
- **API breaks** - signatures that named a client type:
  - `ItemPoseModifier` and `PosePlayerArmEvent` are client-only, so items and blocks can no longer
    implement them. `InstrumentItem`/`WindInstrumentItem`/`NightwindHornItem`/
    `AbstractInstrumentBlock.onPosePlayerArm` are gone; poses are registered per class through
    `InstrumentArmPoses.register`, and subclasses inherit by class hierarchy.
  - `C2SNotePacket`/`C2SNoteSoundPacket`/`C2SHeldNoteSoundPacket` lost their `NoteButton`
    constructors - use `NoteButton.getSoundMetadata(pitch)`.
  - The button identifiers take values instead of buttons, and
    `NoteButtonIdentifier.matches(NoteButton)` is gone. **That one fails silently**: a call with a
    `NoteButton` now resolves to `matches(Object)` and returns `false`. Both internal call sites
    were fixed; addons must call `matches(button.getIdentifier())`.
  - `GloriousDrumButtonType.getKeys()` is gone (now inline in `GloriousDrumNoteButton`).
- **`GloriousDrumButtonType` stays in main under its `client.` package** - the server decodes it
  in `GloriousDrumNoteIdentifier`. Kept the FQN rather than move addon imports.
- **Constants moved to main**, client names kept as aliases: `LabelUtil.TRANSLATABLE_PATH`
  (`INoteLabel`'s), `NoteSoundRegistrar.DEF_ROWS/DEF_COLUMNS` (`GridInstrumentScreen`'s).
- **`Services.client()` became `ClientServices.client()`** in the client source set.
- **Fabric networking:** `FabricNetworkHelper` queues S2C packets, and the client entrypoint
  installs `FabricClientNetworking` as its client half.

**Not yet verified:** a dedicated server launch on either loader, and a client launch after the move.

## Architectury migration

**Decision (Stav):** Architectury API is a hard dependency on 1.20.1, used instead of GI's own
infrastructure wherever it has an equivalent. Rationale: less code to maintain, a documented API addon
developers already know, maintained by a large user base. Addon API breaks are accepted without
compat shims; Architectury types in GI's public API are fine. The **build is unchanged** - no
Architectury Loom.

### Wiring (Architectury API 9.2.14, the latest 1.20.1 release)

- Repo `https://maven.architectury.dev/` (exclusive to `dev.architectury`), version in
  `gradle.properties` as `architectury_version`, added to `expandProps`.
- **common**: `modCompileOnly "dev.architectury:architectury-forge"`. Architectury publishes its common
  jar in **intermediary** names only, which ModDevGradle cannot consume; its Forge jar is SRG, which
  moddev's remapping configurations turn into Mojang names. The `dev.architectury` API classes are the
  same in both jars. Fabric is still the oracle: a Forge-only Architectury class used from common
  breaks `:fabric:compileJava`.
- **forge**: `modImplementation "dev.architectury:architectury-forge"` (remapped for dev runs,
  reobf'd jar references it in SRG). mods.toml: mandatory, `[9.2.14,)`, ordering `AFTER`.
- **fabric**: `modApi "dev.architectury:architectury-fabric"`. fabric.mod.json: `>=9.2.14`.
- Forge **gains a runtime dependency** (it had none). Forge stays mixin-free in our own code;
  Architectury brings its own mixins.

### Seam by seam

| # | Seam | Now |
|---|---|---|
| 1 | Platform basics | **Replaced** - `IPlatformHelper` deleted; its only caller was Fabric networking. Use `Platform`. |
| 2 | Registries | **Replaced** - `DeferredRegister` / `RegistrySupplier`. Forge entrypoint calls `EventBuses.registerModEventBus` before `init()`. `RegistrationProvider`, `IRegistryHelper`, both `*RegistryHelper`s and `verifyAll` deleted. |
| 3 | Config | Kept - Architectury has no config API. Forge Config API Port as before. |
| 4 | Networking | **Replaced** - `NetworkManager.registerReceiver/sendToServer/sendToPlayer`. See below. |
| 5 | Entity data | Kept - no Architectury equivalent. Capability (Forge) / mixin (Fabric) unchanged. |
| 6 | Creative tabs | **Replaced underneath** - `CreativeTabRegistry.create` / `modify(defer(key), ...)`. GI's priority API (`GICreativeModeTabs`) stays on top: Architectury has no ordering. |
| 7 | Game events | **Replaced** - `ServerEvents.register()` / `ClientEvents.register()` subscribe to Architectury's `TickEvent`, `PlayerEvent`, `ClientTickEvent`, `ClientLifecycleEvent`, `ClientPlayerEvent`, `LifecycleEvent` in common. All four bridge classes deleted. |
| 8 | Keybinds | **Replaced** - `KeyMappingRegistry`. The Forge instrument-screen conflict context is not expressible in Architectury, so `ForgeClientInit` sets it on the two transpose keys after common's client init. |
| 9 | Reload listener | **Replaced** - `ReloadListenerRegistry`. The listener still names itself `genshinstrument:instrument_theme_loaders`. |
| 10 | Model predicates | **Replaced** - `ItemPropertiesRegistry.registerGeneric`; the `registerGeneric` AT entry is gone. |
| 11/15 | Horn model swap | Kept - Forge `forge:separate_transforms`; Fabric `ModifyItemRendersModelEvent` (now an Architectury event) + `ModelLoadingPlugin`. |
| 12 | Arm pose | Kept - `ForgeArmPoseBridge` / `InstrumentAnimMixin` unchanged, firing the Architectury-shaped `PosePlayerArmEvent`. |
| 14 | Config screen | **Replaced** - `Platform.getMod(MODID).registerConfigurationScreen` in `ClientInitiator`. Architectury hands it to Forge's `ConfigScreenFactory` and to ModMenu (its own `modmenu` entrypoint). `ModMenuImpl` deleted; ModMenu is a dev-run-only dependency. |

`Services` now holds only `config()` and `entityData()`; the other five interfaces and their
`META-INF/services` entries are deleted. GI's own event infrastructure (`event/impl`: `Event`,
`EventFactory`, `ModEvent`, `EventArgs`, `Cancelable`) is deleted.

### Behavior notes

- **Networking direction check kept.** Architectury keeps C2S and S2C receivers in separate maps (Forge)
  or separate Fabric channels, so a packet from the wrong side finds no receiver and is dropped.
  S2C receivers are registered on a physical client only.
- **Forge protocol handshake kept.** Architectury's Forge networking uses its own channel with no version
  negotiation. `GenshinInstrumentForge` registers an empty `genshinstrument:main` `SimpleChannel` carrying
  `PROTOCOL_VERSION`, so mismatched versions (and old 5.x clients) are still refused at login.
- **Event cancellation** is `EventResult.interruptFalse()`, which also stops later listeners (as
  `cancel()` did). Sound-specific events then skip `InstrumentPlayedEvent`, as before. Fire through
  `NoteSoundPlayedEvent.fire` / `HeldNoteSoundPlayedEvent.fire`, not `EVENT.invoker()`, to keep that
  cascade.
- **Held-note release on leaving a world**: now `SERVER_LEVEL_UNLOAD` + `CLIENT_PLAYER_QUIT` on both
  loaders. Fabric gains the release on leaving a remote server; Forge loses the release on dimension
  change (old `LevelEvent.Unload` also covered client levels).
- **Forge reload listener order changed.** Architectury registers client reload listeners directly on the
  resource manager at mod construction, i.e. *before* vanilla's listeners, where Forge's event put it
  after them. The theme loader reads only its own JSON, so this should not matter.
- **Registry failures stay loud.** A `DeferredRegister` on Forge throws when its mod's bus was never
  registered with `EventBuses`; registering after `RegisterEvent` throws from Forge. Hence no `verifyAll`.
- Architectury's `Event` and its Forge registries are not thread-safe, unlike GI's old `Event`. Addons
  registering listeners during parallel Forge mod construction are the theoretical risk; Architectury
  mods live with the same.
- `CreativeTabRegistry.modify`/`defer` are `@ApiStatus.Experimental` in Architectury 9.

### Addon API breaks (changelog)

- `com.cstav.genshinstrument.event.impl` removed (`Event`, `EventFactory`, `ModEvent`, `EventArgs`,
  `Cancelable`). Events are `dev.architectury.event.Event`s.
- Listener methods renamed and reshaped: `InstrumentPlayedEvent.onInstrumentPlayed`,
  `NoteSoundPlayedEvent.onNoteSoundPlayed`, `HeldNoteSoundPlayedEvent.onHeldNoteSoundPlayed`,
  `PosePlayerArmEvent.onPosePlayerArm` return `EventResult` (`interruptFalse()` = cancel);
  `MidiEvent.onMidi` and `InstrumentOpenStateChangedEvent.onOpenStateChanged` return void.
- `InstrumentPlayedEvent` lost its type parameter; listeners get `InstrumentPlayedEventArgs<?>`.
  `InstrumentPlayedEvent.handleInsEvent` removed; `NoteSoundPlayedEvent.fire` /
  `HeldNoteSoundPlayedEvent.fire` / `InstrumentPlayedEvent.fireAfter` added.
- Event args classes no longer extend `EventArgs`: no `cancel()`, `setCanceled`, `isCanceled`,
  `isCancelable`.
- `ItemPoseModifier.onPosePlayerArm`, `AbstractInstrumentBlock.onPosePlayerArm` and the
  `ModArmPose.poseFor*` helpers return `EventResult` instead of calling `args.cancel()`.
- `Services.platform()`, `registry()`, `network()`, `client()`, `creativeTab()` removed, with
  `IPlatformHelper`, `IRegistryHelper`, `RegistrationProvider`, `INetworkHelper`, `IClientHelper`
  (incl. `registerInstrumentKey`), `ICreativeTabHelper`. Use Architectury's equivalents; on Forge,
  set a key's conflict context yourself.
- `networking.PacketDirection` removed.
- **Forge addons registering note sounds** in their own namespace must call
  `EventBuses.registerModEventBus(modId, bus)` in their constructor first (and the namespace must
  equal that mod id), or Architectury throws.
- Architectury API is a new required dependency on both loaders.
- `InitiatorID.type` is an `InitiatorID.Type` enum (`ENTITY`, `BLOCK`, `OTHER`), not a free-form string.
  The wire format is unchanged (`entity` / `block` / `other`; `block` is EMI's looper's); unknown types
  are rejected. Non-entity initiators play at the sound's position.
- `IModPacket.id()` and `IModPacket.id(Class)` removed: channel ids belong to a `ModPacketHandler`, as
  `<namespace>:<simple class name, lowercased>`. Addons create one with their mod ID and their packet
  lists instead of sending through `GIPacketHandler`, which now only takes GI's own packets (others
  throw). GI's own ids are unchanged on the wire.
- Legacy instrument styler format removed: `get/setNoteTheme`, `get/setPressedNoteTheme`,
  `get/setLabelTheme`, `get/setNoteRingTheme`, `getColorTheme`, `getTheme(T, T)`. **Resource-pack
  break:** packs still on the old keys (`note_theme`, `label_theme`, ...) fall back to default
  colors, with a warning in the log.
- Added for addons: `GICreativeModeTabs.INSTRUMENTS_TAB` is public (to order a tab after GI's); on
  Forge, `InstrumentKeyConflictContext.INSTANCE` is the conflict context of GI's instrument-screen keys,
  for addon keys to share.
- The published `common` artifact includes the client classes, so addons' common client code compiles
  against it. GI's modules no longer declare the bare `com.cstav:<project name>` capability, which
  collided with consumer projects named `common`/`forge`/`fabric` in group `com.cstav`.
- Registrar params are keyed by `RegistrarParam`, not `String`: `ChainableNoteSoundRegistrar.paramsMap`,
  `getBool` and `NoteSoundRegistrar.createNote(..., Map)`. GI's keys are `NoteSoundRegistrar.Param`;
  addon registrars define their own enum implementing `RegistrarParam`.

**Merged after Phase 1.5.** The migration was written on the pre-Phase-1.5 tree and rebased onto
it, which superseded two Phase 1.5 pieces: `ClientServices` is gone (its only service,
`IClientHelper`, was replaced by Architectury), and so is Fabric's `FabricNetworkHelper` /
`FabricClientNetworking` split (Architectury's `NetworkManager` registers S2C receivers on physical
clients itself). Phase 1.5's arm-pose registry stays: `ItemPoseModifier` lives in the client source
set and now returns `EventResult`. The server-side bodies of `NoteSound`/`HeldNoteSound` playback
stay in `ClientBridgeImpl`, carrying the migration's event and null-safety changes.

## Open-state sync on start tracking

Other players' instrument-open state is pushed to a client **when it starts tracking them**
(`StartTrackingEntityEvent` → `ServerEvents.onStartTracking`), sent only when open, because the new
client entity always starts closed. This covers world join, dimension change and walking back into
range. The previous sync ran on the joining player's `EntityEvent.ADD`: it missed the other
direction and re-entering range, and could reach the client before the entities it described.

`StartTrackingEntityEvent` fires after the tracker was sent the spawn packet. Forge fires it from
`PlayerEvent.StartTracking` (already after); Fabric from `StartTrackingMixin` at the tail of
`ServerEntity.addPairing`, because Fabric API's `START_TRACKING` fires *before* the spawn packet.
`NotifyInstrumentOpenPacket` now ignores players the client does not have, since open/close
broadcasts reach the whole level.

**Forward-port:** old Forge 1.20.4+ fixed the same bug client-side in `d2a06cd9`
(`ReqInstrumentOpenStatePacket`, a request on `EntityJoinLevelEvent`). Port the start-tracking
push instead of that request packet; NeoForge has `PlayerEvent.StartTracking` too.

## Open questions

- **Save-compat: the hand NBT key differs between donors** — Forge wrote `"InOffhand"`, Fabric (now
  common) writes `"IsOffhand"`. The NBT root matches on both. Probably harmless, because old Forge's
  `ModCapabilities` called `setClosed(player)` on every capability attach, so instrument-open state was
  deliberately reset on load and the stale hand was likely never read. **Verify before writing any
  migration shim** — if confirmed, Phase 4 needs a changelog note, not code.

## Seams #2, #5, #8, #9 - Forge donor audit

- **#2 registries** - Fixed: `NoteSoundRegistrar` registered every sound under `genshinstrument:`,
  addon sounds included. Both donors kept the sound's own namespace. It now keeps one provider per
  namespace. Providers attach to the active mod's bus on creation, because addons create them
  after GI's constructor and mods construct in parallel. `verifyAll` asserts at common setup.
- **#5 entity data** - Same attachment id, same NBT root and keys, apart from the known
  `InOffhand`/`IsOffhand`. Fixed: removed a `PlayerEvent.Clone` copy that neither donor had, so a
  respawned player starts empty as before. The donor's `setClosed` on attach was a **no-op**: during
  `AttachCapabilitiesEvent`, `getCapability` returns empty, and NBT is loaded only afterwards. The
  open state was actually cleared by closing on logout, and common still does that.
- **#8 keybinds** - Fixed: the transpose keys had lost the donor's conflict context (active only in
  an `InstrumentScreen`, conflicting only with itself). Restored through
  `IClientHelper.registerInstrumentKey`, which is plain `registerKey` on Fabric. Intentional: the
  transpose-up default is Fabric's Right Alt, not old Forge's Left Shift. Saved bindings keep the
  same name. Keys are now created at mod construction instead of lazily in the event.
- **#9 reload listener** - Same listener and same order. Only the listener name differs, and it
  now reads `genshinstrument:instrument_theme_loaders`. Fixed: the key and reload queues are now
  concurrent, since addons register into them from parallel mod construction.

## 1.21.1 port (2026-12-05)

Branch `1.21.1`, from `1.20.1`. Loaders: **NeoForge + Fabric**; the `forge/` module moved to
`neoforge/` as a pure-rename commit first. Java 21.

### Versions (each from its own Maven metadata or meta API)

| Dependency | Version | Source |
|---|---|---|
| Minecraft | 1.21.1 (range `[1.21, 1.21.1]`) | - |
| NeoForge | 21.1.268 to build; depends on `[21.1.194,)` | maven.neoforged.net (latest 21.1); the floor is the NeoForge donor's version, untested here |
| NeoForm (common) | 1.21.1-20240808.144430 | maven.neoforged.net |
| FancyModLoader (common, compile-only) | 4.0.45 | NeoForge 21.1.268's POM |
| Parchment | 1.21.1 / 2024.11.17 | maven.parchmentmc.org |
| Fabric Loader | 0.20.1 | meta.fabricmc.net (latest stable) |
| Fabric API | 0.116.19+1.21.1 | maven.fabricmc.net |
| Architectury API | 13.0.12 | maven.architectury.dev |
| Forge Config API Port | 21.1.6 | Fuzs' modresources Maven |
| Mod Menu (dev only) | 11.0.5 | maven.terraformersmc.com |
| Loom / ModDevGradle / Gradle | 1.9-SNAPSHOT / 2.0.77 / 8.11 | kept from 1.20.1 |

### Seams on NeoForge, against the NeoForge donor

| Seam | 1.20.1 Forge | 1.21.1 NeoForge | Donor |
|---|---|---|---|
| Entrypoint | `EventBuses.registerModEventBus` | `IEventBus` constructor injection; Architectury 13 needs no `EventBuses` | same |
| Networking | Architectury + empty `SimpleChannel` for the handshake | Architectury payloads (`ModPacketHandler.ModPayload`) + `ProtocolPayload`, a required payload registered under `PROTOCOL_VERSION` | own `PayloadRegistrar`; dropped, see below |
| Entity data | Capability `genshinstrument:instrument_caps` | Attachment with the same id, `CompoundTag` codec, players only | attachment `instrument_caps`, typed |
| Start tracking | `PlayerEvent.StartTracking` | same event (still fires after the spawn bundle) | `ReqInstrumentOpenStatePacket` - not ported, as planned above |
| Arm pose | `ArmPose.create` | `enumextensions.json` + `EnumProxy` with `IArmPoseTransformer` | enum extensions, one per pose |
| Key context | `IKeyConflictContext` | same, NeoForge package | same |
| Config | `ModLoadingContext.registerConfig` | `ModContainer.registerConfig` | same |
| Horn model | `forge:separate_transforms` | `neoforge:separate_transforms` | re-registered as `genshinstrument:separate_transforms` |

Networking: GI keeps Architectury's networking on both loaders, so plugin mods' `IModPacket`s work
unchanged. Each packet class gets its own payload type, `<namespace>:<class name>`, and travels
inside a `ModPayload`; a packet that fails to decode is dropped by its receiver, as before.
Architectury's channels carry no version, hence `ProtocolPayload`.

### Other decisions

- **Config:** common now compiles against NeoForge's config API (`ModConfigSpec`,
  `net.neoforged.fml.config.ModConfig`), from Forge Config API Port's `common-neoforgeapi` artifact
  plus FML's loader jar (compile-only). Fabric registers through FCAP's `NeoForgeConfigRegistry`.
  Same TOML file and keys, so client configs carry over.
- **Blocks:** `use` became `useWithoutItem` (1.20.5). `BaseEntityBlock` now requires `codec()`,
  so every concrete instrument block must provide one.
- **Block position in player data:** 1.20.5's `NbtUtils` writes an int array instead of an
  `{X, Y, Z}` compound. `InstrumentEntityData.getBlockPos` reads both.
- **Blur:** the donors' Fabric `GameRendererMixin` (blend around `processBlurEffect`) became an
  override of `Screen.renderBlurredBackground` in `AbstractInstrumentOptionsScreen`. No mixin, both
  loaders, and only GI's screens are touched.
- **Advancement predicates:** 1.20.5 removed ItemPredicate's `tag` field; `root.json` and
  `people_of_the_springs.json` now use `"items": "#..."`. Both 1.21.1 donors shipped the broken form.

### Save compatibility (1.20.1 world → 1.21.1)

- GI items carry no NBT, so the data-component migration has nothing to convert.
- Fabric player data keeps its NBT root `genshinstrument:instrument_caps`.
- NeoForge does not read Forge's `ForgeCaps` data. Only the instrument-open state lives there, and
  it is closed on logout, so nothing is lost in practice.
- The block position format change is read both ways (above).
- **Later, typed open state (5.2):** the untyped tag became an `InstrumentOpenState` record
  (item hand / block position / closed) in a real attachment on both loaders, id
  `genshinstrument:instrument_caps`, saved with `InstrumentOpenState.CODEC`, nothing saved while closed.
  NeoForge reads its old `CompoundTag` attachment data through the codec, `{X, Y, Z}` positions
  included. Fabric's `EntityNBTInjector` mixin is gone, and its old NBT root is dropped rather than
  migrated: it only ever held a closed state unless the server crashed. Clients still learn the
  state from `NotifyInstrumentOpenPacket`, not attachment sync, which NeoForge 21.1.194 lacks.
- Client config: same file, same keys.

### Plugin mod API breaks (changelog)

- Config types: `ForgeConfigSpec` → `ModConfigSpec` (NeoForge's), so `ModClientConfigs` fields,
  `IConfigHelper.register(ModConfig.Type, ModConfigSpec)` and `ModConfig` (now
  `net.neoforged.fml.config`) change type.
- `ModCriteria.INSTRUMENT_PLAYED_TRIGGER` is a `RegistrySupplier<InstrumentPlayedTrigger>`;
  `InstrumentPlayedTrigger.TriggerInstance` is a codec record. Trigger id
  `genshinstrument:instrument_played`.
- `ModPacketHandler` gains `type(Class)` and the `ModPayload` record; `IModPacket` is unchanged
  (the buffer handed to it is a `RegistryFriendlyByteBuf` on the network).
- `AbstractInstrumentBlock`: overrides `useWithoutItem` instead of `use`; subclasses need `codec()`.
- Loader module package `.forge` → `.neoforge` (`InstrumentKeyConflictContext` moved).
- `GInstrumentMod.loc(String)` added.
- Vanilla's own 1.20.2-1.21 changes reach plugin mods too (payloads, `ResourceLocation`
  factories, data-pack folder names, GUI render signatures).

## 26.3 port (2026-12-06)

Branch `26.3`, from `1.21.1`. Loaders: **NeoForge + Fabric**. Java 25. Covers every step in between:
1.21.2/3, 1.21.4, 1.21.5, 1.21.6-8, 1.21.9/10, 1.21.11, 26.1, 26.1.1/2, 26.2, 26.3.
Minecraft is unobfuscated from 26.1 on: no Parchment, and Loom no longer remaps (the plugin is
`net.fabricmc.fabric-loom`; `implementation`/`api`/`localRuntime` replace the `mod*` configurations,
mixins need no refmap, and both loaders ship the plain `jar`).

### Versions (each from its own Maven metadata or meta API)

| Dependency | Version | Source |
|---|---|---|
| Minecraft | 26.3 (range `[26.3, 26.4)`, Fabric `~26.3`) | - |
| NeoForge | 26.3.0.119 to build; depends on `[26.3.0.119,)` | maven.neoforged.net (latest 26.3); no donor, so the floor is the build version |
| NeoForm (common) | 26.3-1 | maven.neoforged.net |
| FancyModLoader (common, compile-only) | 12.0.17 | NeoForge 26.3.0.119's POM |
| Fabric Loader | 0.20.1 | meta.fabricmc.net (latest stable) |
| Fabric API | 0.169.0+26.3 | maven.fabricmc.net |
| Architectury API | 22.1.7 | maven.architectury.dev (the 26.3 line) |
| Forge Config API Port | 26.3.1 | Fuzs' modresources Maven |
| Mod Menu (dev only) | 21.0.2 | maven.terraformersmc.com (22.x is 26.4) |
| Loom / ModDevGradle / Gradle | 1.18.4 / 2.0.149 / 9.7.1 | Loom 1.19 needs Gradle 9.8; Gradle and wrapper from the MultiLoader template's 26.3 branch |

### Decisions

- **Rendering (1.21.6 GUI rewrite, 26.1 extraction):** screens extract instead of render
  (`extractRenderState`, `extractBackground`, `GuiGraphicsExtractor`). There is no shader color any more:
  every tinted blit takes an ARGB int, so `ClientUtil.argb` replaces `setShaderColor`, and the layout
  background, clef, staff and accidentals take a color. The options overlay draws the instrument in its own
  background, then `nextStratum()` and vanilla's blur, so the 1.21.1 blend fix (`renderBlurredBackground`
  override) is gone.
- **Input (1.21.9 events, 26.1 SDL):** key and mouse handlers take `KeyEvent` / `MouseButtonEvent`, and key
  values are SDL scancodes. The note grids' key rows are now `InputConstants.KEY_*` scancodes.
  Saved bindings are stored by key name (`key.keyboard.q`), which is unchanged, so they carry over.
- **Key category (1.21.9):** a namespaced `KeyMapping.Category`, `genshinstrument:keymaps` (translation
  `key.category.genshinstrument.keymaps`). Architectury doesn't register categories: Fabric calls
  `KeyMapping.Category.register` (Fabric API sorts it), NeoForge uses `RegisterKeyMappingsEvent.registerCategory`
  (vanilla's register is deprecated there). Key mapping names are unchanged.
- **Arm poses (1.21.2 render states):** models pose from `HumanoidRenderState`. `PosePlayerArmEvent.fire` finds
  the player by `AvatarRenderState.id`. Fabric's mixin injects `poseLeftArm/poseRightArm(HumanoidRenderState)`.
  NeoForge swaps the render state's arm poses for hook poses in an `AvatarRenderStateModifier`, keeps the
  originals in render data, and falls back to vanilla's (AT-widened) `poseXArm(state)`. `ArmPose` gained
  `affectsOffhandPose`, so there are four hook poses, one per flag pair, and the hooked arms are posed in the
  same order as the originals.
- **Item models (1.21.4):** `assets/genshinstrument/items/*.json` definitions. `instrument_open` is a
  `minecraft:condition` property (`ModItemPredicates.InstrumentOpen`), registered by Fabric into
  `ConditionalItemModelProperties.ID_MAPPER` (widened by Fabric API) and by NeoForge's
  `RegisterConditionalItemModelPropertyEvent`. The horn's flat model in the GUI, on the ground, in frames and on
  shelves is a `minecraft:display_context` select, so `neoforge:separate_transforms`, Fabric's
  `ItemRendererMixin`, `ModifyItemRendersModelEvent` and `NightwindHornModels` are gone.
- **Items (1.21.2):** item properties carry their id (`setId`); `GIItems.register` builds them.
  `use` returns `InteractionResult`.
- **Blocks (1.21.5):** `onRemove` is gone; `InstrumentBlockEntity.preRemoveSideEffects` closes the block for its
  users. Blocks no longer have `codec()`.
- **Entity data (1.21.6 ValueInput/ValueOutput):** Fabric's `EntityNBTInjector` reads/writes the same compound
  through `CompoundTag.CODEC`; NeoForge's attachment uses `MapCodec.assumeMapUnsafe(CompoundTag.CODEC)` so it is
  still stored as the tag itself. `InstrumentEntityData` uses the Optional NBT getters and stores the block
  position with `BlockPos.CODEC` (an int array, as on 1.21.1; the 1.20.1 compound is still read).
- **Criteria (1.21.11+):** the trigger's `player` condition is a loot predicate (`LootItemCondition`), as in
  vanilla triggers; GI's JSONs don't use it. The advancement background is a texture asset id
  (`minecraft:block/note_block`).
- **Data:** recipe ingredients are plain item ids (`"#": "minecraft:string"`); `pack.mcmeta` declares
  `min_format` 97 / `max_format` 121 (26.3's resource and data formats).
- **Config:** FCAP's `ConfigRegistry` (v5 API); Architectury's config screen hook is
  `ConfigurationScreenRegistry.register`.
- **NeoForge:** `FMLEnvironment.getDist()`; the protocol payload registers a no-op client handler too
  (a missing one stops the client from loading).
- **Fabric GameTests (1.21.5):** Fabric's `@GameTest` (default empty structure), `helper.assertionException`.
- **Unit tests:** screens read `Minecraft.getInstance().font` on construction, so `InstrumentNotesTest` installs
  a blank, never-initialised `Minecraft` for its screens.
- **Not changed:** `FriendlyByteBuf.readEnum/writeEnum` are deprecated but kept: same wire format, not for removal.
- **Namespacing sweep:** only the key category took a prefixed string where an id is now accepted. Key mapping
  names, translation keys and the Fabric NBT root are not ids. GI has no stats, game rules, commands or
  data components.

### Save compatibility (1.21.1 world → 26.3)

- Player data keeps its format on both loaders (Fabric NBT root, NeoForge attachment, block position).
- GI items carry no components of their own.
- Client config: same file and keys. Key bindings: same names, stored by key name.

### Plugin mod API breaks (changelog)

See the 26.3 section of the developer changelog. In short: everything taking `ResourceLocation`,
`GuiGraphics`, raw key codes or mouse coordinates changed with vanilla; tint is an ARGB argument instead of
shader color; `InstrumentKeyMappings.CATEGORY` is a `KeyMapping.Category`; `PosePlayerArmEventArgs.model`
is a `HumanoidModel<?>`; `ModItemPredicates` is a conditional item model property; item models need
`items/` definitions; blocks drop `codec()` and `onRemove`.

## 26.4 port (2026-12-11)

Branch `26.4`, from `typed-player-state/26.3` (26.3 with the typed instrument open state, PR #35). Loaders:
**NeoForge + Fabric**. Java 25, as on 26.3. One version step (26.3 → 26.4). The donor repos stop at 1.21.x,
so this port follows the NeoForge 26.4 primer (vanilla-only), Fabric's 26.4 post and the MultiLoader
template's `26.4` branch.

### Versions (each from its own Maven metadata)

| Dependency | Version | Source |
|---|---|---|
| Minecraft | 26.4 (range `[26.4, 26.5)`, Fabric `~26.4`) | - |
| NeoForge | 26.4.0.5-beta to build; depends on `[26.4.0.5-beta,)` | maven.neoforged.net; see the Architectury decision below |
| NeoForm (common) | 26.4-1 | maven.neoforged.net |
| Fabric Loader | 0.20.1 | maven.fabricmc.net (latest) |
| Fabric API | 0.169.3+26.4 | maven.fabricmc.net (`+26.4.1` builds are for the 26.4.1 release candidates) |
| Architectury API | 23.0.1 | maven.architectury.dev (the 26.4 line) |
| Forge Config API Port | 26.4.1 | Fuzs' modresources Maven |
| Mod Menu (dev only) | 22.0.0-rc.1 | maven.terraformersmc.com (newest 22.x; depends on `minecraft >=26.4-`) |
| Mixin (common, compile-only) | 0.17.5+mixin.0.8.7 | NeoForge 26.4's POM |
| Loom / ModDevGradle / Gradle | 1.19.7 / 2.0.150 / 9.9.3 | the MultiLoader template's `26.4` branch (wrapper jar and scripts from it too) |

### Decisions

- **NeoForge build (Architectury):** Architectury 23.0.1 subscribes to `RenderGuiEvent`, which NeoForge
  renamed to `RenderHudEvent` in 26.4.0.6-beta. On 26.4.0.6-beta and later Architectury's mod construction fails
  (`NoClassDefFoundError: RenderGuiEvent$Post`) and the game doesn't start, with or without GI. GI builds on
  26.4.0.5-beta, the newest build Architectury runs on, and keeps an open range: bump both once Architectury
  ships a fix.
- **GUI (26.4):** `extractRenderState`, `extractBackground` and `AbstractButton.extractContents` take only the
  `GuiGraphicsExtractor`; mouse position and partial tick come from it. `InstrumentScreen.renderInstrument` and
  `NoteButtonRenderer.render` follow suit, and the ring animation reads `gui.partialTicks()` (the same game-time
  delta the screen used to receive). Blits take `GuiPipeline.TEXTURED` instead of
  `RenderPipelines.GUI_TEXTURED`. The options overlay draws the instrument through
  `extractWithoutMouse` instead of passing `Integer.MAX_VALUE` as the mouse position.
- **Hover (26.4):** `isHoveredOrFocused` is gone; note buttons use vanilla's replacement `isHighlighted`, which
  counts focus only after keyboard input and hover only after mouse input (like vanilla buttons now).
- **Cycle buttons (26.4):** value change callbacks receive an `AbstractCycleButton`, so the options screens'
  `on...Changed` methods take one.
- **Sounds (26.4):** `SoundInstance.getOrResolve` became `resolveAndSelectSound` (returns whether a sound was
  found). `NoteSoundInstance`/`HeldNoteSoundInstance` widen the range after a successful resolve. Vanilla no
  longer has `EMPTY_SOUND`/`INTENTIONALLY_EMPTY_SOUND` (a missing sound simply doesn't resolve), so
  `withPlayRange`'s identity check and its test are gone.
- **Item model property (26.4 client registries):** `ConditionalItemModelProperties.ID_MAPPER` and NeoForge's
  `RegisterConditionalItemModelPropertyEvent` are replaced by the client registry
  `BuiltInClientRegistries.CONDITIONAL_ITEM_MODEL_PROPERTY_TYPE`: Fabric registers into it directly (Fabric API
  keeps client registries open during init), NeoForge through `RegisterEvent` with
  `ClientRegistries.CONDITIONAL_ITEM_MODEL_PROPERTY_TYPE`. The property id is unchanged.
- **Config (FCAP 26.4, v6 API):** Forge Config API Port no longer ships FML's `net.neoforged.fml.config.ModConfig`
  on Fabric; its `ConfigRegistry` (v6) takes its own `fuzs.forgeconfigapiport.fabric.fml.config.ModConfig.Type`.
  The common `IConfigHelper.register(ModConfig.Type, ModConfigSpec)` becomes `registerClient(ModConfigSpec)`
  (GI only has a client config), each loader names its own type, and common no longer compiles against FML.
- **`Mth.clamp` removed (26.4):** `Math.clamp` instead (same results).
- **`KeyEvent` (26.4):** gained a `repeat` flag; only the unit test and the test driver construct one.
- **`pack.mcmeta`:** `min_format` 104 / `max_format` 129 (26.4's resource and data formats).
- **Test driver:** `AbstractWidget.visible` is protected (`isVisible()`), the sound listener has a fourth
  argument, `KeyEvent` takes `repeat`.
- **Not changed:** networking, data components, attachments, advancements, recipes, key mappings, arm pose
  mixin and NeoForge pose bridge compile and load unchanged (GameTests pass; both dev clients reach the title
  screen without GI errors). No new namespaced-id opportunities: GI has no game rules, commands or stats.

### Save compatibility (26.3 world → 26.4)

- No data format changed: the typed open state attachment, items (no components of their own) and the client
  config file and keys are as on `typed-player-state/26.3`.

### Plugin mod API breaks (changelog)

- `InstrumentScreen.renderInstrument(GuiGraphicsExtractor)` and `extractRenderState`/`extractBackground`
  overrides drop the mouse and partial tick parameters (vanilla's change).
- `NoteButtonRenderer.render(GuiGraphicsExtractor, InstrumentThemeLoader)` drops mouse and partial tick.
- `NoteButton.extractContents(GuiGraphicsExtractor)` and `SquareIconButton.extractContents` drop them too.
- The options screens' protected `on...Changed` callbacks (`InstrumentOptionsScreen`, `MidiOptionsScreen`,
  `GridInstrumentOptionsScreen`, `SoundTypeOptionsScreen.onSoundTypeChange`,
  `GloriousDrumMidiOptionsScreen.onDominantDrumTypeChanged`) take an `AbstractCycleButton`.
- `NoteSoundInstance`/`HeldNoteSoundInstance` override `resolveAndSelectSound` instead of `getOrResolve`.
- `IConfigHelper.register(ModConfig.Type, ModConfigSpec)` is now `registerClient(ModConfigSpec)`.
- Not GI's, but plugin mods hit it too: Forge Config API Port 26.4's `ConfigRegistry` is the v6 API with its
  own `ModConfig.Type` on Fabric, and Architectury 23.0.1 needs NeoForge 26.4.0.5-beta or older.
