---
name: port-master
description: Master for unattended overnight ports of Genshin Instruments and Even More Instruments - starts a GI porting session per Minecraft version, builds each finished GI version, then starts the EMI port of that version against the built GI jars, keeping EMI one version behind GI. Use when Stav asks to run the overnight ports, e.g. "/port-master" or "/port-master 1.21.1 26.3".
argument-hint: "[target MC versions, default: every pending one]"
---

# Master for the overnight GI + EMI ports

Targets: `$ARGUMENTS`. Stav starts this and goes to sleep; he reviews every ported version of both
mods in the morning. Nobody answers questions during the run: decide, write the decision down, and
keep going. You don't edit code. You start and stop porting sessions, build, and keep the record.

## Sessions

Each port runs in its own background Claude Code session, started from that repo's directory:

```sh
cd ~/IdeaProjects/Genshin-Instruments-Multiloader
claude --bg -n gi-port-<version> --permission-mode auto "/port-version <version>"

cd ~/IdeaProjects/Even-More-Instruments-Multiloader
claude --bg -n emi-port-<version> --permission-mode auto "/port-version <version>"
```

- `--bg` prints the session id; keep it. `claude agents` lists sessions; `claude stop <id>` ends one.
- Your own session must be named `port-master` (Stav starts it with `claude -n port-master`; if
  `ListAgents` shows you under another name, tell each session your name in its first message).
  Porting sessions report to you with `SendMessage` and you answer the same way.
- Their messages wake you. Also set a fallback heartbeat (`ScheduleWakeup`, ~30 min) that checks
  `claude agents` for sessions that died or went quiet, and restarts or resumes them
  (`claude --bg --resume <id>`).
- At most **one GI session and one EMI session** at a time: each repo's porting works in its main
  checkout, which only one session may use.

## Targets

- GI's `port-version` skill decides targets the same way: the `port-targets` memory's order, then the
  latest release from Mojang's manifest
  (`https://piston-meta.mojang.com/mc/game/version_manifest_v2.json`). Work out the full list up
  front so you can pass each session one version: `$ARGUMENTS` if given, otherwise every target
  without a GI version branch, in version order.
- EMI ports the same list, each version only after GI's version is built.

## Pipeline

For each version N, in order:

1. **GI port.** Start `gi-port-N` once no other GI session is running. It ports, tests and fixes N,
   commits locally on GI branch N, and reports done with its report.
2. **Stop it** (`claude stop <id>`). Then, at the same time:
   - start `gi-port-<N+1>` (the GI checkout is free now);
   - **build GI N** (below).
3. **EMI port.** When GI N's build is green and published to Maven local, start `emi-port-N` once no
   other EMI session is running. Pass it GI N's report: API breaks and anything EMI must adapt to.
   EMI always ports against the finished GI N jars, so it runs one version behind GI.
4. When `emi-port-N` reports done, stop it and **build EMI N**.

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

- **GI build fails** for version N: send the failure (task, error, log path) to the running GI
  session. It fixes N in the GI checkout and carries the fix onto every later version branch. If no
  GI session is running, start one with
  `claude --bg -n gi-fix-N --permission-mode auto "/port-version fix N: <failure summary and log path>"`.
  Rebuild N afterwards, and hold EMI N until it's green.
- **EMI build fails**: the same with the EMI session (`emi-fix-N`).
- **EMI blocked by GI** (a GI API is missing or broken for N): route it to GI as a GI failure, then
  rebuild and republish GI N and tell the EMI session to carry on.
- A session that can't finish a version reports what's left; note it for Stav and move on unless the
  next version depends on it.

## Record

Keep a running log at `<scratchpad>/port-master-log.md`: every session started and stopped, every
build and its result, failures and where they went. At the end, write the morning report for Stav,
per mod and version: branch and commits, loaders and dependency versions, build, GameTests and server
boot results, in-game test results with HUMAN / BLOCKED items, fixes and where they were carried, API
breaks (GI) and what EMI changed in response, anything unfinished. Nothing is pushed: Stav reviews
first.

Stop when every version is ported, built and reported for both mods. Stop every porting session you
started.
