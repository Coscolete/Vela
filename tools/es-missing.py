#!/usr/bin/env python3
"""Keep app/src/main/res/values-es/strings_es_extra.xml honest.

The file holds the Spanish strings this fork adds, kept apart from values-es/strings.xml
so a merge from the official repository never conflicts. Reads the English base, the
upstream Spanish file and the extra file, then reports:

  - extra keys the upstream Spanish file now defines itself: delete them from the extra
    file, or aapt fails to link with "has a conflicting value for configuration (es)";
  - base keys still in English after both files are applied;
  - placeholder drift between the base and the extra file (a %d fed a String crashes).

With --skeleton, also prints an empty <string> for every key still missing, ready to fill.

Run: python3 tools/es-missing.py [--skeleton]
"""
import os
import re
import sys

RES = os.path.join(os.path.dirname(__file__), "..", "app", "src", "main", "res")
BASE = os.path.join(RES, "values", "strings.xml")
ES = os.path.join(RES, "values-es", "strings.xml")
EXTRA = os.path.join(RES, "values-es", "strings_es_extra.xml")


def parse(path):
    """{name: placeholder set} for translatable <string> and <plurals> in one file."""
    if not os.path.exists(path):
        return {}
    text = open(path, encoding="utf-8").read()
    out = {}
    for m in re.finditer(r'<string name="([^"]+)"([^>]*)>(.*?)</string>', text, re.S):
        if 'translatable="false"' in m.group(2):
            continue
        out[m.group(1)] = set(re.findall(r"%\d+\$[sd]", m.group(3)))
    for m in re.finditer(r'<plurals name="([^"]+)"([^>]*)>(.*?)</plurals>', text, re.S):
        if 'translatable="false"' in m.group(2):
            continue
        out[m.group(1)] = set(re.findall(r"%\d+\$[sd]", m.group(3)))
    return out


def main():
    base, es, extra = parse(BASE), parse(ES), parse(EXTRA)
    if not base:
        print("could not read the base strings.xml", file=sys.stderr)
        return 1
    ok = True
    dupes = sorted(set(extra) & set(es))
    if dupes:
        ok = False
        print(f"Upstream now translates {len(dupes)} of these, delete them from the extra file:")
        for name in dupes:
            print(f"  {name}")
    drift = sorted(n for n in extra if n in base and extra[n] != base[n])
    if drift:
        ok = False
        print("Placeholder drift against the base (runtime crash):")
        for name in drift:
            print(f"  {name}: {sorted(extra[name])} != {sorted(base[name])}")
    missing = sorted(n for n in base if n not in es and n not in extra)
    if missing:
        print(f"Still English ({len(missing)} keys):")
        for name in missing:
            print(f"  {name}")
        if "--skeleton" in sys.argv:
            print()
            for name in missing:
                print(f'    <string name="{name}"></string>')
    if ok and not missing:
        print(f"Spanish complete: all {len(base)} translatable keys are translated.")
    return 0 if ok else 1


if __name__ == "__main__":
    sys.exit(main())
