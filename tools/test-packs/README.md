# Test resource packs

Resource packs that check that everything a resource pack can theme in GI responds to one. Each pack makes
its changes loud and easy to tell apart, so a screenshot shows which property or texture failed. They are for
the in-game checks in `docs/IN_GAME_TESTS.md` (1.7 and the rendering checks) and for theme checks on a version
port (`docs/PORT_TESTING.md`).

The same packs work on every version branch (1.20.1, 1.21.1, 1.21.11, 26.2, 26.3, 26.4): GI reads the same
paths and properties on all of them, and its textures are byte-identical.

## Packs

| Pack | Changes | Checks |
|---|---|---|
| `gi-test-tint` | Every colour property of every instrument's `instrument_style.json` | 1.7.1, 1.7.2, 1.7.5, 1.2.1 (rings), 3.4 (foreign rings) |
| `gi-test-sprites` | Every GI texture: GUI, icons, items | 1.6.4, 1.6.5 |
| `gi-test-global` | `is_global_pack`: one style and note set for all instruments, a global `accidentals.png` | 1.7.4 (stands in for global third-party packs) |
| `gi-test-lang` | Every GI English string, prefixed with `[T] ` | 1.1 (menus), 1.3 (options) |
| `gi-test-sounds` | The Glorious Drum's sounds | Resource-pack sound overrides |

`gi-test-tint` and `gi-test-sprites` can be enabled together (tint above or below sprites makes no difference;
they touch different files), and `gi-test-lang` and `gi-test-sounds` touch nothing the others do. Enable
`gi-test-global` without `gi-test-tint`: its global switch makes every instrument ignore the tint pack's styles.

Which packs a port needs is in `docs/PORT_TESTING.md` (section 3, "Themes and resource packs"): `gi-test-tint`
and `gi-test-sprites` on every port, the others only when the port touches what they test.

Theme fallbacks (`note_ring` to `label.released`, pressed colours to the defaults), the removed legacy format
and malformed styles are GI-only logic, covered by `InstrumentThemeLoaderTest` (`common/src/test`) rather than
by packs. A broken player pack is the player's problem: GI's job is only to log a warning that the style was
skipped or ignored, then move on.

## Installing

Copy the pack folders into the client's run dir:

```sh
cp -r tools/test-packs/gi-test-* fabric/run/resourcepacks/     # or neoforge/run/ (forge/run/ on 1.20.1)
```

Enable a pack either in Options > Resource Packs (this puts it on top) or in the run dir's `options.txt`
before the client starts. In `options.txt` the test pack must come after the loader's mod resources, or GI's
own assets override it:

```
resourcePacks:["vanilla","mod_resources","file/gi-test-tint"]    # NeoForge, Forge (1.20.1)
resourcePacks:["file/gi-test-tint"]                               # Fabric
```

On Fabric the pack's entry alone has been enough in earlier runs. If GI's own colours still win, start the
client once, then move the test pack after the entries the game wrote into `resourcePacks`.

With the test driver, `reload` reloads resources like F3+T. GI resolves an instrument screen's textures when
the screen opens, so after enabling, disabling or reloading a pack, close the instrument and open it again.

To judge rings and pressed notes from the driver's `shot` on hidden workspace 8, set `enableVsync:false` and
`inactivityFpsLimit:"minimized"` in `options.txt` (the option exists from 1.21.2; see `tools/test-driver/`).
Then `shot` returns live frames, and bursts 120 ms apart catch rings; without them the frames are stale.

Remove the packs from `resourcepacks/` and `options.txt` after the run, so normal dev runs don't load them.

### Pack format

Every `pack.mcmeta` declares `pack_format` 15 with `supported_formats` [15, 999] (read by 1.20.1 up to 1.21.8)
and `min_format` 15 / `max_format` 999 (read from 1.21.9 on; since the range reaches below resource format 65,
those versions also require `pack_format` and a matching `supported_formats`). This should list the packs as
compatible on every branch. If a branch's pack list still marks a pack in red as made for another version,
that is expected and harmless: the pack loads and works.

## Colour map

The colours are the same for every instrument.

| Property | `gi-test-tint` | `gi-test-global` |
|---|---|---|
| `note.released`: note symbol, accidental fill (released) and outline (pressed) | red `255 0 0` | dark green `0 140 0` |
| `note.pressed`: note symbol, accidental fill (pressed) and outline (released) | yellow `255 255 0` | lime `170 255 0` |
| `label.released`: key label text on the note | blue `40 90 255` | orange `255 140 0` |
| `label.pressed` | cyan `0 255 255` | pink `255 105 180` |
| `note_ring` | magenta `255 0 255` | purple `140 0 255` |
| `ukulele.label.released`: Ukulele chord row, chord name and label | green `0 255 0` | brown `165 90 40` |
| `ukulele.label.pressed` | orange `255 140 0` | gold `255 215 0` |
| `ukulele.note.released` / `.pressed` | purple / white | white / black |

The note symbol is the letter or drum glyph inside the note (`note/label/...` textures). The note button behind
it (`note/note/*.png`) is not tinted. Labels follow the label type option; the default (keyboard layout) shows
them. `ukulele.note.*` has nothing visible to colour: the chord row draws its chord names in the label colour
and has no accidentals.

## What each pack checks

The Nightwind Horn is the easiest place to see pressed colours and rings: a held note stays pressed and repeats
its ring. A tapped note's ring lasts a few frames, so single screenshots of the other instruments often miss it.
To see accidentals on the Vintage Lyre, turn off "normalize" first (driver: `cfg NORMALIZE_VINTAGE_LYRE false`),
then reopen the lyre. The driver's `cfg` doesn't save the file: on Fabric the value was back to true after a
restart; send `cfgsave` to keep it.

### gi-test-tint

1. Enable the pack and open each of the 7 instruments.
2. Look at the released notes, then hold a Nightwind Horn note and look at it pressed.
3. On the Vintage Lyre with normalize off, look at the flats released and pressed.
4. On the Ukulele (default chord mode), look at the chord row.
5. With a second client on a dedicated server, play a note on the same instrument and look at the foreign ring.
6. Disable the pack, reload, reopen an instrument; enable it, reload, reopen.

You should see: red note symbols and blue labels on every instrument; on the held horn note a yellow symbol,
cyan label and magenta rings; red flats with a yellow outline, turning yellow with a red outline when pressed;
green chord names on the Ukulele's chord row, orange when pressed; magenta foreign rings, fainter (more
transparent) than your own; the foreign note keeps its released colours (red symbol, blue label) on the hovered
button texture.
At startup only the Ukulele's style loads; the others load the first time their instrument opens. Once all 7
have been opened, each reload logs "Loaded and cached instrument style" 7 times. Step 6 switches between GI's
colours and the test colours.

Failure: any instrument in its own colours (its style was not read or not applied), a property in GI's colour
while the others are loud (that property is broken: the colour map says which), black or default-coloured
rings, accidentals in the instrument's old colours (the fill/outline tint is broken), or colours that don't
change on reload.

### gi-test-sprites

Every GI texture is replaced by a checkered copy: every other pixel is darkened. Coloured textures are also
hue-inverted (orange drum notes turn blue, the items change colour). The checkering survives tinting, so tinted
textures (note symbols, ring, clefs, staff, accidental layers) stay checkered in the theme's colour.

1. Enable the pack, open each instrument and its options screen, hold a horn note, look at the Ukulele chord
   row and the Vintage Lyre's flats (normalize off).
2. Look at the hotbar and the creative tab with all 7 instruments; hold the Nightwind Horn in third person and
   play it (3D and "played" models).

You should see checkering on: note buttons (released, hovered, pressed; the Ukulele's chord-row variants),
note symbols, drum glyphs, rings, accidentals, the treble/alto/bass clefs, the staff lines, the Ukulele's chord
clef, the visibility and transpose icons, the 7 item icons and the horn's 3D model.

The note under the mouse cursor (the screen centre, `R`, when the screen opens) shows the hovered texture, whose
border looks like a faint ring. It is not a note ring.

Failure: any of those drawn smooth, in GI's original look. That texture is loaded from a path the pack doesn't
override (a path changed, or the texture is no longer read through the resource manager).
The pack also replaces `instrument/ukulele/background/clef/alto.png` and `treble.png`, which GI doesn't draw
(the Ukulele uses the shared clefs); no change there is expected.

### gi-test-global

`instruments.meta.json` sets `is_global_pack`, so every instrument reads its style and note textures from
`instrument/global/`, except the drum glyphs, which always come from the drum's own folder.

1. Enable the pack, reload, and open each instrument.
2. Hold a horn note; look at the Vintage Lyre's flats (normalize off) and the Ukulele chord row.

You should see: on every instrument, including the drums, the same striped note buttons (horizontal stripes,
unlike the sprite pack's checkering; released ones stay white/grey, since GI's are near-white; the hue shift
shows on pressed notes, which turn purple, and on the Ukulele's chord row, which is pink) and the global
colours from the colour map; flats drawn from the pack's `accidentals.png` (orange with a black outline, black
with an orange outline when pressed), not tinted; a striped chord clef and striped chord-row buttons on the
Ukulele. The drum glyphs keep their shape, in the global colours. The log has "Instrument global themes
enabled; loading all instrument resources from genshinstrument:textures/gui/genshinstrument/instrument/global",
then two "Loaded and cached instrument style" lines at first (the Ukulele at startup, then the first instrument
opened) and "Loaded instrument style from already cached" for the other five; after a
reload, one "Loaded and cached" and six "already cached".

Failure: an instrument with its own note buttons or colours (it ignores the global switch), missing or purple
and black textures (a global path is built wrong), tinted red/green accidentals instead of the sheet
(`accidentals.png` in the global folder isn't found).

### gi-test-lang

1. Enable the pack. Open the creative tab, an instrument, its options screen, the MIDI options, GI's config
   screen (driver `modcfg` from 1.21.11; on older branches open it from the mod list), Controls > Key Binds,
   and hover the transpose button.

You should see `[T] ` before every GI text: item names, the creative tab, buttons, option names and values,
the key category and key names, the transpose hint, the disclaimer screen. The pack has the keys of every
branch (the key category is `genshinstrument.keymaps` up to 1.21.1 and `key.category.genshinstrument.keymaps`
from 1.21.11); the other branch's keys do nothing.

Failure: GI text without the prefix (a hardcoded string or a misspelled key), or a raw key
(`genshinstrument.…`) on screen.

### gi-test-sounds

The Glorious Drum's three sound events (`glorious_drum_don`, `glorious_drum_ka`, `glorious_drum_ka_stereo`)
are replaced by the note block bell.

1. Enable the pack, play the drum's don and ka notes (game audio on the `gi_test` sink, see
   `tools/test-driver/`).

You should hear bells instead of drums; the other instruments sound normal. Unattended runs can't listen:
record `gi_test.monitor` with `parecord` and compare. With the pack the hits are tonal (about 1480 Hz); without
it they are broadband drum hits.

Failure: drum sounds (GI's sound events don't go through `sounds.json` resolution), or silence (the
replacement event isn't resolved).

## Not covered

Block and item models, the Nightwind Horn's model JSONs, the 1.21.11+ item model definitions (`items/*.json`)
and other languages. A pack can override them like any mod's, and nothing in GI reads them specially.

The note-grid background colour (white at 60%) and the options screen are not themeable; the options screen
uses vanilla widgets.

## Regenerating

`generate.py` writes every pack into this folder, replacing the pack folders. It needs Python 3.10+ and Pillow;
with `uv` it fetches Pillow itself:

```sh
uv run --script tools/test-packs/generate.py
```

It reads textures from the working tree (`--ref <branch>` reads them from a git ref instead) and builds the lang
pack from `en_us.json` on every version branch that exists locally. The colours, the broken JSONs and the
`pack.mcmeta` range are constants at the top of the script.
