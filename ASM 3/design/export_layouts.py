"""Rebuild every XML layout of the app as a layered SVG for Figma.

The debug-only LayoutExporter (app/src/debug) dumps the live view tree of one layout
(tree.json + PNGs for Canvas-drawn widgets). This script turns that dump into an SVG where
every View is a group named after its android:id and class, so after importing into Figma
each XML element is its own layer:

  * TextView / Button / Chip text   -> real <text> layers (Roboto, size, weight, colour)
  * ImageView + compound drawables  -> vector paths from res/drawable/ic_*.xml, tinted
  * shape backgrounds (bg_*.xml)    -> rect/ellipse with gradient fill, stroke and radius
  * Material shapes (buttons, chips)-> rect with fill, stroke and corner radius
  * custom Canvas views, sliders, switches, text-field outlines -> embedded PNG

Usage (debug build installed, app showing the screen to export):
  adb shell am broadcast -a com.example.pulsesense.EXPORT_LAYOUT -p com.example.pulsesense \
      --es name fragment_home --es target fragment
  adb exec-out run-as com.example.pulsesense tar cf - -C files/layout_export fragment_home | tar xf -
  python design/export_layouts.py fragment_home        # -> fragment_home/fragment_home.svg
"""
import base64
import json
import os
import re
import sys
import xml.etree.ElementTree as ET
from xml.sax.saxutils import escape

RES = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "app", "src", "main", "res")
A = "{http://schemas.android.com/apk/res/android}"


def load_values(kind):
    out = {}
    root = ET.parse(os.path.join(RES, "values", kind + "s.xml")).getroot()
    for e in root.findall(kind):
        out[e.get("name")] = (e.text or "").strip()
    return out


COLORS = load_values("color")
DIMENS = load_values("dimen")


def color(v):
    if v is None:
        return None
    if v.startswith("@color/"):
        return color(COLORS[v[7:]])
    if v == "@android:color/white":
        return "#FFFFFFFF"
    if v == "@android:color/transparent":
        return "#00000000"
    v = v.lstrip("#")
    if len(v) == 3:
        v = "".join(c * 2 for c in v)
    if len(v) == 6:
        v = "FF" + v
    return "#" + v.upper()


def dp(v):
    if v is None:
        return 0.0
    if v.startswith("@dimen/"):
        return dp(DIMENS[v[7:]])
    return float(re.sub(r"[a-z]+$", "", v))


def rgba(argb):
    """#AARRGGBB -> (#RRGGBB, opacity)"""
    a = int(argb[1:3], 16) / 255
    return "#" + argb[3:], round(a, 3)


# ---------------------------------------------------------------- drawables
def parse_shape(el):
    s = {"oval": el.get(A + "shape") == "oval"}
    for c in el:
        tag = c.tag
        if tag == "solid":
            s["colors"] = [color(c.get(A + "color"))]
        elif tag == "gradient":
            s["colors"] = [color(c.get(A + "startColor")), color(c.get(A + "endColor"))]
            s["angle"] = int(c.get(A + "angle", "0"))
            s["radial"] = c.get(A + "type") == "radial"
        elif tag == "stroke":
            s["stroke"] = color(c.get(A + "color"))
            s["strokeWidth"] = dp(c.get(A + "width"))
        elif tag == "corners":
            s["radius"] = dp(c.get(A + "radius"))
    return s


SHAPES = {}
VECTORS = {}
for f in os.listdir(os.path.join(RES, "drawable")):
    name, ext = os.path.splitext(f)
    if ext != ".xml":
        continue
    root = ET.parse(os.path.join(RES, "drawable", f)).getroot()
    if root.tag == "shape":
        SHAPES[name] = parse_shape(root)
    elif root.tag == "ripple":
        sh = root.find(".//shape")
        if sh is not None:
            SHAPES[name] = parse_shape(sh)
    elif root.tag == "vector":
        VECTORS[name] = {
            "vw": float(root.get(A + "viewportWidth")),
            "vh": float(root.get(A + "viewportHeight")),
            "paths": [p.get(A + "pathData") for p in root.iter("path")],
        }


def match_shape(bg):
    """Find the bg_*.xml whose colours/radius match what the GradientDrawable reported (to recover its stroke)."""
    best = None
    for name, s in SHAPES.items():
        if [c.upper() for c in s.get("colors", [])] != [c.upper() for c in bg.get("colors", [])]:
            continue
        if bool(s.get("oval")) != bool(bg.get("oval")):
            continue
        if abs(s.get("radius", 0) - bg.get("radius", 0)) > 1 and not (s.get("radius", 0) > 400 and bg.get("radius", 0) > 400):
            continue
        best = name
        break
    return best


# ---------------------------------------------------------------- svg writer
class Svg:
    def __init__(self, folder):
        self.folder = folder
        self.defs = []
        self.uid = 0
        self.names = {}

    def nid(self, prefix):
        self.uid += 1
        return f"{prefix}{self.uid}"

    def layer_name(self, o):
        base = f"{o['id']} · {o['cls']}" if o.get("id") else o["cls"]
        n = self.names.get(base, 0) + 1
        self.names[base] = n
        return escape(base if n == 1 else f"{base} {n}", {'"': "&quot;"})

    def image(self, file, x, y, w, h, name="render"):
        with open(os.path.join(self.folder, file), "rb") as fh:
            b64 = base64.b64encode(fh.read()).decode()
        return (f'<image id="{name}" x="{x:.2f}" y="{y:.2f}" width="{w:.2f}" height="{h:.2f}" '
                f'preserveAspectRatio="none" href="data:image/png;base64,{b64}"/>')

    def paint(self, colors, angle, x, y, w, h, radial=False):
        if len(colors) == 1:
            c, a = rgba(colors[0])
            return f'fill="{c}" fill-opacity="{a}"'
        gid = self.nid("g")
        stops = "".join(f'<stop offset="{i / (len(colors) - 1):.2f}" stop-color="{rgba(c)[0]}" stop-opacity="{rgba(c)[1]}"/>'
                        for i, c in enumerate(colors))
        if radial:
            self.defs.append(f'<radialGradient id="{gid}" cx="0.5" cy="0" r="0.8">{stops}</radialGradient>')
        else:  # android angle 270 = top -> bottom
            vec = {0: (0, 0, 1, 0), 90: (0, 1, 0, 0), 180: (1, 0, 0, 0), 270: (0, 0, 0, 1)}.get(angle % 360, (0, 0, 0, 1))
            self.defs.append(f'<linearGradient id="{gid}" x1="{vec[0]}" y1="{vec[1]}" x2="{vec[2]}" y2="{vec[3]}">{stops}</linearGradient>')
        return f'fill="url(#{gid})"'

    def shape(self, x, y, w, h, fill_attr, radius=0, stroke=None, sw=0, oval=False, name="background"):
        st = ""
        if stroke and sw > 0 and rgba(stroke)[1] > 0:
            c, a = rgba(stroke)
            st = f' stroke="{c}" stroke-opacity="{a}" stroke-width="{sw:.2f}"'
            x, y, w, h = x + sw / 2, y + sw / 2, w - sw, h - sw  # keep stroke inside like Android
        if oval:
            return f'<ellipse id="{name}" cx="{x + w / 2:.2f}" cy="{y + h / 2:.2f}" rx="{w / 2:.2f}" ry="{h / 2:.2f}" {fill_attr}{st}/>'
        r = min(radius, w / 2, h / 2)
        return f'<rect id="{name}" x="{x:.2f}" y="{y:.2f}" width="{w:.2f}" height="{h:.2f}" rx="{r:.2f}" {fill_attr}{st}/>'

    def background(self, o):
        bg = o["bg"]
        x, y, w, h = o["x"], o["y"], o["w"], o["h"]
        tint = bg.get("tint")
        t = bg["type"]
        if t == "color":
            return self.shape(x, y, w, h, self.paint([bg["fill"]], 0, x, y, w, h))
        if t == "shape":
            ins = bg.get("inset", 0)
            fill = tint or bg["fill"]
            return self.shape(x, y + ins, w, h - 2 * ins, self.paint([fill], 0, x, y, w, h), bg.get("radius", 0), bg.get("stroke"), bg.get("strokeWidth", 0))
        if t == "gradient":
            name = match_shape(bg)
            s = SHAPES.get(name, {}) if name else {}
            colors = [tint] if tint else (bg.get("colors") or ["#00000000"])
            stroke = (tint if tint else s.get("stroke")) if s.get("stroke") else None
            radius = bg.get("radius", 0)
            return self.shape(x, y, w, h, self.paint(colors, s.get("angle", 270), x, y, w, h, s.get("radial", False)),
                              radius, stroke, s.get("strokeWidth", 0), bg.get("oval"),
                              name=f"background · {name}" if name else "background")
        return self.image(bg["image"], x, y, w, h, "background")

    def icon(self, o, ic):
        x, y, w, h = o["x"] + ic["x"], o["y"] + ic["y"], ic["w"], ic["h"]
        if "image" in ic:
            return self.image(ic["image"], x, y, w, h, "icon")
        name = ic["name"]
        c, a = rgba(ic["color"])
        if name in SHAPES:  # e.g. bg_dot used as a status dot
            return f'<ellipse id="icon · {name}" cx="{x + w / 2:.2f}" cy="{y + h / 2:.2f}" rx="{w / 2:.2f}" ry="{h / 2:.2f}" fill="{c}" fill-opacity="{a}"/>'
        v = VECTORS[name]
        sx, sy = w / v["vw"], h / v["vh"]
        paths = "".join(f'<path d="{p}" fill="{c}" fill-opacity="{a}"/>' for p in v["paths"])
        return f'<g id="icon · {name}" transform="translate({x:.2f} {y:.2f}) scale({sx:.4f} {sy:.4f})">{paths}</g>'

    def text(self, o):
        t = o["text"]
        st = t["style"]
        c, a = rgba(st["color"])
        ls = st.get("letterSpacing", 0) * st["size"]
        out = []
        for ln in t["lines"]:
            # Figma's SVG import ignores font-weight, so the weight travels in the layer name ("w500 text")
            # and figma_fix_fonts() in the import step applies Roboto Light/Regular/Medium/Bold.
            out.append(f'<text id="w{st["weight"]} {escape(ln["t"][:40], {chr(34): "&quot;"})}" x="{o["x"] + ln["x"]:.2f}" y="{o["y"] + ln["b"]:.2f}" font-family="Roboto" '
                       f'font-size="{st["size"]:.2f}" font-weight="{st["weight"]}" fill="{c}" fill-opacity="{a}" '
                       f'letter-spacing="{ls:.2f}" xml:space="preserve">{escape(ln["t"])}</text>')
        return "".join(out)

    def node(self, o):
        parts = []
        if o.get("placeholder"):
            parts.append(f'<rect id="nav_host · placeholder" x="{o["x"]:.2f}" y="{o["y"]:.2f}" width="{o["w"]:.2f}" height="{o["h"]:.2f}" '
                         f'fill="#0C1517" stroke="#2DD4BF" stroke-dasharray="8 6" stroke-width="1.5" rx="12"/>')
            parts.append(f'<text x="{o["x"] + o["w"] / 2:.2f}" y="{o["y"] + o["h"] / 2:.2f}" text-anchor="middle" font-family="Roboto" '
                         f'font-size="16" font-weight="500" fill="#5EEAD4">{escape(o["placeholder"])}</text>')
        if "bg" in o:
            parts.append(self.background(o))
        if "image" in o:
            parts.append(self.image(o["image"], o["x"], o["y"], o["w"], o["h"]))
        if "icon" in o:
            parts.append(self.icon(o, o["icon"]))
        if "text" in o:
            parts.append(self.text(o))
        kids = "".join(self.node(k) for k in o.get("children", []))
        if o.get("clip") and kids:
            cid = self.nid("c")
            self.defs.append(f'<clipPath id="{cid}"><rect x="{o["x"]:.2f}" y="{o["y"]:.2f}" width="{o["w"]:.2f}" height="{o["h"]:.2f}"/></clipPath>')
            kids = f'<g id="clip" clip-path="url(#{cid})">{kids}</g>'
        parts.append(kids)
        op = f' opacity="{o["alpha"]:.2f}"' if o.get("alpha", 1) < 0.999 else ""
        return f'<g id="{self.layer_name(o)}"{op}>{"".join(parts)}</g>'


def extent(o):
    b = o["y"] + o["h"]
    r = o["x"] + o["w"]
    for k in o.get("children", []):
        kb, kr = extent(k)
        b, r = max(b, kb), max(r, kr)
    return b, r


def convert(folder):
    tree = json.load(open(os.path.join(folder, "tree.json"), encoding="utf8"))
    root = tree["root"]
    # export root starts at 0,0
    dx, dy = root["x"], root["y"]

    def shift(o):
        o["x"] -= dx
        o["y"] -= dy
        for k in o.get("children", []):
            shift(k)
    shift(root)
    bottom, _ = extent(root)
    W, H = round(root["w"]), round(max(bottom, root["h"]))
    svg = Svg(folder)
    body = svg.node(root)
    bgc = "#06090A"
    out = (f'<svg xmlns="http://www.w3.org/2000/svg" width="{W}" height="{H}" viewBox="0 0 {W} {H}">'
           f'<defs>{"".join(svg.defs)}</defs>'
           f'<g id="{tree["name"]}.xml"><rect id="windowBackground · ps_bg" x="0" y="0" width="{W}" height="{H}" fill="{bgc}"/>{body}</g></svg>')
    path = os.path.join(folder, tree["name"] + ".svg")
    open(path, "w", encoding="utf8").write(out)
    return path, W, H, os.path.getsize(path)


if __name__ == "__main__":
    for f in sys.argv[1:]:
        print(*convert(f))
