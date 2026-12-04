# In-game test plan - 1.20.1 multiloader (pre-release)

Every check that should pass before the 1.20.1 multiloader release, per loader. Merges Stav's usual
release tests, `pending-ingame-tests` and the MIGRATION_PLAN Phase 4 / Phase 3.5 / Architectury items.

**Kind:** **AUTO** = can be driven and judged by automation (keyboard/screenshots/logs/NBT);
**AUTO-PARTIAL** = automation covers the visual/state part, a human must judge the rest (usually sound);
**HUMAN** = needs Stav (sound judgement, MIDI hardware, old jars, third-party mods, real multiplayer feel).

**Result** column: results of the automated run on 2026-11-29 (dev runs, game volume 0).
PASS / FAIL / PASS* (passes, with a note) / - (not run). Evidence paths are under
`/tmp/claude-1000/gi-tests/` (temporary - copy what you want to keep).

## 0. Automated system tests (Fabric GameTest)

`fabric/src/gametest/` is a test-only mod (`genshinstrument_gametest`, not shipped, not on the
`runClient`/`runServer` classpath). It uses real `ServerPlayer` mock players
(`GameTestHelper.makeMockServerPlayerInLevel`); packets sent to them are read back from their
connection's queue.

Run headless (no window, ~25 s):

```
JAVA_HOME=$HOME/.jdks/openjdk-23.0.2 ./gradlew :fabric:runGametest
```

Exit code 0 and `All 10 required tests passed :)` in the log; JUnit report at
`fabric/build/gametest/report.xml`. World is created in `fabric/build/gametest/`.

| Test | Covers | Result |
|---|---|---|
| `itemOpenSetsState` | use() on an item sets open / item / main hand | PASS |
| `itemStaysOpenWhileHeld` | no abrupt close while still holding it (20 ticks) | PASS |
| `itemClosesWhenRemovedFromHand` | `shouldAbruptlyClose` item branch | PASS |
| `offhandItemTracksOffhand` | off-hand stored; emptying main hand doesn't close, emptying off hand does | PASS |
| `blockInstrumentClosesWhenTooFar` | block branch: open at ~3 blocks, closed at 7 (`MAX_BLOCK_INSTRUMENT_DIST` 6) | PASS |
| `closesOnLogout` | `PLAYER_QUIT` closes | PASS |
| `logoutNotifiesOthersBeforeRemoval` | A quits with the horn open: B is sent `NotifyInstrumentOpenPacket(A, closed)` before A's entity removal (clients release A's held notes on it, Finding 10) | PASS |
| `startTrackingEventFires` | Fabric `StartTrackingMixin` fires `StartTrackingEntityEvent` both ways | PASS |
| `startTrackingPushesOpenState` | B joins after A opened: B is sent `NotifyInstrumentOpenPacket(A, open)` | PASS |
| `startTrackingSkipsClosedPlayers` | no open packet for a closed player | PASS |

Not covered (needs Forge GameTest wiring or a client): the Forge `PlayerEvent.StartTracking` bridge,
client-side packet handling, rendering. The `common` JUnit tests (`./gradlew :common:test`) are separate.

## 1. Both loaders, single-player (run each on Forge **and** Fabric)

### 1.1 Launch, menus, config

| # | Test | Kind | Fabric | Forge |
|---|---|---|---|---|
| 1.1.1 | Client launches to title, no GI errors in `latest.log` | AUTO | PASS | PASS* - Forge update check fails: `updates.json` URL not reachable/not JSON yet (repo not public). Expected until pushed. |
| 1.1.2 | Mod list entry: name, version 5.2, description, credits render | AUTO | PASS - fixed after Finding 4: newlines render (`/tmp/claude-1000/gi-tests2/m02-modmenu.png`); before: literal `\n` (`f07-modmenu.png`) | PASS - newlines render (`g03`) |
| 1.1.3 | Config screen opens from mod list (ModMenu / Forge "Config") -> `GridInstrumentOptionsScreen` | AUTO | PASS (`f10-config.png`) | PASS (`g04.png`) |
| 1.1.4 | MIDI Options opens from the config screen | AUTO | PASS (`f11-midi.png`) | - |
| 1.1.5 | Creative tab "Instruments" holds all 7 in order: windsong lyre, vintage lyre, floral zither, glorious drum, nightwind horn, ukulele, djem djem drum | AUTO | PASS (`f44-inv2.png`) | PASS (`g20.png`) |
| 1.1.6 | Instruments also at the end of Tools & Utilities | AUTO | PASS (`f45-tools.png`) | PASS (`g21.png`) |
| 1.1.7 | Tab order/position matches the **old Fabric build** | HUMAN (needs old jar side by side) | - | - |
| 1.1.8 | Consent screen shown once on first instrument open; Acknowledge persists across restart (GI#26) | AUTO | PASS* (no screen after restart with consent saved) | PASS - reset to false -> screen -> Acknowledge -> file `true` -> restart -> no screen (`g70`, `g71`) |

### 1.2 Every instrument, end to end

For each of windsong lyre, vintage lyre, floral zither, glorious drum, nightwind horn, ukulele, djem djem drum:

| # | Test | Kind | Fabric | Forge |
|---|---|---|---|---|
| 1.2.1 | Right-click opens the screen; keyboard keys press notes; note rings render | AUTO | PASS all 7 (`ins.png`, `f17-lyre-play.png`) | PASS lyre, vintage lyre (others not opened) |
| 1.2.2 | Mouse click on note buttons plays them | AUTO | - | - |
| 1.2.3 | Each note sounds right, correct instrument timbre, no missing sounds | HUMAN (sound) | every instrument sounds, pitch correct (1.9.5); timbre by ear HUMAN | - |
| 1.2.4 | Glorious drum: don/ka on S/K and A/L, both sides | AUTO-PARTIAL | - | - |
| 1.2.5 | Nightwind horn held notes: hold = sustained, release = stop (visual: note stays pressed) | AUTO-PARTIAL | PASS visual (`horn.png`), sound PASS measured (1.9.6/1.9.7) | - |
| 1.2.6 | Instrument played advancement fires per instrument (`genshinstrument_instrument_played`) | AUTO | PASS (Sound of Wind, Final Symphony, Forest Will Remember...) | PASS (Sound of Wind, `g10`) |
| 1.2.7 | Hide-UI (eye) button works | AUTO | PASS | PASS |
| 1.2.8 | Closing (Esc) works, reopening works | AUTO | PASS | PASS |

### 1.3 Instrument options (all of them)

Open via "Instrument Options..." on an instrument and via the mod-list config. Check each with at
least one grid instrument, plus the drum-specific ones on the drums.

| # | Option | Kind | Fabric | Forge |
|---|---|---|---|---|
| 1.3.1 | Note label types (grid): Keyboard, ABC, Do Re Mi, Fixed ABC, Fixed Do Re Mi, None (QWERTY hidden on a QWERTY layout - intended, `filterQwerty`) | AUTO | PASS (`labels.png`) | - |
| 1.3.2 | Glorious drum label types (Keyboard, QWERTY, Don/Ka, Note name, Do Re Mi, None) | AUTO | - | - |
| 1.3.3 | Djem djem drum label types (incl. Genshin notation) | AUTO | - | - |
| 1.3.4 | Pitch slider: labels follow (e.g. G -> G A B C D E F#) | AUTO | PASS (`bgpitch.png`) | - |
| 1.3.5 | Pitch slider: sounds actually shift | HUMAN | PASS measured (1.9.4) | - |
| 1.3.6 | Accurate notes ON draws sharps/flats glyphs; OFF draws plain | AUTO | PASS (`acc.png`) | - |
| 1.3.7 | Background visuals toggle (clefs/staff lines) | AUTO | PASS (`bgpitch.png`) | - |
| 1.3.8 | Instrument volume slider | HUMAN | PASS measured (1.9.2) | - |
| 1.3.9 | Audio channel type Mono / Mixed / Stereo (stereo only near, mono otherwise in Mixed) | HUMAN | PASS measured (1.9.1, remote table) | - |
| 1.3.10 | Stop music on play (also when someone within 10 blocks plays) | HUMAN | PASS measured (1.9.9) | - |
| 1.3.11 | Shared instrument screen toggle | AUTO-PARTIAL (needs 2 clients) | see 3.x | - |
| 1.3.12 | Floral zither sound type Old / New | HUMAN | switches samples (1.9.5); by ear HUMAN | - |
| 1.3.13 | Normalize vintage lyre | HUMAN | - | - |
| 1.3.14 | Ukulele 3rd octave type Chords / Treble | HUMAN | - | - |
| 1.3.15 | Options persist after closing/reopening and after restart (config file) | AUTO | PASS (reset verified in file) | - |
| 1.3.16 | Transpose up/down keys (Right/Left Alt) shift labels one semitone while held | AUTO | PASS both (`transpose.png`) | PASS down, with Sprint also on Left Alt (`t0/t1.png`) |

### 1.4 MIDI

| # | Test | Kind | Fabric | Forge |
|---|---|---|---|---|
| 1.4.1 | MIDI options: enable, fixed touch, sensitivity, device, extend octaves, octave shift, listen to all channels / channel, dominant drum type | AUTO-PARTIAL (screens) / HUMAN (behaviour) | screens PASS; behaviour below | - |
| 1.4.2 | Saved device that no longer exists shows "None", no crash (GI#30) | AUTO (fake device in config) | PASS (2026-11-29 MIDI run: saved `midi_device` of an absent device + stale legacy index 7 -> "None", warning logged, name kept so it reconnects; `gi-tests3/49-gi30-none.png`) | - |
| 1.4.3 | Select device, unplug it, reopen MIDI settings: "None", no crash (GI#30 original repro) | AUTO (root: USB unbind) | PASS (2026-11-29, Stav's USB AudioDevice unbound from the USB driver while open: no crash or error, MIDI options show "None", MIDI Enabled off/on and switching devices while unplugged are clean - `gi-tests5/07-midi-options-unplugged.png`) | - |
| 1.4.4 | MIDI keyboard plays notes, velocity, octave extension, drum split | HUMAN (real keyboard + sound) | Midi Through run below covers the input side | - |
| 1.4.5 | Pedal-then-key release (known out-of-scope bug - just note behaviour) | HUMAN | - | - |
| 1.4.6 | Device list holds only real ports - Java's Real Time Sequencer / Gervill are not offered | AUTO (log) | PASS ("Real Time Sequencer is built into Java; omitting") | - |
| 1.4.7 | Old `midi_device_index` migrates to `midi_device` (index into the old list, built-ins included) | AUTO | PASS (index 2 -> USB AudioDevice, the device the old list had at 2; index reset to -1) | - |
| 1.4.8 | Switch device repeatedly while notes stream in; toggle MIDI Enabled; no crash, still plays | AUTO | PASS (3 full cycles None/Through/USB + 4 enable toggles under a 20 s note stream; no errors, one bridge process, notes resume after re-enable - `16-after-stress.png`) | - |
| 1.4.9 | Switching to None / another device closes the previous one | AUTO | PASS (bridge closed on switch, chord on None ignored - `17-none-chord.png`) | - |
| 1.4.10 | Grid instrument (windsong lyre): MIDI 48/60/72 octaves map to bottom/middle/top rows | AUTO | PASS (`14-lyre-chord.png`) | - |
| 1.4.11 | Glorious drum: <60 don, >=60 ka, alternating left/right (dominant BOTH) | AUTO | PASS (`22-drum-grid.png`) | - |
| 1.4.12 | Nightwind Horn held notes: note on holds, note off releases | AUTO-PARTIAL (sound HUMAN) | PASS visual (`25-horn.png`) | - |
| 1.4.13 | Listen to all channels OFF + channel 0: ch 3 ignored, ch 0 plays; ON: ch 5 plays | AUTO | PASS (`36-channel.png`, `38-shift1-ch5.png`) | - |
| 1.4.14 | Octave shift +1: MIDI 60 lands on the low row | AUTO | PASS (`38-shift1-ch5.png`) | - |
| 1.4.15 | Extend octaves ON: MIDI 36 plays the lowest button; pitch D (+2) kept (no reset); +14 overflow (MIDI 83 at D) resets to C as designed. OFF: 36/84 ignored | AUTO | PASS (`28-horn-overflow36.png`, `30-pitch-after-low-overflow.png`, `32-...`, `43-extend.png`) | - |
| 1.4.16 | Velocity / fixed touch / sensitivity change the volume | HUMAN (sound) | velocity 5 still presses (`44-vel5.png`); velocity scaling PASS measured (1.9.3) | - |
| 1.4.17 | Real ALSA port (`snd-virmidi`): listed by Java, selectable, notes play | AUTO (root) | PASS (65 devices listed: USB + 64 VirMIDI subdevices; `aplaymidi -p <virmidi client>:0` C3/C4/C5 chord -> 131/261/524 Hz from the lyre's three rows) | - |
| 1.4.18 | Device removed while open and streaming (`snd-virmidi` card unbound mid-stream; `modprobe -r` refuses while open: "in use") | AUTO (root) | PASS (notes stop, no error, no crash; reopening the instrument logs "not available" and closes the dead port) | - |
| 1.4.19 | Unplugged device plugged back in reconnects when an instrument is opened | AUTO (root) | PASS after the Finding 13 fix (USB and VirMIDI; a fresh `/dev/snd/midiC*` handle replaces the dead one, a VirMIDI note plays after rebinding) | - |

Root follow-up (2026-11-29, Fabric, evidence in `/tmp/claude-1000/gi-tests5/`): `snd-virmidi` loaded with
`pkexec`, so a real ALSA rawmidi port replaced the test-only bridge. Notes reach a virmidi rawmidi only through
its *sequencer* port (`aplaymidi -p <client>:0`); bytes written with `amidi -p hw:<card>,0` go out to the
sequencer and do not loop back to readers, and `aseqsend` delivered nothing. The abrupt tests unbound USB 1-4
(Stav's AudioDevice) from the USB driver and the `snd_virmidi.0` platform device from its driver, then bound
them again. Both were left as found (USB bound, `snd-virmidi` unloaded).

MIDI run (2026-11-29, Fabric, evidence in `/tmp/claude-1000/gi-tests3/`): Java Sound only sees ALSA
*rawmidi* devices, so the sequencer-only `Midi Through` port (14:0) is invisible to it and loading
`snd-virmidi` needs root. Input came from a test-only `MidiDeviceProvider` ("GI Test Midi Through") that
bridges `aseqdump -p 14:0` into Java Sound; notes were sent with `aplaymidi -p 14:0` from generated
`.mid` files. The provider jar was added to `runClient`'s classpath with a Gradle init script (nothing in
the repo). Stav's USB AudioDevice was listed/selected/switched, but no keys were pressed on it. ALSA
seq turns note-on with velocity 0 into note-off, so the "velocity 0 = release" path was not exercised.

### 1.5 Open-state lifecycle (single-player)

| # | Test | Kind | Fabric | Forge |
|---|---|---|---|---|
| 1.5.1 | Item removed from hand while the screen is open -> screen closes | AUTO | PASS (`clear.png`) | PASS (`g15-after`) |
| 1.5.2 | Item removed while **options** screen is open -> closes cleanly, no crash (Fabric#6) | AUTO | PASS (`f6.png`, log clean) | PASS |
| 1.5.3 | Block instrument (EMI) broken while options screen open -> clean close (Fabric#6) | HUMAN (needs EMI) | - | - |
| 1.5.4 | Walk >6 blocks from a block instrument -> closes | AUTO (gametest) / HUMAN with EMI in game | gametest PASS | - |
| 1.5.5 | Nether and back with the instrument **open**: closes on arrival, no stuck pose, playable after reopening | AUTO | PASS (`nether.png`, `back.png`) | PASS (`g16`, `g17-back`, caps `InstrumentOpen: 0b`) |
| 1.5.6 | Nether and back with the instrument **closed**: nothing odd | AUTO | PASS | PASS |
| 1.5.7 | Die with an instrument open, keepInventory off and on -> closed after respawn | AUTO | - | PASS (ForgeCaps `{}` after both) |
| 1.5.8 | Held notes released when leaving single-player | HUMAN (sound) | PASS measured (1.9.8) | - |

### 1.6 Rendering, models, poses

| # | Test | Kind | Fabric | Forge |
|---|---|---|---|---|
| 1.6.1 | Third-person arm poses: item instruments (lyre), drum, horn, while playing | AUTO-PARTIAL | PASS visually (`poses.png`) | - |
| 1.6.2 | Horn not mirrored between loaders | HUMAN (compare) | - | - |
| 1.6.3 | Non-instrument poses (bow, crossbow, shield) unaffected when no instrument open | AUTO-PARTIAL | - | - |
| 1.6.4 | Nightwind Horn: flat in GUI/frame/ground, 3D in hand, 3D "played" model while playing | AUTO-PARTIAL | partially seen | - |
| 1.6.5 | Instrument background, notes, accidentals, HUD and other screens render normally (blend-state fix) | AUTO-PARTIAL | PASS by eye in all screenshots | PASS by eye |
| 1.6.6 | Block instrument poses (EMI) | HUMAN | - | - |

### 1.7 Themes / resource packs

| # | Test | Kind | Fabric | Forge |
|---|---|---|---|---|
| 1.7.1 | F3+T reloads instrument styles (log: "Loaded and cached instrument style" x7) | AUTO | PASS | - |
| 1.7.2 | A pack with new-format `instrument_style.json` recolors an instrument | AUTO | - | PASS (red windsong lyre, `g10.png`) |
| 1.7.3 | Legacy-format pack (`note_theme`, ...) -> default colors + warning in log | AUTO | - | PASS (warning logged, default colors `g11.png`) |
| 1.7.4 | Popular third-party GI resource packs still look right | HUMAN | PASS* Specy "Snowy Night" (global pack, ships its own `accidentals.png`): unchanged before/after the accidentals fix (`gi-tests2/cmp-snowy.png`). Other packs not checked | - |
| 1.7.5 | Accidentals follow a JSON-only theme (no `accidentals.png`): fill = `note` colour, outline = the opposite `note` state | AUTO | PASS released state, red vintage lyre test pack (`gi-tests2/cmp-red.png`: before green, after red); default themes unchanged for windsong/vintage (`after-default-slot1/2.png`). Pressed state not captured - see Findings 6 | - |

### 1.8 Keybinds

| # | Test | Kind | Fabric | Forge |
|---|---|---|---|---|
| 1.8.1 | Transpose keys listed under "Instruments GUI" with Right/Left Alt defaults | AUTO | PASS | PASS (`g07`) |
| 1.8.2 | Forge: bound to the same key as an in-game key (e.g. Sprint on Left Alt), both still work in their own context | AUTO | n/a | PASS functional (transpose works in the lyre with Sprint on Left Alt) |
| 1.8.3 | Forge Controls screen does **not** mark them red | AUTO | n/a | **FAIL (cosmetic, Forge)** - see Findings; marked red (`g08.png`) |

### 1.9 Sound, measured from captured audio (Fabric, 2026-11-29)

The game's audio was recorded instead of listened to:
- **Routing:** a PipeWire null sink `gi_test`. The client was started with `PIPEWIRE_NODE=gi_test`, so nothing reached the speakers. Note: `ALSOFT_DRIVERS=pulse` breaks sound because LWJGL's OpenAL Soft can't load `libpulse.so.0`.
- **Recording:** `pw-record` on the sink's monitor, 48 kHz stereo. `parecord` lost about 2 s per take, so it wasn't used.
- **Analysis:**
  - Per-note L/R RMS, side/mid ratio and L/R correlation.
  - FFT / harmonic-product pitch.
  - Aligned least-squares gain between two takes. "Residual" is how far the take differs from a pure scaled copy of the reference.
- **Input:** a test-only client mod drove the game from a FIFO: select slot, use, the screen's `keyPressed`/`keyReleased`, live `ModClientConfigs` and sound-category changes, chat commands, quit. Window-level synthetic keys (Hyprland `send_shortcut`, xdotool) were unreliable on an unfocused window and lost key-ups.
- **Settings:** all categories except Master, Jukebox/Note Blocks and Voice were set to 0.
- **Evidence:** WAVs are in `/tmp/claude-1000/gi-tests4/rec/` (temporary).

Own notes play at distance 0.

| # | Test | Result |
|---|---|---|
| 1.9.1 | Channel type Mono / Stereo / Mixed (windsong lyre, C4) | PASS. Mono: L == R (correlation 1.000, side/mid -150 dB). Stereo: correlation 0.38, side/mid -3.5 dB. Mixed at 100% Jukebox volume = stereo. Mixed at 50% = mono (`metInstrumentVolume`). Stereo assets: windsong lyre (20 `.stereo.ogg`), glorious drum ka (correlation 0.94; don is mono), nightwind horn (correlation 0.69). All other instruments measure mono (correlation 1.000). |
| 1.9.2 | Instrument volume option | PASS. 0.5 -> -6.02 dB, 0.25 -> -12.04 dB on both channels, for mono and stereo sounds. Exact scaled copy (residual -57..-68 dB). The Jukebox/Note Blocks category scales the same way, stereo included. |
| 1.9.3 | MIDI velocity (sensitivity 0.8, fixed touch off) | PASS. Velocity 127 / 64 / 32 -> x1.000 / x0.635 / x0.319 of a keyboard press. Expected `min(v/127/0.8, 1)` = 1 / 0.63 / 0.31. |
| 1.9.4 | Pitch option shifts by semitones | PASS. C4 measured 261.4 Hz. Pitch +12 -> 523.2 Hz (x2.0015), -12 -> 130.6 Hz (x0.4996), +7 -> 392.1 Hz (x1.5000; 2^(7/12) = 1.4983). |
| 1.9.5 | Every instrument makes a sound | PASS: windsong lyre, vintage lyre, floral zither New and Old (different samples, uncorrelated), glorious drum don (S/K) and ka (A/L), nightwind horn, ukulele, djem djem drum (4 distinct notes). Timbre and tuning by ear: HUMAN. Zither **New** C4's partials sit at about 268 Hz multiples, about 40 cents sharp, while Old C4 is about 262 Hz. This could be plucked-string inharmonicity; worth one listen. |
| 1.9.6 | Horn: hold sustains, release fades | PASS. Holding sustains at about -26 dB (4 s and 12 s holds). After release it fades to silence in about 1.3 s. |
| 1.9.7 | Horn: closing the screen mid-hold stops it | PASS. Fades out about 1.8 s after Esc. |
| 1.9.8 | Held note released when leaving single-player / a remote server | PASS (1.5.8, 3.13). The sound is cut at once on quit (vanilla also stops all sounds there). |
| 1.9.9 | Stop music on play | PASS. Own note stops music. Remote player at 8 blocks stops it; at 15 blocks (> 10) it does not. With `stop_music_on_play = false` the music keeps playing. |

Remote notes (3.5). Dedicated server, listener Bob faces north, player Alice to his east, measured on Bob:

| Distance | Mixed | Mono | Stereo |
|---|---|---|---|
| 3, 5 (<= `LOCAL_RANGE` 5.5) | non-positional, centred, full level, stereo asset | non-positional, centred, 0.0 dB | non-positional, stereo |
| 6 | positional **mono**, hard right (L -41 dB) | R +0.3 dB, L -41 dB | **full level, unpanned stereo** (same as at 3) |
| 8 / 10 / 12 / 14 / 15 | mono, positional | R -1.7 / -4.1 / -7.7 / -13.8 / -20.7 dB | full level, unpanned |
| 16, 17, 20, 23 | **silent** | **silent** | full level, unpanned |
| 25, 30 (> `PLAY_DISTANCE` 24) | silent | silent | silent (not sent) |

After the Finding 11 fix (same setup, windsong lyre C4 peak level in Bob's right ear, `gi-tests5/rec/mono-d*.wav`):

| Distance | 3 | 6 | 10 | 14 | 15 | 16 | 17 | 20 | 22 | 23 | 25, 30 |
|---|---|---|---|---|---|---|---|---|---|---|---|
| Mono, before (dB) | -24.7 | -24.5 | -28.9 | -38.5 | -44.7 | silent | silent | silent | - | - | silent |
| Mono, after (dB) | -24.7 | -22.9 | -25.0 | -27.9 | -29.7 | -29.8 | -31.0 | -35.9 | -42.0 | -49.6 | silent |

Mixed at 20: -37.1 dB, positional mono. Stereo at 20: unchanged, full level and unpanned. Held horn notes after the fix: -26.5 / -37.5 / -49.8 dB at 10 / 20 / 23 blocks, silent at 26.

- Remote held horn notes start, sustain, and fade after the remote player releases (about 1.5 s) or closes the screen. A remote player who **disconnects** (quits, or the client is killed) while holding now fades out the same way (Finding 10, fixed).
- The Stereo tooltip ("stuck on 100%") is accurate about distance, not about volume settings. Stereo sounds follow the volume options, but positional stereo sounds get no distance attenuation and no panning (Finding 11; kept by design).

## 2. Server-side / dedicated server

| # | Test | Kind | Fabric | Forge |
|---|---|---|---|---|
| 2.1 | Dev `runServer` boots | AUTO | **FAIL** - crashes: `genshinstrument.optional.mixins.json` not on the server run classpath (see Findings). Booted with client resources added. | PASS* - first boot crashed in Forge's own LAN pinger (see Findings); with `advertiseDedicatedServerToLan=false` boots |
| 2.2 | Fabric server: S2C registration does not crash | AUTO | PASS | n/a |
| 2.3 | `-server` jar contents: no `assets/`, manifest first, same classes as full jar | AUTO | PASS (194 classes, 0 assets) | PASS (193 classes, 0 assets) |
| 2.4 | `-server` jar boots a **production** dedicated server; full-jar client joins and plays | HUMAN (needs production loader installs) | - | - |
| 2.5 | Mismatched GI protocol / old 5.x Forge client refused at login (empty `genshinstrument:main` channel) | HUMAN (old jar) | n/a | PASS* - a client without GI's channel was refused ("Channels [genshinstrument:main] rejected", missing-mod screen `g30.png`); old 5.x client not tried |
| 2.6 | Old 5.x **Fabric** client against new server: fails cleanly, no crash | HUMAN | - | n/a |

## 3. Multiplayer - dedicated server + 2 clients (A = Alice, B = Bob)

| # | Test | Kind | Fabric | Forge |
|---|---|---|---|---|
| 3.1 | Both clients join (Architectury networking, Forge handshake) | AUTO | PASS | PASS |
| 3.2 | A opens -> B sees A's playing pose | AUTO | PASS (`m02.png`) | PASS (`g50.png`) |
| 3.3 | Shared screen: B has the same instrument open, A plays -> foreign rings on B's screen within 5.5 blocks (`LOCAL_RANGE`) | AUTO-PARTIAL | PASS (`m07`, `m08`) | - |
| 3.4 | Foreign rings use foreign alpha (`NoteRing.isForeign`) | HUMAN (judge) | looks lighter (`m08`) | - |
| 3.5 | B hears A's notes; within 24 blocks (`PLAY_DISTANCE`) audible, beyond not; stereo only near (5.5) | HUMAN (sound; subtitles can help) | PASS measured (1.9 remote table): Mono/Mixed now fade out at 24 (Finding 11 fixed); not sent beyond 24; Stereo stays unattenuated by design | - |
| 3.6 | Foreign held notes (horn) start and stop on B's screen | AUTO-PARTIAL | PASS (`m17a/b`) | - |
| 3.7 | **Start-tracking:** B changes dimension and returns while A plays -> B sees A playing | AUTO | PASS (`m09.png`) | PASS (`g51.png`) |
| 3.8 | A stops while B is away; B returns -> A shown NOT playing | AUTO | PASS (`m12.png`) | PASS (A closed server-side by clearing the hand, `g53.png`) |
| 3.9 | A changes dimension with the instrument open, B loads A afterwards -> no stuck pose | AUTO | PASS (`m13a/c`, server NBT `InstrumentOpen: 0b`) | - |
| 3.10 | A opens far away (400 blocks, outside B's tracking), walks into range -> B sees A playing; no client errors | AUTO | PASS (`m14a/b`, logs clean) | - |
| 3.11 | Fabric: no NPE when the open-state packet arrives (mixin after spawn packet) | AUTO | PASS (no client errors) | n/a |
| 3.12 | B disconnects with the instrument open -> on rejoin it is closed | AUTO | PASS (killed client; NBT `InstrumentOpen: 0b`) | - |
| 3.13 | Held notes released when leaving a remote server | HUMAN (sound) | PASS own notes (1.9.8); PASS for listeners when the player quits or is killed (Finding 10 fixed) | - |
| 3.14 | Real multiplayer feel (latency, two people jamming) | HUMAN | - | - |

## 4. Compatibility and migration

| # | Test | Kind | Result |
|---|---|---|---|
| 4.1 | Load a world saved by the **old Forge** jar, on both new loaders; check the `InOffhand`/`IsOffhand` key (MIGRATION_PLAN open question) | HUMAN (old jars) | - |
| 4.2 | Load a world saved by the **old Fabric** jar, on both new loaders | HUMAN | - |
| 4.3 | EMI installed: its sounds register under `evenmoreinstruments:`; its blocks/looper work on both loaders | HUMAN | - |
| 4.4 | Horn GUI model with ModernFix (dynamic resources), Embeddium, ImmediatelyFast (Forge) | AUTO | PASS - see "Mod compatibility (Forge)" |
| 4.5 | Item tag names in a recipe viewer (EMI/JEI/REI) | HUMAN | - |
| 4.6 | Other GI addons still load (addon API changes in MIGRATION_PLAN) | HUMAN | - |

## Findings from the automated run

1. **Fabric dev `runServer` crashes on startup** (verified on the unmodified `fabric/build.gradle`):
   `Error parsing or using Mixin config genshinstrument.optional.mixins.json ... could not be read`.
   `fabric.mod.json` lists the client-only mixin config, which lives in the client resources, and
   Loom's split server run has only `main` on its classpath. Production jars merge both, so this is
   probably dev-only, but it blocks Phase 4 step 1 on Fabric. Possible fixes: move that mixin config
   (it can stay `"environment": "client"`) to `src/main/resources`, or add client resources to the
   server run. Workaround used in this run: launch the server with `fabric/build/resources/client` appended.
2. **Forge dev server crashed on first boot** in Forge's own code: `DedicatedServer.initServer` builds
   `LanServerPinger` (a client class) when `advertiseDedicatedServerToLan = true` (the default in
   `world/serverconfig/forge-server.toml`) -> `RuntimeDistCleaner: Attempted to load class ... for invalid dist`.
   Not GI. Booted fine with the option off. Forge 47.2.30 is outdated (47.4.28 out); worth checking
   whether a production 47.2.30 server hits it too.
3. **Forge Controls screen marks transpose keys red** when they share a key with an in-game binding,
   although the conflict context works in play. Forge 47.2.30's `KeyMapping.same()` falls back to plain
   key equality when the contexts do not conflict, so the marker ignores contexts. The pending-test
   expectation ("not flagged") cannot hold on this Forge - check the old 5.x Forge build to see whether it
   looked the same; if so, it is not a regression.
4. **ModMenu showed `\n` literally** in GI's description (Fabric). FIXED: `jsonExpandProps` in
   `multiloader-common.gradle` escaped newlines to `\\n` (a JSON backslash + `n`); now `\n`. Forge's
   `mods.toml` is expanded unescaped and still renders newlines.
5. Forge update check fails until `public/updates.json` is reachable at the `updateJSONURL`.
6. Resource-pack theme recolored notes and labels but sharps/flats kept the instrument's default colour
   (`g10.png`). FIXED: the built-in per-instrument `accidentals.png` are replaced by white
   `note/accidentals/{fill,outline}.png` layers tinted with the theme's `note` colours; an
   `accidentals.png` shipped by a pack or addon is still drawn as-is. Pressed-state colours were not
   captured in-game (synthetic key/mouse input did not press notes this run) - check by hand.
   Also: Loom's `remapJar` keeps entries of deleted resources in an existing output jar
   (`fabric/build/libs/*.jar` still held the removed textures until deleted) - build releases with `clean`.
7. Test-setup note: two Forge clients sharing one game directory corrupt each other's config files
   (Forge's config watcher reads half-written files and "corrects" them), which looked like GI#26
   regressing. With one client per directory GI#26 passes.

8. **MIDI device switching** (fixed in the MIDI run): `MidiController.unloadDevice()` closed the device
   but kept `info`, so turning MIDI off and on never reopened it (`isLoaded` stayed true) and a failed
   open was never retried; choosing None returned before unloading, so the old device kept playing;
   the device was saved as an index into a list that shifts when devices come and go (and when the
   built-ins are filtered). Now: unload clears all state, None unloads, a failed open unloads, the
   device is saved by name (`midi_device`, the legacy index is migrated once), the options screen
   labels come from its own device snapshot, and Java's Sequencer/Synthesizer are filtered out. The JDK
   side was checked and is safe: `MidiInDevice.implClose` stops, joins the reader thread, then closes
   the native handle (JDK 17 and 23); 40 rapid open/close switches outside the game were clean.
9. Observation (pre-existing, not fixed): after MIDI plays a sharp note the grid labels stay transposed
   (flats shown) until the next MIDI note, since transposition is only reset at the start of `onMidi`.
   The MIDI device button clips long ALSA names on the left (`10-midi-options.png`).

10. **FIXED - Held notes of a player who disconnects keep ringing for everyone else** (sound run, 1.9).
    Alice held a horn note and quit the server. Bob kept hearing it at full level for about 13 s, until the
    sound's own decay ran out (`gi-tests4/rec/t5-remote-horn-alice-leaves*.wav`). Releasing or closing the
    screen does release it remotely. `ServerEvents.onPlayerLeave` only calls `setInstrumentClosed`, and on
    the client foreign held sounds are only released by release packets (`ClientBridgeImpl` ->
    `HeldNoteSounds.release`). Nothing releases them for an initiator that is gone.
    - Fix: `ClientEvents` listens to `InstrumentOpenStateChangedEvent`. When another player's instrument
      closes on the client (the closed `NotifyInstrumentOpenPacket`, sent for every reason: screen
      closed, abrupt close, quit, death...), it calls `HeldNoteSounds.release(InitiatorID.fromEntity(player))`.
      The server sends that packet from `PLAYER_QUIT` before it removes the player entity, so the entity
      still resolves. The local player is skipped: its screen releases its own notes, and a late
      echo of its own close must not release notes from a reopened screen.
    - Verified (2 clients + dedicated server, horn held, `gi-tests5/rec/horn-alice-*.wav`): Alice quits
      after 3 s -> Bob's note fades out in about 2 s (silent 2 s after the quit), instead of about 13 s.
      Same when Alice's client is killed with `kill -9` (no release packets possible) at 8 blocks.
    - Left as is: a foreign note pressed on a *shared* screen stays drawn pressed when its player
      disconnects (visual only).
11. **FIXED (range) - Remote notes: audible range is 16 blocks, not 24, and Stereo ignores distance** (sound run, 1.9).
    - In Mono/Mixed, positional notes attenuate linearly and are silent from 16 blocks on (vanilla's default
      attenuation distance), although `PLAY_DISTANCE` sends them up to 24.
    - In Stereo, positional notes play at full level with no panning all the way to 24 blocks, because
      OpenAL neither attenuates nor spatialises multi-channel sources. This is what the Stereo tooltip's
      "stuck on 100%" means. Stereo sounds do follow the volume options.
    - Both are pre-existing design questions:
      - A range of 24 on the sound events (`attenuation_distance` or a fixed-range `SoundEvent`) would match
        `PLAY_DISTANCE`.
      - Stereo mode could fall back to mono beyond `LOCAL_RANGE`, like Mixed does.
      - The tooltip could say "always full volume regardless of distance".
    - Decision: notes should be heard over the whole send distance; Stereo stays as it is.
    - Fix: the client fades a positional sound out at its `Sound`'s `attenuation_distance` (from
      `sounds.json`, 16 by default). A `SoundEvent`'s fixed range only decides how far the *server*
      broadcasts a vanilla sound, which GI does not use, so `createFixedRangeEvent` would not help.
      `NoteSoundInstance` (positional notes, replacing `level.playLocalSound`) and `HeldNoteSoundInstance`
      override `resolve` to use a copy of the resolved `Sound` with `attenuation_distance` raised to
      `PLAY_DISTANCE` (24). This covers every GI and addon note sound, including resource-pack
      replacements; a longer range from `sounds.json` is kept. Non-positional notes (within
      `LOCAL_RANGE`) and Stereo are unchanged. Measured in the 1.9 tables above.
12. Observation: at `LOCAL_RANGE` (5.5) a remote note jumps from centred to hard-panned (opposite ear
    -41 dB) with no loudness step. This is intended, but worth hearing once.

13. **FIXED - An unplugged MIDI device did not reconnect** (root MIDI run). Unplugging the open device
    caused no error (Java's reader thread just blocks on the dead handle), but GI still counted it as
    listening. After plugging it back in, opening an instrument logged "not available" and did nothing:
    `loadByConfigs` only re-read the device list when it was empty, so it reconnected only after the MIDI
    options were opened (which re-reads the list) *and* an instrument was reopened. Worse, if the list was
    not re-read while the device was out, Java keeps the same `Info` and `MidiDevice` (it only rebuilds its
    list when the device count changes), and the `isTransmitting && same Info` early return kept the dead
    connection for good. Fix (`MidiController.loadByConfigs`): always re-read the device list, and always
    reopen the configured device - opening an instrument now reconnects a replugged device. Cost: an ALSA
    enumeration and a port close/reopen per instrument opened with MIDI enabled.

## Remaining HUMAN checklist (short)

Sound judgement, by ear only. The objective sound checks are done (1.9): channel types, volume, pitch,
velocity, every instrument, horn hold/release/close, leaving SP/servers, stop music, remote distances.
Left for the ear: timbre and tuning of every instrument (zither New C4 possibly about 40 cents sharp,
1.9.5), vintage normalisation, ukulele 3rd octave Chords/Treble, how the 5.5-block pan jump and the horn
release fade feel, and Finding 11's Stereo behaviour. MIDI hardware (playing a real keyboard, pedal); old Forge/Fabric
world save-compat; old 5.x client refusal; production `-server` jars on both loaders; EMI (sound
namespaces, block instruments, Fabric#6 block case); ModernFix/Embeddium/ImmediatelyFast; recipe-viewer
tag names; creative tab order vs. old Fabric build; horn mirroring between loaders; Nightwind Horn model
views; non-instrument poses; real multiplayer feel.

Not reached by automation this run, but automatable next time: Forge-side 1.2 for the other five
instruments, 1.3.x on Forge, drum label types (1.3.2/1.3.3), mouse-click notes, glorious-drum keys,
Fabric death test (1.5.7), Forge 3.3/3.6/3.9-3.12.

## How the automated in-game run was driven

Root MIDI / sound follow-up (2026-11-29): game windows on HDMI-A-2, workspace 2, opened without focus by a
temporary Lua window rule (`hyprctl keyword` does not work with the Lua config):
`hyprctl eval 'hl.window_rule({ name = "gi-test-mc", enabled = true, match = { class = "^Minecraft.*" }, workspace = "2 silent", no_initial_focus = true, suppress_event = "activate activatefocus fullscreen maximize" })'`,
disabled afterwards with `hl.window_rule({ name = "gi-test-mc", enabled = false })`. Everything was driven
through the FIFO driver (now also `optsopen`, `buttons`, `click N` on the current screen's buttons,
`midistate`, `midiopts`), audio recorded from the `gi_test` null sink. Root steps ran through `pkexec` as
timed scripts, with a second script driving the game in step with them.

Earlier runs:

Game windows on Hyprland workspace 22 (DP-4). Keys go to a window without focus via
`hyprctl dispatch 'hl.dsp.send_shortcut({ mods = "", key = "Q", window = "address:<addr>" })'`;
held keys via `hl.dsp.send_key_state({..., state = "down"/"up"})`. GUI clicks: `hl.dsp.cursor.move`, a
1px `ydotool mousemove` nudge, then `ydotool click 0x40` / `0x80` (press/release separately). Use/attack
were rebound to keypad 0/1 for the run; `pauseOnLostFocus:false`, master volume 0. Commands through
chat, a datapack (`/schedule function` for "remove from hand / teleport while the screen is open"),
and the dedicated server console. Two clients on one server: Fabric with `--username`, Forge through a
Gradle init script adding `--username` and a per-client `gameDirectory`. Forge ignores keys sent to an
unfocused window; Fabric mostly accepts them.

## Mod compatibility (Forge) - ModernFix, Embeddium, ImmediatelyFast

Run 2026-11-29 (automated, no human). Covers 4.4. Versions (latest Forge 1.20.1 builds on Modrinth that day, sha512-verified):
ModernFix `5.28.9+mc1.20.1`, Embeddium `0.3.31+mc1.20.1`, ImmediatelyFast `1.5.5+1.20.4-forge` (IF's only Forge line;
it lists 1.20-1.20.3), Architectury `9.2.14`, Forge `47.4.29`. GI = `forge/build/libs/genshinstrument-forge-1.20.1-5.2.jar`
(built from the 1.20.1 working tree incl. the uncommitted review queue).
Evidence: `/tmp/claude-1000/-home-stavlpc-IdeaProjects-Genshin-Instruments-Multiloader/f785f00a-da68-4af2-9d5a-df30c6f0a2b6/scratchpad/compat/`
(`shots/`, `run-*-latest.log`; temporary).

**How it was run.** Production client, not `runClient`: Forge installer `--installClient` into a scratch dir, launched
from the version JSONs (`bin/mkcmd.py`, `bin/prod.sh`), own game dir, `--quickPlaySingleplayer` on a copy of
`forge/run/saves/New World`. Driven by a Forge port of the FIFO test driver, reobfuscated to SRG with moddev's
`obfuscation.reobfuscate` from a Gradle init script (`bin/compat.init.gradle`; no repo files touched).
- Dev `runClient` with the three mods (`modRuntimeOnly`) is **not possible** with ImmediatelyFast: (1) its nested
  `Reflect-1.6.2.jar` has Java 21 classes the dev remapper's ASM rejects ("Unsupported class file major version 65");
  (2) after stripping that, IF's mixins target SRG names without a refmap ("No refMap loaded", `MixinDrawContext`
  -> `m_285795_`), so they cannot apply in a mojmap dev runtime. Dev-env limitation of IF, not a GI issue.
  ModernFix and Embeddium got past mixin loading in dev.
- A fresh config shows two load warnings before the title screen (blocks quick-play once): ModernFix's
  "FerriteCore is not installed" and my driver jar's missing `pack.mcmeta`. Neither is GI's.

| Check | Result |
|---|---|
| Boot with all three (+ Architectury, GI) | PASS - reaches the world; ModernFix "Game took ~10.9 seconds to start" |
| GI warnings/errors in the log | PASS - only the existing `nightwind_neck_dec 8x8 limits mip level` sprite warning (also without the mods) |
| Consent screen | PASS (shown once on fresh config, "Acknowledge" works) |
| All 7 instrument screens open and render (rings, clefs, labels, ukulele chord row, drum layouts, horn) | PASS - same as the earlier runs' screenshots (`shots/m1.png`, `shots/m2.png`) |
| Note press visual (fill + ring) | PASS - `shots/32-mods-lyre-{s,d,f}-burst.png`; A/B without the mods identical (`31-nomods-lyre-burst.png`). The ring lasts ~1 frame at 0.1 s, so single screenshots miss it |
| Hotbar GUI models of all 7 items, first-person Nightwind Horn | PASS (`shots/02-world-horn-held.png`) |
| Nightwind Horn held note: fill while held, repeating ring, back to normal on release | PASS (`shots/40-horn-*.png`, crop `m6.png`) |
| Third-person playing pose (front/back) + Horn in-hand model | PASS (`shots/44-horn-3p-front-hidden.png`, `45-...back-hidden.png`) |
| Instrument options screen | PASS - same layout as the earlier run (`shots/50-options.png`) |
| F3+T (`Minecraft.reloadResourcePacks`) | PASS - all 7 GI styles reloaded ("Loaded and cached instrument style"), no new warnings, zither renders after (`51-zither-after-reload.png`) |
| Note sound (captured on the `gi_test` null sink) | PASS - 3 lyre taps peak -22/-23/-25 dBFS with decay; horn held note sustains ~-26 dBFS for the hold (`rec/notes2.wav`). Note: GI plays on RECORDS |
| Dedicated server: Forge 47.4.29 + ModernFix + Architectury + GI (main jar) | PASS - `Done (1.775s)`, GI's C2S packets register, the 2 load warnings are ModernFix's (`no_ferritecore`, `perf_mod_warning`); `/stop` clean |

Not covered: multiplayer with these mods on both sides (client was singleplayer), MIDI, the other loaders' perf mods
(Sodium etc. on Fabric), Embeddium/IF option toggles (defaults only), the `-server` jar.

Audio note for future runs: the production client's bundled LWJGL OpenAL picks the JACK backend here and fails
("Audio device was lost!" reset loop that also stalls quick-play); with `ALSOFT_DRIVERS=pulse` it fails to open.
Using the system OpenAL Soft 1.25 (`-Dorg.lwjgl.openal.libname=/usr/lib/libopenal.so.1`) with `PIPEWIRE_NODE=gi_test`
works; the log then names the default device, but the stream's `target.object` is `gi_test` (check with
`pactl list sink-inputs` before raising the volume).

## Screen refactor (2026-12-04)

Automated run on branch `screen-refactor` @ 2e16519 (same tree as `1.20.1` @ 0fea517, "split InstrumentScreen
into components"). No human input. Evidence (screenshots, driver logs, client logs) in
`/tmp/claude-1000/gi-tests-refactor/`.

| Check | Loader | Result |
|---|---|---|
| 1. All 7 instruments open, layout, note count, keys, sounds, theme colours | Fabric | PASS |
| 1. Same | Forge | PASS |
| 1. Grid label types (incl. accidentals ♯/♭ glyphs, vintage E/B flats), drum and djem djem label types | Fabric | PASS |
| 1. Grid label types (NOTE_NAME, DO_RE_MI, FIXED_ABC, NONE, KEYBOARD_LAYOUT) | Forge | PASS |
| 2. Keyboard + mouse taps: one press animation, one NoteRing, one sound | Fabric, Forge | PASS |
| 2. Transposition (Right/Left Alt = ±1, labels, reset on release) | Fabric, Forge | PASS |
| 2. Initial pitch/volume from config; zither OLD/NEW; ukulele CHORDS/TREBLE | Fabric (all), Forge (pitch/volume/zither) | PASS |
| 3. Horn: held press, single NoteRing then HeldNoteRings, sound release, close-while-holding releases | Fabric, Forge | PASS |
| 3. Horn: note size after release | Fabric, Forge | **FAIL A** |
| 3. Horn: hide UI while held, release hidden, show UI | Fabric, Forge | **FAIL B** |
| 3. Horn: press hidden, show, release | Fabric | PASS (note not shown pressed after showing, minor) |
| 4. Glorious drum keys S/K/A/L | Fabric, Forge | PASS |
| 4. Drum MIDI per dominant type (BOTH 38-59 don / 60-79 ka, DON 38-62, KA 55-79, L/R alternate, out of range ignored) | Fabric (real MIDI device), Forge (injected events) | PASS |
| 4. MIDI on a grid instrument (lyre 48/60/72 → rows, 61 → transposed +1); horn MIDI hold/release | Fabric, Forge | PASS (horn shows FAIL A) |
| 5. Shared screen: taps from another player (foreign press, one ring, sound) | Fabric, 2 clients + dedicated server | PASS |
| 5. Shared screen: held notes from another player, overlap both orders | Fabric | PASS (FAIL A; duplicate ring, see oddity 1) |
| 5. Other player disconnects mid-hold | Fabric | Sound PASS; note stays pressed (known open issue) |
| 6. Every options screen, live apply + save, MIDI options, drum MIDI options | Fabric | PASS |
| 6. Options screens | Forge | NOT RUN (Forge scope was groups 1-4) |
| 7. `./gradlew :fabric:runGametest` | Fabric | PASS (10/10) |

### Findings

**FAIL A - held note stays shrunk after release (regression).** Hold any horn note (keys, mouse, MIDI or
another player's), release: the release spring goes 43→47 (local) / →50 (foreign), then snaps back to 43
and stays smaller than its neighbours until the screen is reopened. Cause: `HeldNoteAnimationController`
never clears `releasing`; `stop()` → `AnimationController.stop()` → `resetAnimation()` → `if (releasing)
shrink()`. The old code flipped `holding` in `stop()`. Also, a local `playRelease` sets
`foreign = !isForeign` unconditionally, so a local release plays the smaller foreign spring
(targetValue/1.75) and the note keeps `foreign=true` afterwards.

**FAIL B - release while UI hidden leaves the note held forever (regression).** Hold a horn note, click
the eye (hide), release the key, click the eye again: the note is still pressed/held and spawns a
HeldNoteRing every ~4 ticks until the screen is reopened, although the key is up and the sound released.
Cause: `NoteButton.playNoteAnimation`/`playReleaseAnimation` return early on `!instrumentRenders()`, so
`HeldNoteAnimationController` (held flag, pressed counter) never sees the release. The old
`IHoldableNoteButton` updated them regardless of visibility.

**Oddities (pre-existing, not from the refactor):**
1. On a shared screen, another player's held press gives two foreign NoteRings:
   `ClientBridgeImpl.playFromServer(HeldNoteSound...)` fires `HeldNoteSoundPlayedEvent` twice for other
   players (with entity, then level-only), so `SharedScreen.play`/`release` run twice and the press counter
   goes +2/-2. Addons also get duplicate events. Taps fire once.
2. Disconnect mid-hold: the other client's sound stops (`onOpenStateChanged` releases it), but the note
   stays pressed and keeps spawning HeldNoteRings as the client's own (foreign=false) note.
   `HeldNotes.releaseForeign` seems not to clear it.
3. Accepting the consent screen closes the instrument instead of returning to it (`removed()` notifies
   close when the consent screen replaces it).
4. Ukulele TREBLE top-right note is named "G" (from the G7 chord slot).
5. "Dominant Drum Type: don" is lowercase; "Both" is capitalised.
6. `AbstractInstrumentOptionsScreen.saveOptions()` calls `set()` for every option back to back, and each
   one autosaves. When the test harness did this, the NightConfig file watcher read a half-written file and
   reset every key, consent included. This was not reproduced through the UI, but it is a risk.
7. Fabric dev `runServer` still needs the client resources (Finding 1).
8. Clefs are clipped in a small window (same layout as before; not an issue).

**Not tested:** Forge groups 5-7 (out of scope); Forge MIDI used events injected into `MidiEvent.EVENT`
instead of a device; `snd-virmidi` not used (Fabric used a user-space aseqdump bridge instead); the
"out of 5.5 blocks" shared-screen check.

### How it was driven (`tools/test-driver/`, uncommitted)

- `build.sh` builds the `gidriver` client mod (Fabric + Forge jars) and copies it to `fabric/run/mods` and
  `forge/run/mods`. The classpaths come from `dump.init.gradle` (`giDump`).
- The driver reads commands from `<rundir>/gidriver.fifo` and logs to `<rundir>/gidriver.out`. Send commands
  with `send.sh <rundir> "cmd ..." "kd z" "sleep 200" ...`. Commands are listed in `core/gidriver/Driver.java`
  (`state`, `sample on`, `sounds`, `kd/ku`, `nmd/nmu`, `cfg`, `midi on/off`, `shot`, `world`, `join`, ...).
- Clients: capture argv once from `/proc/<pid>/cmdline` of a Gradle launch. Then use
  `start-client.sh -w 2 <argv> <rundir> <log>`, which spawns via `hl.exec_cmd` on workspace 2 silent, with
  no initial focus (`-w` is optional).
  - Forge only: add `-Dorg.lwjgl.openal.libname=/usr/lib/libopenal.so.1`. Without it the Gradle-launched
    client loses its audio device.
  - Forge only: `launch-java.sh` exports `MOD_CLASSES`. Without it GI is not loaded.
- Audio: PipeWire null sink `gi_test`, with `PIPEWIRE_NODE=gi_test` on the game only. Unload the sink
  afterwards.
- MIDI on Fabric: `BridgeProvider` (in the Fabric jar) exposes `aseqdump -p 14:0` as a Java Sound device.
  Feed it with `aplaymidi -p 14:0` files from `mkmid.py`.
- Config changes need to be ≥1.2 s apart (NightConfig autosave race, see oddity 6).
