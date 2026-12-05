---
name: port-version
description: Port Genshin Instruments (multiloader) to the next Minecraft version - new version branch in the main checkout, porting primers, donor-repo branches, then unit tests, Fabric GameTests and only the port-relevant in-game tests. Use when Stav asks to port GI to a Minecraft version, e.g. "/port-version 1.21.1".
argument-hint: "[target MC version, default: next one from the port-targets memory]"
---

# Port GI to a new Minecraft version

Target: `$ARGUMENTS`. This repo is porting-only: no features, no unrelated fixes while porting. Read
`CLAUDE.md`, `docs/PORT_TESTING.md` and `docs/MIGRATION_PLAN.md` before starting.

## 1. Confirm the target

- Read the `port-targets` memory. Port order there is the source of truth (as of 2026-11-29:
  1.21.1 NeoForge + Fabric first, then the latest release line). The source version is the newest
  existing version branch (`git branch -a`; `1.20.1` is the default branch).
- If `$ARGUMENTS` is empty, use the next target from the memory that has no version branch yet. If
  every target there already has one, port to the latest Minecraft release: read `latest.release`
  from Mojang's manifest (`https://piston-meta.mojang.com/mc/game/version_manifest_v2.json`), not
  from articles. If that version already has a branch, there is nothing to port: say so and stop.
- If `$ARGUMENTS` is given and disagrees with the memory, or skips a target the memory lists first,
  stop and ask Stav.
- Loader set: from 1.21 on, **Fabric + NeoForge, no Forge** (Stav's decision, 2026-12-05). The
  `forge` module becomes a `neoforge` module. Why: Architectury's last Forge line is 1.20.4, so Forge
  on 1.21+ would mean pulling Architectury out of common code on every port, and Forge has far fewer
  1.21+ mods than NeoForge (Modrinth, 2026-12-05: 1.21.1 Forge 5.8k / NeoForge 23.2k / Fabric 20.9k
  mods; 26.1 3.7k / 6.8k / 11.9k). 1.20.1 keeps Forge. Revisit only if players ask for Forge.

## 2. Set up

- **Work in the main checkout** (`~/IdeaProjects/Genshin-Instruments-Multiloader`), never a worktree.
  The machine runs unattended and IntelliJ needs a human to confirm opening a new project, so a
  worktree would have no IDE. Start from a clean tree, then `git switch -c <version> <source-branch>`
  there; the version branch is named like the existing ones. No other branches.
- JDK: the target's Java version (1.20.5+ needs Java 21). Set `java_version` in `gradle.properties`
  and update the JDK note in `CLAUDE.md` for the branch.

## 3. Gather the porting material

Use the `web-fetch` agent for pages. Cover **every version step** between source and target (for
1.20.1 → 1.21.1: 1.20.2, 1.20.3/4, 1.20.5/6, 1.21, 1.21.1), not just the last one.

- Forge primers: https://docs.minecraftforge.net/en/latest/legacy/porting/ (useful up to the last
  version the repo shipped Forge for; also covers vanilla changes).
- Fabric: https://docs.fabricmc.net/develop/porting/ (plus the per-version Fabric blog posts it links).
- NeoForge primers: https://docs.neoforged.net/primer/docs/ (vanilla + NeoForge changes per version).
- MultiLoader template: its branch for the target version, for `buildSrc`, Gradle plugins and the
  NeoForge module layout. Architectury: the API line for the target (Architectury 13 = 1.21.1).
- Dependency versions for the target: Fabric loader + API, NeoForge, Parchment, Architectury,
  Forge Config API Port, Mod Menu. Pick from their own sites/Maven, not from memory.

**Donor repos.** The archived per-loader repos already have many version branches, and their diff
between versions is the best map of what GI itself had to change:

| Donor | Local clone | Remote |
|---|---|---|
| Forge | `~/IdeaProjects/Genshin-Instruments` | `StavWasPlayZ/Genshin-Instruments` |
| Fabric | `~/IdeaProjects/Genshin-Instruments-Fabric` | `StavWasPlayZ/Genshin-Instruments-Fabric` |
| NeoForge | not cloned: clone into the scratchpad | `StavWasPlayZ/Genshin-Instruments-NeoForge` |

Check with `git ls-remote --heads <remote>` whether each has the target branch (as of 2026-12-05 all
three have `1.21.1`; NeoForge has `1.20.5` and `1.21.1` only). Diff the donor's source-version branch
against its target branch for the GI-specific porting changes (networking payloads, data components,
mixins, rendering). Donors are older than this repo: never copy a donor file over a multiloader one,
port the change into the current code, and keep every fix recorded in `docs/IN_GAME_TESTS.md` and
`docs/MIGRATION_PLAN.md` (seams, Forge `*Impl` audit). For the NeoForge module, diff its wiring against
the NeoForge donor the way `MIGRATION_PLAN.md` did the Forge `*Impl`s.

## 4. Port

- Order: build files and versions → common (main, then client) → Fabric → NeoForge/Forge → tests →
  `tools/test-driver` (its Forge parts need a NeoForge counterpart on 1.21+).
- Keep the architecture rules in `CLAUDE.md`: mixins fire events only, server code reaches the client
  through `ClientBridge`, loader specifics through Architectury or `platform/Services`.
- Data that must change format (data-pack folder renames, NBT → data components) must stay save
  compatible with the source version's worlds where the game allows; note anything that can't.
- Public API changes break plugin mods (Even More Instruments and others): list each one for the
  changelog (`~/Documents/Changelogs`, see the `changelog-scope` memory). EMI's own port is tracked in
  the EMI repo; only note what it will need.
- Linting: IntelliJ may not be open (nobody is there to confirm it). Try `get_file_problems`
  (warnings included) on changed files; if the IDE MCP is unreachable, don't wait for it: rely on
  compiler warnings from the build and read your own diff against the repo conventions (braces, `I`
  prefix, `{@link}` imports, suppress real false positives).
- Keep a running list of which `PORT_TESTING.md` section 3 rows the version diff touches, with the
  reason, as you port.

## 5. Tests

All with the target JDK. Fix failures before going on; report any that remain with their output.

1. `./gradlew build` - all modules + unit tests.
2. `./gradlew :fabric:runGametest` - must end with `All N required tests passed`. If the NeoForge
   module gets GameTests, run them too.
3. Agent-driven in-game tests, **only the relevant ones**, as `docs/PORT_TESTING.md` defines:
   - Section 2 smoke test, on every loader the version ships for (mandatory every port).
   - Section 3 rows the version diff hit (the list from step 4), re-running the matching
     `IN_GAME_TESTS.md` sections.
   - Not section 1 (covered by steps 1-2) and not section 4 (human only: list those for Stav).
   Driving: `tools/test-driver` (README), clients on Hyprland workspace 8 in dwindle, servers with
   `nogui`, audio on the `gi_test` sink, root steps through `pkexec`. Results and generated files
   outside the repo or in gitignored folders, no environment dumps, driver jars removed from
   `run/mods` afterwards; check `git status` after the run.
4. Record results in `docs/IN_GAME_TESTS.md` (new section for the version) and, in
   `docs/PORT_TESTING.md`, which section 3 rows applied to this port and why. Add new findings to the
   version notes there.
5. Update the `pending-ingame-tests` memory with what Stav still has to check by hand.

## 6. Hand-off

- **No human reviews ported code: treat it as reviewed.** This overrides `no-commit-before-review`
  for ports. Self-review the full diff before committing, then commit on the version branch
  (Conventional Commits, prose body, attribution trailer); commit a pure relocation (e.g. `forge/` →
  `neoforge/`) separately as 100% renames first. Push the version branch to `origin` once the
  build and GameTests pass.
- Report (to Stav, after the fact): target and loaders, dependency versions chosen, what the donors
  contributed, the section 3 rows that applied, test results (unit, GameTests, in-game, with HUMAN/BLOCKED items), API breaks for
  the changelog, and the commits pushed.
