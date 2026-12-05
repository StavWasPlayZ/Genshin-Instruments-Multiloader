---
name: port-version
description: 'Port Genshin Instruments (multiloader) to one new Minecraft version, unattended - coordinate a porting subagent and a testing subagent in the main checkout, fix what they find, and report to the port-master session, which builds the version and starts the Even More Instruments port. Use when Stav or port-master asks to port GI to a Minecraft version, e.g. "/port-version 1.21.1", or to fix a ported version ("/port-version fix 1.21.1: <failure>").'
argument-hint: "[MC version | fix <version>: <failure> | resume <version>]"
---

# Port GI to a new Minecraft version

Target: `$ARGUMENTS`. This repo is porting-only: no features, no unrelated fixes while porting.

## How this runs

- **Unattended.** Stav starts the run, goes to sleep, and reviews every ported version in the
  morning. Nobody answers questions during the run: decide, write the decision down, and keep going.
- **You are the coordinator, not the porter.** You don't edit code yourself. For one version N you
  run a **porting subagent** (section 3), then a **testing subagent** (section 4), then fix
  subagents for what they find, one at a time, all in the main checkout.
- **Master.** Usually the `port-master` session started you (see its skill). It builds the version
  (production and sources jars, GameTests, server boot, Maven local) and starts the Even More
  Instruments port against it; you don't build. Report to it with `SendMessage` (name `port-master`,
  or the name it gives you): when N is committed, when tests are done, and when you're **done**, with
  the final report (section 5). Answer its questions, and treat failures it sends as fix requests.
  Don't end the session yourself: after confirming done, wait; the master closes your terminal. With
  no master (`ListAgents` shows none), give the final report to Stav and stop.
- Spawn subagents with the `Agent` tool (`general-purpose`, `run_in_background: true`), never with
  `isolation: "worktree"`. Give each a self-contained brief: point it to this file's brief section,
  the version pair, the branch, and the rules below. You're re-invoked when they finish; don't poll.
- **Main checkout only** (`~/IdeaProjects/Genshin-Instruments-Multiloader`), never a worktree: the
  machine is unattended, and IntelliJ needs a human to confirm opening a new project, so only the
  main checkout has an IDE. One subagent at a time uses it.

## 1. Target

- `fix <version>: <failure>` → skip to section 2 step 4 for that version and failure.
- `resume <version>` → an earlier session for that version died. Read branch N's commits, `git
  status` and the docs' test sections to see how far it got, then continue from that step.
- A version → port to it. No arguments (Stav ran it by hand) → the next target in the `port-targets`
  memory without a version branch (`git branch -a`), else the latest Minecraft release from
  Mojang's manifest (`https://piston-meta.mojang.com/mc/game/version_manifest_v2.json`), not from
  articles. If that already has a branch, say there is nothing to port and stop.
- If the version skips a target the memory lists first, port it anyway and note the skip in the
  report.
- The source version S is the newest version branch below N (`1.20.1` is the default branch).
- **Loaders:** from 1.21 on, **Fabric + NeoForge, no Forge** (Stav's decision, 2026-12-05; 1.20.1
  keeps Forge). Architectury's last Forge line is 1.20.4, and modpacks and big mods dropped Forge on
  1.21+ (all in the `port-targets` memory). The `forge` module becomes a `neoforge` module.

## 2. Steps

1. **Port.** Start the porting subagent for S → N. When it's done, `./gradlew build` passes and N is
   committed locally; tell the master.
2. **Test.** Start the testing subagent on branch N.
3. **Record.** Have the testing subagent's doc text committed on branch N, and update the
   `pending-ingame-tests` memory with what Stav must still check by hand.
4. **Fix.** Each failure (from tests, or sent by the master) goes to a fix subagent: on branch N,
   fix, rebuild, re-run the failed checks, commit; then carry the fix onto every later version branch
   that exists (cherry-pick, adapting it where the APIs differ), building each. Leave the checkout on
   the branch it was on.
5. **Done.** Report to the master and wait (or report to Stav and stop).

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

Test version N on branch N in the main checkout, with the target JDK. Don't change code: report
failures. The build and unit tests already passed, and the master runs the Fabric GameTests and the
production server boot; run only the in-game tests that are relevant, as `docs/PORT_TESTING.md`
defines them:

- Section 2 smoke test on every loader N ships for (mandatory every port).
- The section 3 rows the porter listed, re-running the matching `IN_GAME_TESTS.md` sections.
- Not section 1 (automated) and not section 4 (human only: list those).

Driving: `tools/test-driver` (README), clients on Hyprland workspace 8 in dwindle, servers with
`nogui`, audio on the `gi_test` sink, root steps through `pkexec`. Results and generated files go to
the scratchpad or gitignored folders, no environment dumps, driver jars removed from `run/mods`
afterwards, and a clean `git status`. Report results per check (PASS / FAIL with
evidence / HUMAN / BLOCKED), plus the text to add to the docs:
- a new section for N in `docs/IN_GAME_TESTS.md`;
- in `docs/PORT_TESTING.md`, which section 3 rows applied to N and why, and new version notes.

## 5. Final report

To the master (and so to Stav's morning review): the branch and its commits, loaders and
dependency versions, what the donors contributed, section 3 rows applied, build and in-game test
results (with HUMAN / BLOCKED items), fixes and where they were carried, API breaks for the changelog
and what EMI will need to change, and anything unfinished. Nothing is pushed.
