---
name: port-master
description: Master for unattended overnight ports of Genshin Instruments and Even More Instruments - opens a GI porting session per Minecraft version in a terminal on workspace 1, builds each finished GI version, then opens the EMI port of that version against the built GI jars, keeping EMI one version behind GI. Use when Stav asks to run the overnight ports, e.g. "/port-master" or "/port-master 1.21.1 26.3".
argument-hint: "[target MC versions, default: every pending one]"
---

# Master for the overnight GI + EMI ports

Targets: `$ARGUMENTS`. Stav starts this and goes to sleep; he reviews every ported version of both
mods in the morning. Nobody answers questions during the run: decide, write the decision down, and
keep going. You don't edit code. You open and close porting sessions, build, and keep the record.

## Sessions

Each port runs in its own Claude Code session, in Omarchy's default terminal on Hyprland
**workspace 1** (only ever there), opened without focus. Open and close them only with the helper
next to this file:

```sh
.claude/skills/port-master/port-session.sh start gi "/port-version <version>"
.claude/skills/port-master/port-session.sh start emi "/port-version <version>"
.claude/skills/port-master/port-session.sh stop gi       # closes the terminal; conversation kept
.claude/skills/port-master/port-session.sh status
```

- It launches through `omarchy-launch-terminal` (with `hyprctl` placing the window), in the mod's
  main checkout, as `claude -n <gi|emi>-port --permission-mode auto "<prompt>"`. The window class is
  the session name, which is how `stop` and `status` find it.
- **At most one GI and one EMI session** at a time (the helper refuses a second): each repo's
  porting works in its main checkout, which only one session may use. Every new session starts with
  a clean context.
- Your own session must be named `port-master` (Stav starts it with `claude -n port-master`; if
  `ListAgents` shows you under another name, tell each session your name in its first message).
  Sessions report to you with `SendMessage`, and you answer the same way.
- **Close a session only after it confirms it's done** (its done report), then open the next one.
- Their messages wake you. Also set a fallback heartbeat (`ScheduleWakeup`, ~30 min): if a session's
  window is gone without a done report, or it has gone quiet, open a new one with
  `/port-version resume <version>` (close the old one first if its window is still open).

## Targets

- GI's `port-version` skill decides targets the same way: the `port-targets` memory's order, then the
  latest release from Mojang's manifest
  (`https://piston-meta.mojang.com/mc/game/version_manifest_v2.json`). Work out the full list up
  front so you can pass each session one version: `$ARGUMENTS` if given, otherwise every target
  without a GI version branch, in version order.
- EMI ports the same list, each version only after GI's version is built.

## Pipeline

For each version N, in order:

1. **GI port.** Open a GI session with `/port-version N` once none is open. It ports, tests and fixes
   N, commits locally on GI branch N, and confirms done with its report.
2. **Close it.** Then, at the same time:
   - open the GI session for N+1 (the GI checkout is free now);
   - **build GI N** (below).
3. **EMI port.** When GI N's build is green and published to Maven local, open an EMI session with
   `/port-version N` once none is open. Send it GI N's report: API breaks and anything EMI must adapt
   to. EMI always ports against the finished GI N jars, so it runs one version behind GI.
4. When the EMI session confirms N done, close it and **build EMI N**.

### Building (yours, in the background)

Never in a repo's main checkout: export the branch first, so the next porting session can use the
checkout meanwhile.

```sh
git -C <repo> archive <N> | tar -x -C <scratchpad>/<gi|emi>-<N>
```

Then, in the snapshot, with the version's JDK (`java_version` in its `gradle.properties`), as a
background Bash job:

- `./gradlew build` → production jars and `-sources` jars per loader; check both exist in each
  loader's `build/libs`.
- `./gradlew :fabric:runGametest` (GI; EMI too if it has GameTests).
- Boot each loader's production **server** jar with `nogui` against a temp world (EMI next to the GI
  jar of the same version and its dependencies) and stop it once it logs `Done`.
- GI only: `./gradlew publishToMavenLocal` (artifacts `com.cstav:genshinstrument-<loader>-<mc>`).

Build artifacts stay in the scratchpad; nothing goes into the repos.

### Failures

- **GI build fails** for version N: send the failure (task, error, log path) to the open GI session.
  It fixes N in the GI checkout and carries the fix onto every later version branch. If no GI session
  is open, open one with `/port-version fix N: <failure summary and log path>`. Rebuild N afterwards,
  and hold EMI N until it's green.
- **EMI build fails**: the same with an EMI session.
- **EMI blocked by GI** (a GI API is missing or broken for N): route it to GI as a GI failure, then
  rebuild and republish GI N and tell the EMI session to carry on.
- A session that can't finish a version reports what's left; note it for Stav and move on unless the
  next version depends on it.

## Record

Keep a running log at `<scratchpad>/port-master-log.md`: every session opened and closed, every
build and its result, failures and where they went. At the end, write the morning report for Stav,
per mod and version: branch and commits, loaders and dependency versions, build, GameTests and server
boot results, in-game test results with HUMAN / BLOCKED items, fixes and where they were carried, API
breaks (GI) and what EMI changed in response, anything unfinished. Nothing is pushed: Stav reviews
first.

Stop when every version is ported, built and reported for both mods, and every porting session you
opened is closed.
