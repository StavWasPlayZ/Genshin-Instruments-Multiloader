# gidriver - in-game test driver

A small client mod that drives a running dev client from the shell, so in-game checks can be
scripted: press notes, read note and ring state, change configs, feed MIDI and take screenshots.
It only uses vanilla and GI's common API, so one source tree builds for both loaders.

Developer tooling only. It's not part of the shipped jars, and everything it generates goes to
gitignored folders (`build/`, the run dirs).

## Platform

Linux only, as a whole:

| Part | Needs | Runs on |
|---|---|---|
| Driver mod (`Driver.java`) | A named pipe (FIFO) for its command input; the driver runs `mkfifo` itself | Linux, macOS (not Windows) |
| `send.sh`, `start-server.sh`, `build.sh`, `launch-*.sh` | bash, `mkfifo`, a JDK at `~/.jdks/temurin-25` | Linux, macOS |
| Capturing client argv | `/proc/<pid>/cmdline` | Linux |
| `start-client.sh` | Hyprland (`hyprctl`) to open the game without focus, optionally on a given workspace | Linux + Hyprland |
| `gi_test` audio sink | PipeWire or PulseAudio (`pactl`, `PULSE_SINK` and `PIPEWIRE_NODE`) | Linux |
| MIDI bridge | ALSA sequencer (`aseqdump`, `aplaymidi`) | Linux |
| `mkmid.py` | Python 3 | Any |

On another Linux desktop, launch clients with `launch-java.sh` directly instead of `start-client.sh`.

## Layout

| Path | What it is |
|---|---|
| `core/gidriver/Driver.java` | The driver: reads commands, runs them on the client thread, logs results |
| `fabric/`, `neoforge/`, `res-fabric/`, `res-neoforge/` | Loader entrypoints and mod metadata |
| `neoforgestub/` | Compile-only stub of NeoForge's `@Mod` |
| `midi/`, `res-midi/` | `BridgeProvider`: exposes an ALSA sequencer port as a Java Sound MIDI device (Fabric jar) |
| `dump.init.gradle` | Gradle init script adding `giDump`, which writes the compile classpaths and run commands to `build/dump/` |
| `build.sh` | Compiles the jars into `build/` and installs them into `fabric/run/mods` and `neoforge/run/mods` |
| `launch-gradle.sh`, `launch-java.sh`, `start-client.sh`, `start-server.sh` | Launch clients (without focus, on workspace 8 or `-w <workspace>`, switched to dwindle on Omarchy) and a dedicated server, with game audio on the `gi_test` sink |
| `send.sh` | Sends commands to a running client and prints its output |
| `mkmid.py` | Writes small MIDI files for `aplaymidi` |

## Setup

From the repo root:

```sh
JAVA_HOME=$HOME/.jdks/temurin-25 ./gradlew -I tools/test-driver/dump.init.gradle :fabric:giDump :neoforge:giDump
tools/test-driver/build.sh
```

To launch a client without Gradle, capture its argv once from a Gradle launch
(`tr '\0' '\n' < /proc/<pid>/cmdline > tools/test-driver/build/fabric-client.argv`), then:

```sh
# keep game audio off the speakers; load the sink only if it isn't there yet
pactl list short sinks | grep -q gi_test || pactl load-module module-null-sink sink_name=gi_test
tools/test-driver/start-client.sh -w 2 tools/test-driver/build/fabric-client.argv fabric/run /tmp/client.log
```

Capture the argv again on every branch: it holds the branch's JDK and paths. A Fabric argv points at Loom's
launch config through `-Dfabric.dli.config`, which on 26.2 is `.gradle/loom-cache/projects/fabric/launch.cfg` in
the repo root (1.21.1 and 1.21.11: `fabric/.gradle/loom-cache/launch.cfg`).

A dedicated server is captured the same way, from `:fabric:runServer` or `:neoforge:runServer`, and started
in the background, always with `nogui`, in its own run dir (`run-*` dirs are gitignored):

```sh
tools/test-driver/start-server.sh tools/test-driver/build/neoforge-server.argv neoforge/run-server
echo "op Dev" > neoforge/run-server/console.fifo   # console commands; output in run-server/server.out
```

Its PID is written to `<run dir>/server.pid`. If port 25565 is taken (another session's server), pass
`-p <port>` first.

`-w <workspace>` is optional; without it the game opens on workspace 8 (Even More Instruments' driver uses 9), still without focus. On Omarchy the script first switches that workspace to the dwindle layout, so the clients tile side by side.

On 1.20.1, Forge clients also needed `-Dorg.lwjgl.openal.libname=/usr/lib/libopenal.so.1` in their argv,
or they lost the audio device. Add it to NeoForge clients' argv if they do too.

## Sending commands

The driver reads `<run dir>/gidriver.fifo` and appends to `<run dir>/gidriver.out`:

```sh
tools/test-driver/send.sh fabric/run "world New World" "sleep 8000" "slot 0" "use"
tools/test-driver/send.sh fabric/run "sample on" "kd z" "sleep 500" "ku z" "state"
```

`sleep N` waits N ms between commands. Common commands:

| Command | Does |
|---|---|
| `world <name>`, `join <host:port>`, `disconnect`, `quit` | World and server control |
| `slot <n>`, `use [off]`, `cmd <command>`, `chat <text>` | Player actions |
| `kd <key>` / `ku <key>`, `md x y` / `mu x y`, `nmd i` / `nmu i` | Key, mouse and note-index presses on the current screen |
| `state [all]`, `sample on/off`, `widgets`, `screen` | Note, ring and screen state; `sample` logs every change |
| `sounds`, `soundstate` | Playing note sounds |
| `cfg <key> <value>`, `cfgget <key>`, `cfgsave`, `opts` | Client config and the options screen |
| `midi on/off <note> <vel> [ch]`, `mididev`, `midiselect <name>` | MIDI input |
| `vol <source> <0-1>`, `guiscale <n>`, `shot` | Volume, GUI scale, screenshot |
| `keyclick <key>` | Presses a key mapping (e.g. `e` for the inventory, `l` for advancements); works on an unfocused window |
| `creative`, `tabs [id]`, `seltab <id>`, `findtab <item>` | Open the creative inventory; creative tabs: item counts, or one tab's items; select a tab on an open creative inventory; the tabs listing an item |
| `keybinds`, `keyinfo [name part]`, `scroll x y dy` | Controls screen; key mappings with their category and binding; mouse scroll on the current screen |
| `modcfg` | GI's config screen as the loader opens it (Mod Menu on Fabric, the mod list on NeoForge) |
| `reload`, `camera <0-2>` | Reload resource packs (F3+T); camera type (first person, third person back, front) |
| `openstate`, `sopenstate` | Every player's instrument open state on this client; on the integrated server |

See `Driver.java` for the full list.

## Notes

- Space config changes at least 1.2 s apart. Faster writes can race NightConfig's autosave and reset the
  whole config file.
- MIDI on Fabric: run `aseqdump -p 14:0`, select the bridge device, and play files from `mkmid.py` with
  `aplaymidi -p 14:0`.
- `shot` on a hidden workspace (8) returns stale frames unless `options.txt` has `enableVsync:false` and
  `inactivityFpsLimit:"minimized"` (the option exists from 1.21.2). With both, it returns live frames, and
  bursts 120 ms apart catch note rings.
- NeoForge can construct mods before `Minecraft` exists (26.3 does), so the driver only starts reading commands once `Minecraft` exists.
- Afterwards, remove the jars from `fabric/run/mods` and `neoforge/run/mods` so normal dev runs don't load the
  driver, and the FIFOs from the run dirs.
- Never unload the `gi_test` sink, during a run or after it: other clients (another session's, too) may still
  play into it, and unloading it moves their audio to the speakers.
