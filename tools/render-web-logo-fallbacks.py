#!/usr/bin/env python3
"""Render the bundled Android logo vectors to transparent PNGs using Inkscape."""
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path
from tempfile import TemporaryDirectory
import subprocess
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parent.parent
NS = "{http://schemas.android.com/apk/res/android}"
SIZE = 512


def attr(node, key, default=None):
    return node.get(NS + key, default)


def render(source, dest):
    vector = ET.parse(source).getroot()
    svg = ET.Element("svg", xmlns="http://www.w3.org/2000/svg", width=str(SIZE), height=str(SIZE),
                     viewBox=f"0 0 {attr(vector, 'viewportWidth')} {attr(vector, 'viewportHeight')}",
                     preserveAspectRatio="none")
    defs = ET.SubElement(svg, "defs")

    def append_children(parent, src):
        active = parent
        for child in src:
            if child.tag == "group":
                append_children(ET.SubElement(active, "g", transform=(
                    f"translate({attr(child, 'translateX', '0')},{attr(child, 'translateY', '0')})")), child)
            elif child.tag == "clip-path":
                clip_id = f"clip{len(defs)}"
                clip = ET.SubElement(defs, "clipPath", id=clip_id)
                ET.SubElement(clip, "path", d=attr(child, "pathData"))
                active = ET.SubElement(active, "g", {"clip-path": f"url(#{clip_id})"})
            elif child.tag == "path":
                style = {"d": attr(child, "pathData"), "fill": attr(child, "fillColor", "none"),
                         "fill-opacity": attr(child, "fillAlpha", "1"),
                         "fill-rule": "evenodd" if attr(child, "fillType") == "evenOdd" else "nonzero"}
                if attr(child, "strokeColor") is not None:
                    style.update({"stroke": attr(child, "strokeColor"),
                                  "stroke-width": attr(child, "strokeWidth", "0")})
                ET.SubElement(active, "path", style)
            else:
                raise ValueError(f"{source}: unsupported element {child.tag}")

    append_children(svg, vector)
    with TemporaryDirectory() as tmp:
        intermediate = Path(tmp) / "logo.svg"
        ET.ElementTree(svg).write(intermediate, encoding="utf-8")
        subprocess.run(["inkscape", str(intermediate), "--export-area-page",
                        f"--export-filename={dest}"], check=True, capture_output=True)


if __name__ == "__main__":
    files = sorted((ROOT / "res/drawable").glob("web_logo_*.xml"))
    output = ROOT / "assets/web-deck-vector-fallbacks"
    output.mkdir(parents=True, exist_ok=True)
    with ThreadPoolExecutor(max_workers=4) as pool:
        list(pool.map(lambda p: render(p, output / (p.stem.removeprefix("web_logo_") + ".png")), files))
    print(f"Rendered {len(files)} transparent {SIZE}×{SIZE} logo backups.")
