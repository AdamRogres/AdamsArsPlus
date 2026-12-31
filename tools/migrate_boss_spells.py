"""Python 3.9+. Run without options to preview, --write to update the boss list,
or --spell STRING (or --spell - for stdin) to print one corrected spell."""
import argparse
import base64
import gzip
import json
from pathlib import Path
import re
import sys
import tempfile

ROOT = Path(__file__).resolve().parents[1]
DEFAULT = ROOT / "src/main/resources/data/adamsarsplus/boss_spells/boss_spell_list.json"
# Freeze the old IDs so future additions cannot redirect unrelated Ars glyphs.
PATHS = """
glyph_accelerate_three
glyph_accelerate_two
glyph_amplify_three
glyph_amplify_two
glyph_aoe_three
glyph_aoe_two
glyph_dampen_three
glyph_dampen_two
glyph_durationdown_three
glyph_durationdown_two
glyph_effectannihilate
glyph_effectblueflame
glyph_effectconjurearrow
glyph_effectconjureblade
glyph_effectdismantle
glyph_effectdivinesmite
glyph_effectdomain
glyph_effecteruption
glyph_effectfracture
glyph_effecticeburst
glyph_effectlimitless
glyph_effectmeteorswarm
glyph_effectraiseearth
glyph_effectsimpledomain
glyph_effectsoulrime
glyph_effectsummonundead_m
glyph_effectswaptarget
glyph_effecttenshadows
glyph_extendtime_three
glyph_extendtime_two
glyph_filternotself
glyph_lesser_aoe
glyph_methoddetonate
glyph_open_domain
glyph_propdetonate
glyph_spellefficiency
""".split()
RENAMES = {"ars_nouveau:" + p: "adamsarsplus:" + p for p in PATHS}


def decode(value):
    return json.loads(gzip.decompress(base64.b64decode(value, validate=True)))


def convert(value):
    if not value.strip():
        return value, 0
    data = decode(value)
    recipe = data["recipe"]
    if not isinstance(recipe, list) or not all(isinstance(g, str) for g in recipe):
        raise ValueError("Expected a list of glyph IDs")
    count = sum(g in RENAMES for g in recipe)
    if not count:
        return value, 0
    data["recipe"] = [RENAMES.get(g, g) for g in recipe]
    raw = json.dumps(data, ensure_ascii=False, separators=(",", ":"), allow_nan=False).encode()
    result = base64.b64encode(gzip.compress(raw, mtime=0)).decode()
    if decode(result) != data:
        raise ValueError("Round-trip verification failed")
    return result, count


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--file", type=Path, default=DEFAULT)
    mode = parser.add_mutually_exclusive_group()
    mode.add_argument("--write", action="store_true")
    mode.add_argument("--spell")
    args = parser.parse_args()
    if args.spell is not None:
        value = sys.stdin.read() if args.spell == "-" else args.spell
        print(convert(value.strip())[0])
        return
    path = args.file
    original = path.read_bytes()
    source = original.decode("utf-8-sig")
    entries = json.loads(source)["bossSpells"]
    replacements = {}
    changed = total = 0
    for entry in entries:
        value = entry["spell"]
        try:
            result, count = convert(value)
        except Exception as error:
            raise ValueError(f"{entry['name']} / {entry['attack']}: {error}") from error
        if count:
            replacements[value] = result
            entry["spell"] = result
            changed += 1
            total += count
    print(f"{changed}/{len(entries)} spells, {total} glyph replacements")
    if args.write and changed:
        # Retain the file's existing formatting and untouched strings.
        output = re.sub(r'("spell"\s*:\s*")([A-Za-z0-9+/=]+)"',
                        lambda m: m[1] + replacements.get(m[2], m[2]) + '"', source)
        expected = json.loads(source)
        expected["bossSpells"] = entries
        if json.loads(output) != expected:
            raise ValueError("Unexpected file layout; no changes written")
        with tempfile.NamedTemporaryFile(dir=path.parent, delete=False) as temp:
            tmp = Path(temp.name)
            temp.write(output.encode("utf-8-sig" if original.startswith(b"\xef\xbb\xbf") else "utf-8"))
        try:
            if path.read_bytes() != original:
                raise RuntimeError("File changed during conversion")
            tmp.replace(path)
        finally:
            tmp.unlink(missing_ok=True)


if __name__ == "__main__":
    main()
