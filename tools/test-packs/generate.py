# /// script
# requires-python = ">=3.10"
# dependencies = ["pillow"]
# ///
"""Generates GI's test resource packs into the folder this script lives in.

Run from the repo root:

    uv run --script tools/test-packs/generate.py [--ref <git ref>] [--out <dir>]

Textures come from the checkout's working tree, or from a git ref with --ref (they are identical on
every version branch). English strings are the union of en_us.json over the version branches that
exist locally, so the lang pack covers keys that only some branches have.
"""

import argparse
import colorsys
import io
import json
import shutil
import subprocess
import sys
from pathlib import Path

from PIL import Image

HERE = Path(__file__).resolve().parent
ASSETS_REL = "common/src/main/resources/assets/genshinstrument"
GUI_ROOT = "textures/gui/genshinstrument"
VERSION_BRANCHES = ["1.20.1", "1.21.1", "1.21.11", "26.2", "26.3", "26.4"]

INSTRUMENTS = [
    "windsong_lyre", "vintage_lyre", "floral_zither", "glorious_drum",
    "djem_djem_drum", "nightwind_horn", "ukulele",
]

# pack_format 15 + supported_formats: read by 1.20.1 to 1.21.8.
# min_format/max_format: read from 1.21.9 on; since the range dips below resource format 65,
# pack_format and supported_formats must stay, with supported_formats matching min/max.
MCMETA_RANGE = (15, 999)

# Tint pack: one colour per property, the same for every instrument.
TINT = {
    "note": {"released": [255, 0, 0], "pressed": [255, 255, 0]},  # red, yellow
    "label": {"released": [40, 90, 255], "pressed": [0, 255, 255]},  # blue, cyan
    "note_ring": [255, 0, 255],  # magenta
}
TINT_UKULELE = {
    "note": {"released": [140, 0, 255], "pressed": [255, 255, 255]},  # purple, white
    "label": {"released": [0, 255, 0], "pressed": [255, 140, 0]},  # green, orange
}

# Global pack: a second, different set, so a screenshot tells global from per-instrument styles.
GLOBAL = {
    "note": {"released": [0, 140, 0], "pressed": [170, 255, 0]},  # dark green, lime
    "label": {"released": [255, 140, 0], "pressed": [255, 105, 180]},  # orange, pink
    "note_ring": [140, 0, 255],  # purple
    "ukulele": {
        "note": {"released": [255, 255, 255], "pressed": [0, 0, 0]},
        "label": {"released": [165, 90, 40], "pressed": [255, 215, 0]},  # brown, gold
    },
}
GLOBAL_ACCIDENTAL_RELEASED = ((255, 140, 0), (0, 0, 0))  # fill orange, outline black
GLOBAL_ACCIDENTAL_PRESSED = ((0, 0, 0), (255, 140, 0))  # fill black, outline orange


def write_json(path: Path, data) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=4) + "\n", encoding="utf-8")


class Source:
    """Reads GI's assets from a repo's working tree, or from a git ref."""

    def __init__(self, repo: Path, ref: str | None):
        self.repo, self.ref = repo, ref

    def git(self, *args: str) -> subprocess.CompletedProcess:
        return subprocess.run(["git", "-C", str(self.repo), *args], capture_output=True)

    def read(self, rel: str) -> bytes:
        if self.ref is None:
            return (self.repo / ASSETS_REL / rel).read_bytes()
        shown = self.git("show", f"{self.ref}:{ASSETS_REL}/{rel}")
        if shown.returncode != 0:
            sys.exit(shown.stderr.decode())
        return shown.stdout

    def textures(self) -> list[str]:
        """Every PNG under textures/, relative to it."""
        if self.ref is None:
            root = self.repo / ASSETS_REL / "textures"
            return sorted(p.relative_to(root).as_posix() for p in root.rglob("*.png"))
        listed = self.git("ls-tree", "-r", "--name-only", self.ref, f"{ASSETS_REL}/textures/")
        prefix = f"{ASSETS_REL}/textures/"
        return sorted(line[len(prefix):] for line in listed.stdout.decode().splitlines()
                      if line.endswith(".png"))


SRC: Source
OUT: Path


def new_pack(name: str, description: str) -> Path:
    root = OUT / name
    if root.exists():
        shutil.rmtree(root)
    lo, hi = MCMETA_RANGE
    write_json(root / "pack.mcmeta", {"pack": {
        "description": description,
        "pack_format": lo,
        "supported_formats": [lo, hi],
        "min_format": lo,
        "max_format": hi,
    }})
    return root / "assets" / "genshinstrument"


def style_path(assets: Path, instrument: str) -> Path:
    return assets / GUI_ROOT / "instrument" / instrument / "instrument_style.json"


# --- image transforms -------------------------------------------------------

def load(rel: str) -> Image.Image:
    return Image.open(io.BytesIO(SRC.read("textures/" + rel))).convert("RGBA")


def pixels(img: Image.Image) -> list[tuple[int, int, int, int]]:
    raw = img.tobytes()
    return [tuple(raw[i:i + 4]) for i in range(0, len(raw), 4)]


def saturation(img: Image.Image) -> int:
    px = [c for c in pixels(img) if c[3] > 0]
    return max((max(c[:3]) - min(c[:3]) for c in px), default=0)


def hue_shift(img: Image.Image, turn: float) -> Image.Image:
    out = img.copy()
    data = []
    for r, g, b, a in pixels(img):
        h, s, v = colorsys.rgb_to_hsv(r / 255, g / 255, b / 255)
        r2, g2, b2 = colorsys.hsv_to_rgb((h + turn) % 1, s, v)
        data.append((round(r2 * 255), round(g2 * 255), round(b2 * 255), a))
    out.putdata(data)
    return out


def darken_where(img: Image.Image, pick) -> Image.Image:
    """Darkens the pixels for which pick(x, y) holds to 40%, keeping alpha."""
    out = img.copy()
    px = out.load()
    for y in range(out.height):
        for x in range(out.width):
            if pick(x, y):
                r, g, b, a = px[x, y]
                px[x, y] = (r * 2 // 5, g * 2 // 5, b * 2 // 5, a)
    return out


def sprite_variant(img: Image.Image) -> Image.Image:
    """Sprite pack marker: a checkerboard, plus a half-turn of hue on coloured textures.

    Many GI textures are white and tinted by the theme, so the marker must not depend on colour:
    the checkerboard shows through any tint.
    """
    if saturation(img) > 40:
        img = hue_shift(img, 0.5)
    return darken_where(img, lambda x, y: (x + y) % 2 == 1)


def global_variant(img: Image.Image) -> Image.Image:
    """Global pack marker: horizontal stripes, plus a third of a turn of hue."""
    return darken_where(hue_shift(img, 1 / 3), lambda x, y: y % 2 == 1)


def accidentals_sheet() -> Image.Image:
    """An accidentals.png drawn from the fill and outline layers: released row on top, pressed below."""
    fill, outline = load("gui/genshinstrument/note/accidentals/fill.png"), load(
        "gui/genshinstrument/note/accidentals/outline.png")
    out = Image.new("RGBA", fill.size, (0, 0, 0, 0))
    half = fill.height // 2
    for y in range(fill.height):
        fill_rgb, outline_rgb = GLOBAL_ACCIDENTAL_RELEASED if y < half else GLOBAL_ACCIDENTAL_PRESSED
        for x in range(fill.width):
            o, f = outline.getpixel((x, y)), fill.getpixel((x, y))
            if f[3] > 0:
                out.putpixel((x, y), (*fill_rgb, f[3]))
            elif o[3] > 0:
                out.putpixel((x, y), (*outline_rgb, o[3]))
    return out


def save(img: Image.Image, path: Path) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    img.save(path)


# --- packs ------------------------------------------------------------------

def tint_pack() -> None:
    assets = new_pack("gi-test-tint", "GI test: every theme colour, one loud colour per property")
    for instrument in INSTRUMENTS:
        style = dict(TINT)
        if instrument == "ukulele":
            style["ukulele"] = TINT_UKULELE
        write_json(style_path(assets, instrument), style)


def sprite_pack() -> None:
    assets = new_pack("gi-test-sprites", "GI test: every GI texture checkered (coloured ones hue-inverted)")
    for rel in SRC.textures():
        save(sprite_variant(load(rel)), assets / "textures" / rel)


def global_pack() -> None:
    assets = new_pack("gi-test-global", "GI test: is_global_pack, one style and note set for every instrument")
    gui = assets / GUI_ROOT
    write_json(gui / "instruments.meta.json", {"is_global_pack": True})
    glob = gui / "instrument" / "global"
    write_json(glob / "instrument_style.json", GLOBAL)
    for state in ("released", "pressed", "hovered"):
        save(global_variant(load(f"gui/genshinstrument/instrument/windsong_lyre/note/note/{state}.png")),
             glob / "note" / "note" / f"{state}.png")
        save(global_variant(load(f"gui/genshinstrument/instrument/ukulele/note/note/top_{state}.png")),
             glob / "note" / "note" / f"top_{state}.png")
    save(accidentals_sheet(), glob / "note" / "accidentals.png")
    save(global_variant(load("gui/genshinstrument/instrument/ukulele/background/clef/chord.png")),
         glob / "background" / "clef" / "chord.png")


def lang_pack() -> None:
    assets = new_pack("gi-test-lang", "GI test: every GI English string prefixed with [T]")
    strings = {}
    rel = f"{ASSETS_REL}/lang/en_us.json"
    for branch in VERSION_BRANCHES:
        shown = SRC.git("show", f"{branch}:{rel}")
        if shown.returncode == 0:
            strings.update(json.loads(shown.stdout))
        else:
            print(f"lang: no branch {branch}, skipped", file=sys.stderr)
    strings.update(json.loads(SRC.read("lang/en_us.json")))
    write_json(assets / "lang" / "en_us.json", {k: "[T] " + v for k, v in sorted(strings.items())})


def sounds_pack() -> None:
    assets = new_pack("gi-test-sounds", "GI test: the Glorious Drum plays note block bells")
    bell = {"name": "minecraft:block.note_block.bell", "type": "event"}
    write_json(assets / "sounds.json", {
        event: {"replace": True, "sounds": [bell]}
        for event in ("glorious_drum_don", "glorious_drum_ka", "glorious_drum_ka_stereo")
    })


def main() -> None:
    global SRC, OUT
    parser = argparse.ArgumentParser(description="Generates GI's test resource packs.")
    parser.add_argument("--repo", type=Path, default=HERE.parent.parent, help="GI checkout (default: this repo)")
    parser.add_argument("--ref", help="read assets from this git ref instead of the working tree")
    parser.add_argument("--out", type=Path, default=HERE, help="where to write the packs (default: next to this script)")
    args = parser.parse_args()
    SRC, OUT = Source(args.repo.resolve(), args.ref), args.out.resolve()

    for build in (tint_pack, sprite_pack, global_pack, lang_pack, sounds_pack):
        build()
    print(f"Packs written to {OUT}")


if __name__ == "__main__":
    main()
