#!/usr/bin/env python3
"""Fail the build if a vector drawable path would crash Android's PathParser.

2026-12-18: beta.54 crashed on the Web deck because res/drawable/web_logo_vimeo.xml used the
compact SVG arc form "a315.06 315.06 0 003.501-3.1279", where the two arc flags run into the next
number. SVG readers accept that; Android does not. Android reads numbers by splitting only at
spaces, commas, a minus sign (except after an exponent) and a second decimal point, so "003.501"
counts as one number and the arc ends up with 5 numbers instead of 7, which throws
"a needs to be followed by a multiple of 7 floats" when the drawable is loaded.

This check counts numbers the way Android does for every android:pathData in res/ (XML comments
skipped) and fails when any command's count is wrong. Usage: tools/check-vector-paths.py [res-dir]
"""
import glob
import os
import re
import sys

ARGS = {'m': 2, 'l': 2, 't': 2, 'c': 6, 's': 4, 'q': 4, 'h': 1, 'v': 1, 'a': 7, 'z': 0}
COMMAND = re.compile(r'([MmLlTtCcSsQqHhVvAaZz])([^MmLlTtCcSsQqHhVvAaZz]*)')
PATH_DATA = re.compile(r'pathData\s*=\s*"([^"]*)"')
COMMENT = re.compile(r'<!--.*?-->', re.S)


def android_numbers(text):
    """Split a command's argument text into numbers the way android.util.PathParser does."""
    out, cur, seen_dot, prev = [], '', False, ''
    for ch in text:
        if ch in ' ,\t\r\n':
            if cur:
                out.append(cur)
            cur, seen_dot, prev = '', False, ''
            continue
        if (ch == '-' and cur and prev not in 'eE') or (ch == '.' and seen_dot):
            out.append(cur)
            cur, seen_dot = '', False
        cur += ch
        if ch == '.':
            seen_dot = True
        prev = ch
    if cur:
        out.append(cur)
    return out


def problems(path_data):
    found = []
    for match in COMMAND.finditer(path_data):
        command, args = match.group(1), match.group(2)
        need = ARGS[command.lower()]
        count = len(android_numbers(args))
        ok = count == 0 if need == 0 else (count > 0 and count % need == 0)
        if not ok:
            found.append('position %d: %s has %d numbers, needs a multiple of %d'
                         % (match.start(), command, count, need))
    return found


def main():
    res = sys.argv[1] if len(sys.argv) > 1 else 'res'
    files = sorted(glob.glob(os.path.join(res, '**', '*.xml'), recursive=True))
    checked, bad = 0, 0
    for name in files:
        with open(name, encoding='utf-8') as handle:
            text = COMMENT.sub('', handle.read())
        for data in PATH_DATA.findall(text):
            checked += 1
            for problem in problems(data):
                bad += 1
                print('%s: %s' % (name, problem))
    print('Checked %d vector paths in %s; %d problem(s).' % (checked, res, bad))
    return 1 if bad else 0


if __name__ == '__main__':
    sys.exit(main())
