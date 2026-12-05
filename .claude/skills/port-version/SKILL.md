---
name: port-version
description: Coordinate unattended ports of Genshin Instruments (multiloader) to new Minecraft versions - a porting subagent per version in the main checkout, background builds and a testing subagent per finished version, reporting to a master session that syncs with the Even More Instruments porter. Use when Stav asks to port GI to a Minecraft version, e.g. "/port-version 1.21.1", or to port to all pending versions.
argument-hint: "[target MC versions, default: every pending one]"
---

# Port GI to new Minecraft versions

Targets: `$ARGUMENTS`. This repo is porting-only: no features, no unrelated fixes while porting.

## How this runs

- **Unattended.** Stav starts this, goes to sleep, and reviews every ported version in the morning.
  Nobody answers questions during the run: decide, write the decision down, and keep going. Stav
  reviews the result, not the work in progress.
- **You are the coordinator, not the porter.** You don't edit code yourself. You run:
  - a **porting subagent** per version, one at a time, in the main checkout;
  - a **background build** per finished version, in a snapshot outside the checkout;
  - a **testing subagent** per finished version, on that snapshot.
  While version N builds and is tested, the porter is already on version N+1.
- **Master peer.** Usually a master Claude session runs alongside you and also coordinates an Even
  More Instruments (EMI) porter. If one is there (it messages you, or `ListAgents` shows it), report to
  it at each milestone (below) with `SendMessage`, and answer its questions. Don't end the session
  yourself when done: report and wait; the master ends it and starts the next porting instance. With
  no master, write the final report for Stav and stop.
- Spawn subagents with the `Agent` tool (`general-purpose`, `run_in_background: true`), never with
  `isolation: "worktree"`. Give each a self-contained brief: point it to this file's brief section,
  the version pair, the branch, and the rules below. You're re-invoked when they finish; don't poll.

## 1. Targets

- Read the `port-targets` memory: its order is the source of truth (as of 2026-12-05: 1.21.1, then
  the latest release line).
- With `$ARGUMENTS`: port those versions, in version order. Without: every target in the memory with
  no version branch yet (`git branch -a`), then the latest Minecraft release if it has no branch. Read
  `latest.release` from Mojang's manifest
  (`https://piston-meta.mojang.com/mc/game/version_manifest_v2.json`), not from articles.
- If arguments skip a target the memory lists first, port what was asked and note the skip in the
  report. If nothing is left to port, say so and stop.
- Each port starts from the previous version's branch (the one just ported, or the newest existing
  one; `1.20.1` is the default branch).
- **Loaders:** from 1.21 on, **Fabric + NeoForge, no Forge** (Stav's decision, 2026-12-05; 1.20.1
  keeps Forge). Architectury's last Forge line is 1.20.4, and modpacks and big mods dropped Forge on
  1.21+ (all `port-targets` memory). The `forge` module becomes a `neoforge` module.

## 2. Pipeline per version N

1. **Port.** Start the porting subagent for N (brief in section 3). It works in the main checkout
   (`~/IdeaProjects/Genshin-Instruments-Multiloader`): never a worktree. The machine is unattended,
   and IntelliJ needs a human to confirm opening a new project, so only the main checkout has an IDE.
   Only one subagent may use the main checkout at a time.
2. **Snapshot.** When the porter reports N committed with `./gradlew build` green, export the
   branch: `git archive N | tar -x -C <scratchpad>/gi-N` (a plain copy, not a worktree). Everything
   below runs there, so the checkout is free for the next port.
3. **Background build** (Bash, `run_in_background`, target JDK) in the snapshot:
   - `./gradlew build` → production jars and `-sources` jars per loader; check both exist in each
     loader's `build/libs`.
   - `./gradlew :fabric:runGametest`.
   - Boot each loader's production server jar with `nogui` against a temp world and stop it once it
     says `Done`.
   - `./gradlew publishToMavenLocal` (artifacts are `com.cstav:genshinstrument-<loader>-<mc>`): EMI
     builds against these.
4. **Next port.** Start the porting subagent for N+1 right away; don't wait for steps 3 and 5.
5. **Test.** When the build is green, start the testing subagent on the snapshot (brief in section
   4). Only one testing subagent at a time: they share Hyprland workspace 8 and the `gi_test` sink.
6. **Fixes.** Failures from the build or tests go to a fix subagent, which runs in the main checkout
   once no porter is using it: switch to branch N, fix, commit, then carry the fix onto every later
   version branch (cherry-pick, adapting it where the APIs differ), then switch back. Re-run the build
   and the failed tests on a fresh snapshot.

**Milestones to report to the master:** N ported (branch, commits, API breaks); N published to Maven
local (artifacts, what EMI will need to change); N tested (results, HUMAN items); fixes carried
forward; all done.

## 3. Porting subagent brief

Port GI from version S (branch S) to version N, on a new branch N in the main checkout
(`git switch -c N S` from a clean tree; no other branches). Read `CLAUDE.md`, `docs/PORT_TESTING.md`
and `docs/MIGRATION_PLAN.md` first.

**JDK:** the target's Java version (1.20.5+ needs Java 21, 26.1+ Java 25). Set `java_version` in
`gradle.properties` and update the JDK note in `CLAUDE.md` for the branch.

**Porting material.** Use the `web-fetch` agent for pages. Cover **every version step** between S
and N (for 1.20.1 → 1.21.1: 1.20.2, 1.20.3/4, 1.20.5/6, 1.21, 1.21.1), not just the last one.

- Forge primers: https://docs.minecraftforge.net/en/latest/legacy/porting/ (also covers vanilla changes).
- Fabric: https://docs.fabricmc.net/develop/porting/ (plus the per-version Fabric blog posts it links).
- NeoForge primers: https://docs.neoforged.net/primer/docs/ (vanilla + NeoForge changes per version).
- MultiLoader template: its branch for N, for `buildSrc`, Gradle plugins and the NeoForge module
  layout. Architectury: the API line for N (Architectury 13 = 1.21.1).
- Dependency versions for N: Fabric loader + API, NeoForge, Parchment (if it exists for N),
  Architectury, Forge Config API Port, Mod Menu. Pick from their own sites/Maven, not from memory.

**Donor repos.** The archived per-loader repos have many version branches, and their diff between
versions is the best map of what GI itself had to change:

| Donor | Local clone | Remote |
|---|---|---|
| Forge | `~/IdeaProjects/Genshin-Instruments` | `StavWasPlayZ/Genshin-Instruments` |
| Fabric | `~/IdeaProjects/Genshin-Instruments-Fabric` | `StavWasPlayZ/Genshin-Instruments-Fabric` |
| NeoForge | not cloned: clone into the scratchpad | `StavWasPlayZ/Genshin-Instruments-NeoForge` |

Check with `git ls-remote --heads <remote>` which branches exist (as of 2026-12-05 all three have
`1.21.1`, none go past 1.21.3). Diff each donor's S-era branch against its N-era branch for the
GI-specific changes (networking payloads, data components, mixins, rendering). Donors are older than
this repo: never copy a donor file over a multiloader one, port the change into the current code, and
keep every fix recorded in `docs/IN_GAME_TESTS.md` and `docs/MIGRATION_PLAN.md`. Diff the NeoForge
module's wiring against the NeoForge donor the way `MIGRATION_PLAN.md` did the Forge `*Impl`s.

**Porting rules.**
- Order: build files and versions → common (main, then client) → Fabric → NeoForge → tests →
  `tools/test-driver` (it needs a NeoForge counterpart of its Forge parts).
- Keep the architecture rules in `CLAUDE.md`: mixins fire events only, server code reaches the client
  through `ClientBridge`, loader specifics through Architectury or `platform/Services`.
- Data that changes format (data-pack folder renames, NBT → data components) stays save compatible
  with S's worlds where the game allows; note anything that can't.
- Public API changes break plugin mods (EMI and others): list each one for the changelog and the
  master (`~/Documents/Changelogs`, see the `changelog-scope` memory).
- Linting: try `get_file_problems` (warnings included) on changed files; if the IntelliJ MCP is
  unreachable, don't wait: use the build's compiler warnings and read your diff against the repo
  conventions (braces, `I` prefix, `{@link}` imports, suppress real false positives).
- Keep a list of the `PORT_TESTING.md` section 3 rows the S → N changes touch, with the reason.

**Done means:** `./gradlew build` passes; the full diff self-reviewed; committed **locally** on branch
N (Conventional Commits, prose body, attribution trailer), with a pure relocation (e.g. `forge/` →
`neoforge/`) as its own 100% renames commit first. Don't push: Stav reviews the branches in the
morning, then they're pushed. Report the commits, dependency versions, donor findings, API breaks,
the section 3 rows and anything left undone.

## 4. Testing subagent brief

Test version N from the snapshot `<scratchpad>/gi-N` (never the main checkout), with the target JDK.
The build, unit tests and Fabric GameTests already ran; run only the in-game tests that are relevant,
as `docs/PORT_TESTING.md` defines them:

- Section 2 smoke test on every loader N ships for (mandatory every port).
- The section 3 rows the porter listed, re-running the matching `IN_GAME_TESTS.md` sections.
- Not section 1 (automated) and not section 4 (human only: list those).

Driving: `tools/test-driver` (README), clients on Hyprland workspace 8 in dwindle, servers with
`nogui`, audio on the `gi_test` sink, root steps through `pkexec`. Results and generated files stay in
the snapshot or the scratchpad, no environment dumps. Report results per check (PASS / FAIL with
evidence / HUMAN / BLOCKED), plus the text to add to the docs:
- a new section for N in `docs/IN_GAME_TESTS.md`;
- in `docs/PORT_TESTING.md`, which section 3 rows applied to N and why, and new version notes.

The coordinator has those doc changes committed on branch N (by the next subagent to use the main
checkout) and updates the `pending-ingame-tests` memory with what Stav must still check by hand.

## 5. Final report

For Stav's morning review (and the master): per version, the branch and its commits, loaders and
dependency versions, what the donors contributed, section 3 rows applied, results of build,
GameTests, server boot and in-game tests (with HUMAN / BLOCKED items), fixes and where they were
carried, API breaks for the changelog and EMI, and anything unfinished. Nothing is pushed.
