"""Compile the normalized Spool path catalog into static Moi SVG assets.

Run with Python 3 and fonttools 4.69.1. No font or SVG engine is needed
at install time beyond the renderer already shipped by Moi.
"""
import json
from pathlib import Path
from fontTools.ttLib import TTFont
from fontTools.varLib.instancer import instantiateVariableFont
from fontTools.pens.svgPathPen import SVGPathPen
from fontTools.pens.transformPen import TransformPen
from fontTools.pens.boundsPen import BoundsPen

root = Path(__file__).resolve().parents[1]
assets = root / "assets"
catalog = json.loads((assets / "parts.json").read_text(encoding="utf-8"))
font = instantiateVariableFont(TTFont(assets / "fonts/DMSans.ttf"), {"wght":700})
glyphs = font.getGlyphSet()
cmap = font.getBestCmap()


def letters(x, y, size, text):
    # SDL_image's SVG subset does not support live <text>. Keep the exact
    # characters, bold weight and optical center independent of host fonts.
    if text == "Ω":
        return '<path transform="translate(50 50)" fill="none" stroke="white" stroke-width="3.5" d="M-11 10L-5 10 -5 7C-17 -2 -9 -12 0 -12C9 -12 17 -2 5 7L5 10 11 10"/>'
    def emit(pen, scale, dx, dy):
        for ch in text:
            glyph = glyphs[cmap[ord(ch)]]
            glyph.draw(TransformPen(pen, (scale, 0, 0, -scale, dx, dy)))
            dx += glyph.width * scale
    bounds = BoundsPen(glyphs)
    emit(bounds, 1, 0, 0)
    x0,y0,x1,y1 = bounds.bounds
    scale = size/font["head"].unitsPerEm
    pen = SVGPathPen(glyphs, ntos=lambda n: str(round(n, 3)))
    emit(pen, scale, x-scale*(x0+x1)/2, y-scale*(y0+y1)/2)
    return '<path fill="white" d="' + pen.getCommands() + '"/>'


def operation(row):
    if row[0] == "T":
        return letters(*row[1:])
    width = row[0]
    paint = (f'fill="none" stroke="white" stroke-width="{width}" '
             'stroke-linecap="round" stroke-linejoin="round"' if width else 'fill="white"')
    if len(row) == 4:
        return f'<circle {paint} cx="{row[1]}" cy="{row[2]}" r="{row[3]}"/>'
    rule = ' fill-rule="evenodd"' if len(row)>2 and row[2] else ''
    return f'<path {paint}{rule} d="{row[1]}"/>'


# Original Spool stationery motifs used to be drawn by the Android host.
# Keep all counters (including the bean creases) open to the paper.
extra = {
    "Screw": '<g transform="translate(50 50) rotate(-45) scale(.96)">'
             '<rect x="-23" y="-53" width="46" height="26" rx="4" fill="none" stroke="white" stroke-width="5"/>'
             + operation([5,"M-13 -26L-13 44 -7 50 7 50 13 44 13 -26"])
             + operation([4,''.join(f'M{x} -52L{x} -40' for x in range(-12,14,8))
                          + ''.join(f'M-14 {y+7}L14 {y}' for y in range(-21,40,10))]) + '</g>',
    "Beans": operation([0,"M51 5C28 -6 -11 61 12 75C18 40 45 38 51 5ZM56 8C50 44 23 43 17 78C41 89 79 21 56 8Z"
                        "M62 36C57 57 42 71 33 80Q34 86 39 89C49 63 77 63 88 30Q77 24 62 36Z"
                        "M93 34C83 65 54 68 45 93C66 104 111 53 93 34Z"]),
    "Leaf": operation([6,"M18 79Q1 26 91 9Q84 101 18 79L68 34M18 79L9 89"]),
    "Heart": operation([0,"M50 90C-48 24 31 -13 50 27C69 -13 148 24 50 90Z"]),
    "Wi-Fi": operation([10,"M4 26Q50 -6 96 26M19 48Q50 26 81 48M34 70Q50 58 66 70"]) + operation([0,50,90,7]),
    "Smile": operation([6,50,50,45]) + operation([6,"M27 60C34 81 66 81 73 60"]) + operation([8,"M35 32L35 42M65 32L65 42"]),
}
for kind in ("symbols", "artwork"):
    names = json.loads((root / "tests/fixtures" / (kind+".json")).read_text(encoding="utf-8"))
    for i, name in enumerate(names):
        body = extra[name] if name in extra else '\n'.join(map(operation,catalog[name]))
        svg = '<svg xmlns="http://www.w3.org/2000/svg" width="100" height="100" viewBox="0 0 100 100">\n' + body + '\n</svg>\n'
        (assets / kind / f"{i}.svg").write_text(svg, encoding="utf-8", newline="\n")
    print(f"{kind}: {len(names)} masks")

# The template frames are wider/taller than the square icon library.
frames = assets / "frames"
frames.mkdir(exist_ok=True)
for key, name, width, height in (("lancet","Lancet",394,396),("chapel","Lancet",318,398),
                                ("coffin","Coffin",236,398),("plaque","Plaque",396,238),
                                ("seal","Wax seal",392,392)):
    body = '\n'.join(map(operation,catalog[name]))
    svg = (f'<svg xmlns="http://www.w3.org/2000/svg" width="{width}" height="{height}" viewBox="0 0 {width} {height}">\n'
           f'<g transform="scale({width/100} {height/100})">{body}</g>\n</svg>\n')
    (frames / f"{key}.svg").write_text(svg, encoding="utf-8", newline="\n")
