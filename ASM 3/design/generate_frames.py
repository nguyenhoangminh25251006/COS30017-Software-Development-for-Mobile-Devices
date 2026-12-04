"""
PulseSense – Figma frame generator (COS30017 Assignment 3)

Tạo toàn bộ frame thiết kế dưới dạng SVG thuần vector để kéo-thả vào Figma.
Mỗi <g id="..."> sẽ trở thành một layer/group có tên trong Figma, nên sau khi
import bạn có thể Ungroup / Create component / Auto layout ngay trên đó.

Quy trình (khớp với design/FIGMA_PROCESS.md):
  00_lowfi_wireframes.svg   – Bước 1: wireframe xám (lo-fi) cho mọi màn hình
  01_design_system.svg      – Bước 2: màu, chữ, icon, component dùng chung
  10..19_*.svg              – Bước 3: màn hình hi-fi (412 x 892, Pixel 7)
  20_user_flow.svg          – Bước 4: sơ đồ luồng/prototype giữa các màn hình

Chạy:  python design/generate_frames.py   (từ thư mục ASM 3)

Các icon dùng đúng path Material giống với res/drawable/ic_*.xml trong app,
để thiết kế và code luôn khớp nhau.
"""
import math
import os

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "figma_frames")
os.makedirs(OUT, exist_ok=True)

W, H = 412, 892
FONT = "Inter, 'Segoe UI', Roboto, sans-serif"

# ---------------------------------------------------------------- design tokens
C = {
    "bg": "#06090A",
    "surface": "#0C1517",
    "card": "#0F1E20",
    "card2": "#132A2D",
    "stroke": "#1D3A3E",
    "teal": "#5EEAD4",
    "teal2": "#2DD4BF",
    "tealDeep": "#0F3B3A",
    "text": "#F3F6F6",
    "sub": "#93A6A8",
    "mute": "#5A6D70",
    "blue": "#3B82F6",
    "green": "#84CC16",
    "lime": "#BEF264",
    "yellow": "#FACC15",
    "orange": "#FB923C",
    "red": "#F43F5E",
    "purple": "#A78BFA",
}

ICONS = {
    "heart": "M12 21.35l-1.45-1.32C5.4 15.36 2 12.28 2 8.5 2 5.42 4.42 3 7.5 3c1.74 0 3.41.81 4.5 2.09C13.09 3.81 14.76 3 16.5 3 19.58 3 22 5.42 22 8.5c0 3.78-3.4 6.86-8.55 11.54L12 21.35z",
    "back": "M20 11H7.83l5.59-5.59L12 4l-8 8 8 8 1.41-1.41L7.83 13H20v-2z",
    "mute": "M16.5 12c0-1.77-1.02-3.29-2.5-4.03v2.21l2.45 2.45c.03-.2.05-.41.05-.63zm2.5 0c0 .94-.2 1.82-.54 2.64l1.51 1.51C20.63 14.91 21 13.5 21 12c0-4.28-2.99-7.86-7-8.77v2.06c2.89.86 5 3.54 5 6.71zM4.27 3L3 4.27 7.73 9H3v6h4l5 5v-6.73l4.25 4.25c-.67.52-1.42.93-2.25 1.18v2.06c1.38-.31 2.63-.95 3.69-1.81L19.73 21 21 19.73l-9-9L4.27 3zM12 4L9.91 6.09 12 8.18V4z",
    "home": "M10 20v-6h4v6h5v-8h3L12 3 2 12h3v8z",
    "history": "M13 3a9 9 0 0 0-9 9H1l3.89 3.89.07.14L9 12H6c0-3.87 3.13-7 7-7s7 3.13 7 7-3.13 7-7 7c-1.93 0-3.68-.79-4.94-2.06l-1.42 1.42A8.954 8.954 0 0 0 13 21a9 9 0 0 0 0-18zm-1 5v5l4.28 2.54.72-1.21-3.5-2.08V8H12z",
    "air": "M6.05 8.05a7.007 7.007 0 0 0-.02 9.88c1.47-3.4 4.09-6.24 7.36-7.93A15.952 15.952 0 0 0 8.1 19.9c2.6 1.23 5.8.78 7.95-1.37C19.53 15.06 20 4 20 4S8.94 4.47 6.05 8.05z",
    "settings": "M19.14 12.94c.04-.3.06-.61.06-.94 0-.32-.02-.64-.07-.94l2.03-1.58a.49.49 0 0 0 .12-.61l-1.92-3.32a.488.488 0 0 0-.59-.22l-2.39.96c-.5-.38-1.03-.7-1.62-.94l-.36-2.54a.484.484 0 0 0-.48-.41h-3.84c-.24 0-.43.17-.47.41l-.36 2.54c-.59.24-1.13.57-1.62.94l-2.39-.96c-.22-.08-.47 0-.59.22L2.74 8.87c-.12.21-.08.47.12.61l2.03 1.58c-.05.3-.09.63-.09.94s.02.64.07.94l-2.03 1.58a.49.49 0 0 0-.12.61l1.92 3.32c.12.22.37.29.59.22l2.39-.96c.5.38 1.03.7 1.62.94l.36 2.54c.05.24.24.41.48.41h3.84c.24 0 .44-.17.47-.41l.36-2.54c.59-.24 1.13-.56 1.62-.94l2.39.96c.22.08.47 0 .59-.22l1.92-3.32c.12-.22.07-.47-.12-.61l-2.01-1.58zM12 15.6c-1.98 0-3.6-1.62-3.6-3.6s1.62-3.6 3.6-3.6 3.6 1.62 3.6 3.6-1.62 3.6-3.6 3.6z",
    "calendar": "M19 4h-1V2h-2v2H8V2H6v2H5c-1.11 0-1.99.9-1.99 2L3 20a2 2 0 0 0 2 2h14c1.1 0 2-.9 2-2V6c0-1.1-.9-2-2-2zm0 16H5V9h14v11zM7 11h5v5H7z",
    "arrowUpRight": "M9 5v2h6.59L4 18.59 5.41 20 17 8.41V15h2V5z",
    "check": "M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm-2 15l-5-5 1.41-1.41L10 14.17l7.59-7.59L19 8l-9 9z",
    "search": "M15.5 14h-.79l-.28-.27A6.471 6.471 0 0 0 16 9.5 6.5 6.5 0 1 0 9.5 16c1.61 0 3.09-.59 4.23-1.57l.27.28v.79l5 4.99L20.49 19l-4.99-5zm-6 0C7.01 14 5 11.99 5 9.5S7.01 5 9.5 5 14 7.01 14 9.5 11.99 14 9.5 14z",
    "add": "M19 13h-6v6h-2v-6H5v-2h6V5h2v6h6v2z",
    "delete": "M6 19c0 1.1.9 2 2 2h8c1.1 0 2-.9 2-2V7H6v12zM19 4h-3.5l-1-1h-5l-1 1H5v2h14V4z",
    "edit": "M3 17.25V21h3.75L17.81 9.94l-3.75-3.75L3 17.25zM20.71 7.04a.996.996 0 0 0 0-1.41l-2.34-2.34a.996.996 0 0 0-1.41 0l-1.83 1.83 3.75 3.75 1.83-1.83z",
    "chevron": "M10 6L8.59 7.41 13.17 12l-4.58 4.59L10 18l6-6z",
    "wifi": "M1 9l2 2c4.97-4.97 13.03-4.97 18 0l2-2C16.93 2.93 7.08 2.93 1 9zm8 8l3 3 3-3a4.237 4.237 0 0 0-6 0zm-4-4l2 2a7.074 7.074 0 0 1 10 0l2-2C15.14 9.14 8.87 9.14 5 13z",
    "sun": "M6.76 4.84l-1.8-1.79-1.41 1.41 1.79 1.79 1.42-1.41zM4 10.5H1v2h3v-2zm9-9.95h-2V3.5h2V.55zm7.45 3.91l-1.41-1.41-1.79 1.79 1.41 1.41 1.79-1.79zm-3.21 13.7l1.79 1.8 1.41-1.41-1.8-1.79-1.4 1.4zM20 10.5v2h3v-2h-3zm-8-5c-3.31 0-6 2.69-6 6s2.69 6 6 6 6-2.69 6-6-2.69-6-6-6zm-1 16.95h2V19.5h-2v2.95zm-7.45-3.91l1.41 1.41 1.79-1.8-1.41-1.41-1.79 1.8z",
    "drop": "M12 2c-5.33 4.55-8 8.48-8 11.8 0 4.98 3.8 8.2 8 8.2s8-3.22 8-8.2c0-3.32-2.67-7.25-8-11.8z",
    "refresh": "M17.65 6.35A7.958 7.958 0 0 0 12 4c-4.42 0-7.99 3.58-7.99 8s3.57 8 7.99 8c3.73 0 6.84-2.55 7.73-6h-2.08A5.99 5.99 0 0 1 12 18c-3.31 0-6-2.69-6-6s2.69-6 6-6c1.66 0 3.14.69 4.22 1.78L13 11h7V4l-2.35 2.35z",
    "pin": "M12 2C8.13 2 5 5.13 5 9c0 5.25 7 13 7 13s7-7.75 7-13c0-3.87-3.13-7-7-7zm0 9.5a2.5 2.5 0 0 1 0-5 2.5 2.5 0 0 1 0 5z",
    "cloud": "M19.35 10.04A7.49 7.49 0 0 0 12 4C9.11 4 6.6 5.64 5.35 8.04A5.994 5.994 0 0 0 0 14c0 3.31 2.69 6 6 6h13c2.76 0 5-2.24 5-5 0-2.64-2.05-4.78-4.65-4.96z",
    "wind": "M14.5 17c0 1.65-1.35 3-3 3s-3-1.35-3-3h2c0 .55.45 1 1 1s1-.45 1-1-.45-1-1-1H2v-2h9.5c1.65 0 3 1.35 3 3zM19 6.5C19 4.57 17.43 3 15.5 3S12 4.57 12 6.5h2c0-.83.67-1.5 1.5-1.5s1.5.67 1.5 1.5S16.33 8 15.5 8H2v2h13.5c1.93 0 3.5-1.57 3.5-3.5zm-.5 4.5H2v2h16.5c.83 0 1.5.67 1.5 1.5s-.67 1.5-1.5 1.5v2c1.93 0 3.5-1.57 3.5-3.5S20.43 11 18.5 11z",
    "close": "M19 6.41L17.59 5 12 10.59 6.41 5 5 6.41 10.59 12 5 17.59 6.41 19 12 13.41 17.59 19 19 17.59 13.41 12z",
    "error": "M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm1 15h-2v-2h2v2zm0-4h-2V7h2v6z",
    "info": "M11 7h2v2h-2zm0 4h2v6h-2zm1-9C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm0 18c-4.41 0-8-3.59-8-8s3.59-8 8-8 8 3.59 8 8-3.59 8-8 8z",
    "pulse": "M3.5 18.49l6-6.01 4 4L22 6.92l-1.41-1.41-7.09 7.97-4-4L2 16.99z",
    "lungs": "M12 2v8M8 6c-3 0-5 5-5 10 0 3 2 4 4 3s3-3 3-6V9m4-3c3 0 5 5 5 10 0 3-2 4-4 3s-3-3-3-6V9",
}


# ---------------------------------------------------------------- primitives
def t(x, y, s, size=14, weight=400, fill=None, anchor="start", opacity=1, ls=0, id_=None):
    fill = fill or C["text"]
    idattr = f' id="{id_}"' if id_ else ""
    s = s.replace("&", "&amp;").replace("<", "&lt;")
    return (f'<text{idattr} x="{x}" y="{y}" font-family="{FONT}" font-size="{size}" font-weight="{weight}" '
            f'fill="{fill}" text-anchor="{anchor}" opacity="{opacity}" letter-spacing="{ls}">{s}</text>')


def icon(name, x, y, size=24, fill=None, id_=None):
    fill = fill or C["text"]
    idattr = f' id="{id_ or "icon-" + name}"'
    if name == "lungs":
        return (f'<path{idattr} d="{ICONS[name]}" transform="translate({x},{y}) scale({size/24})" fill="none" '
                f'stroke="{fill}" stroke-width="2" stroke-linecap="round"/>')
    return f'<path{idattr} d="{ICONS[name]}" transform="translate({x},{y}) scale({size/24})" fill="{fill}"/>'


def rect(x, y, w, h, r=0, fill=None, stroke=None, sw=1, opacity=1, id_=None, dash=None):
    idattr = f' id="{id_}"' if id_ else ""
    st = f' stroke="{stroke}" stroke-width="{sw}"' if stroke else ""
    da = f' stroke-dasharray="{dash}"' if dash else ""
    return f'<rect{idattr} x="{x}" y="{y}" width="{w}" height="{h}" rx="{r}" fill="{fill or "none"}"{st}{da} opacity="{opacity}"/>'


def card(x, y, w, h, r=24, id_="Card", glow=False):
    g = f'<g id="{id_}">'
    if glow:
        g += f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="{r}" fill="url(#tealGlow)"/>'
    g += f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="{r}" fill="url(#glass)" stroke="{C["stroke"]}" stroke-width="1"/>'
    return g + "</g>"


def circle_btn(cx, cy, r, ic, id_, fill=None, icfill=None, size=22):
    return (f'<g id="{id_}"><circle cx="{cx}" cy="{cy}" r="{r}" fill="{fill or C["card"]}" stroke="{C["stroke"]}"/>'
            + icon(ic, cx - size / 2, cy - size / 2, size, icfill or C["text"]) + "</g>")


def pill(x, y, w, h, label, fill=None, color=None, stroke=None, size=13, weight=500, id_=None, dot=None):
    out = f'<g id="{id_ or "Chip-" + label}">'
    out += rect(x, y, w, h, h / 2, fill or C["card"], stroke or C["stroke"])
    tx = x + w / 2
    if dot:
        out += f'<circle cx="{x + 14}" cy="{y + h / 2}" r="4" fill="{dot}"/>'
        tx += 6
    out += t(tx, y + h / 2 + size * 0.36, label, size, weight, color or C["text"], "middle")
    return out + "</g>"


def polar(cx, cy, r, deg):
    a = math.radians(deg)
    return cx + r * math.sin(a), cy - r * math.cos(a)


def arc(cx, cy, r, a0, a1):
    x0, y0 = polar(cx, cy, r, a0)
    x1, y1 = polar(cx, cy, r, a1)
    large = 1 if (a1 - a0) % 360 > 180 else 0
    return f"M{x0:.2f} {y0:.2f} A{r} {r} 0 {large} 1 {x1:.2f} {y1:.2f}"


def lerp_color(c1, c2, f):
    a = [int(c1[i:i + 2], 16) for i in (1, 3, 5)]
    b = [int(c2[i:i + 2], 16) for i in (1, 3, 5)]
    return "#" + "".join(f"{int(a[i] + (b[i] - a[i]) * f):02X}" for i in range(3))


def gradient_at(stops, f):
    f = max(0.0, min(1.0, f))
    n = len(stops) - 1
    i = min(int(f * n), n - 1)
    return lerp_color(stops[i], stops[i + 1], f * n - i)


RING_STOPS = ["#F43F5E", "#FB923C", "#FACC15", "#84CC16", "#2DD4BF", "#3B82F6", "#8B5CF6", "#F43F5E"]
GAUGE_STOPS = ["#3B82F6", "#2DD4BF", "#84CC16", "#FACC15", "#FB923C", "#F43F5E"]


def ring(cx, cy, r, width=14, grey=False, id_="HeartRing"):
    """Vòng màu cầu vồng (giống SweepGradient trong PulseRingView.kt)."""
    out = f'<g id="{id_}">'
    out += f'<circle cx="{cx}" cy="{cy}" r="{r + 26}" fill="url(#ringGlow)"/>' if not grey else ""
    segs = 90
    for layer in (("glow", width + 14, 0.35, "url(#blur8)"), ("core", width, 1, None)):
        out += f'<g id="Ring-{layer[0]}"' + (f' filter="{layer[3]}"' if layer[3] else "") + f' opacity="{layer[2]}">'
        for i in range(segs):
            a0, a1 = i * 360 / segs, (i + 1.15) * 360 / segs
            col = C["mute"] if grey else gradient_at(RING_STOPS, i / segs)
            out += f'<path d="{arc(cx, cy, r, a0, a1)}" stroke="{col}" stroke-width="{layer[1]}" fill="none"/>'
        out += "</g>"
    out += f'<circle cx="{cx}" cy="{cy}" r="{r - width / 2 - 2}" fill="#030505"/>'
    return out + "</g>"


def gauge(cx, cy, r, value, vmin=40, vmax=180, width=16, id_="Gauge", stops=GAUGE_STOPS):
    out = f'<g id="{id_}">'
    segs = 60
    for i in range(segs):
        a0 = -90 + i * 180 / segs
        a1 = -90 + (i + 1.2) * 180 / segs
        out += f'<path d="{arc(cx, cy, r, a0, min(a1, 90))}" stroke="{gradient_at(stops, i / segs)}" stroke-width="{width}" fill="none"/>'
    # round caps
    x0, y0 = polar(cx, cy, r, -90)
    x1, y1 = polar(cx, cy, r, 90)
    out += f'<circle cx="{x0}" cy="{y0}" r="{width / 2}" fill="{stops[0]}"/><circle cx="{x1}" cy="{y1}" r="{width / 2}" fill="{stops[-1]}"/>'
    # tick dots
    for i in range(1, 12):
        tx, ty = polar(cx, cy, r - 26, -90 + i * 15)
        out += f'<circle cx="{tx:.1f}" cy="{ty:.1f}" r="1.4" fill="{C["sub"]}" opacity="0.6"/>'
    out += f'<path d="M{cx - r + 22} {cy} A{r - 22} {r - 22} 0 0 1 {cx + r - 22} {cy} Z" fill="url(#dots)" opacity="0.5"/>'
    ang = -90 + (value - vmin) / (vmax - vmin) * 180
    nx, ny = polar(cx, cy, r + 6, ang)
    sx, sy = polar(cx, cy, r * 0.5, ang)
    out += f'<line id="Needle" x1="{sx:.1f}" y1="{sy:.1f}" x2="{nx:.1f}" y2="{ny:.1f}" stroke="#E6F2F1" stroke-width="2" stroke-linecap="round"/>'
    return out + "</g>"


def ppg_path(x, y, w, h, beats=5.2, phase=0.0, n=260):
    """Sóng PPG giả lập (đỉnh tâm thu + khấc dicrotic) – giống WaveformView.kt."""
    pts = []
    for i in range(n):
        f = i / (n - 1)
        p = (f * beats + phase) % 1.0
        v = 0.95 * math.exp(-((p - 0.22) ** 2) / 0.0032) + 0.35 * math.exp(-((p - 0.42) ** 2) / 0.006) \
            - 0.25 * math.exp(-((p - 0.12) ** 2) / 0.002)
        pts.append((x + f * w, y + h / 2 - v * h * 0.55 + h * 0.12))
    return "M" + " L".join(f"{px:.1f} {py:.1f}" for px, py in pts), pts


def bar_color(v):
    if v < 75:
        return "green"
    if v < 90:
        return "lime"
    if v < 100:
        return "orange"
    return "red"


def bars_chart(x, y, w, h, values, vmin=0, vmax=120, labels=True, highlight=None, id_="BarChart"):
    out = f'<g id="{id_}">'
    if labels:
        for i, lv in enumerate([110, 100, 90, 80, 60]):
            ly = y + h - (lv - vmin) / (vmax - vmin) * h
            out += t(x, ly + 4, str(lv), 10, 400, C["mute"])
            out += f'<line x1="{x + 26}" y1="{ly}" x2="{x + w}" y2="{ly}" stroke="{C["sub"]}" stroke-width="1" stroke-dasharray="1 5" opacity="0.5"/>'
        x0 = x + 34
    else:
        x0 = x
    n = len(values)
    bw = (x + w - x0) / n
    for i, v in enumerate(values):
        bx = x0 + i * bw + bw * 0.22
        bh = (v - vmin) / (vmax - vmin) * h
        fill = f"url(#bar-{bar_color(v)})" if i != highlight else "url(#hatch)"
        out += f'<rect x="{bx:.1f}" y="{y + h - bh:.1f}" width="{bw * 0.56:.1f}" height="{bh:.1f}" rx="{bw * 0.28:.1f}" fill="{fill}"/>'
        if i == highlight:
            out += f'<circle cx="{bx + bw * 0.28:.1f}" cy="{y + h - bh:.1f}" r="4" fill="#fff"/>'
            out += rect(bx - 22, y + h - bh - 40, 66, 26, 13, "#1B2E30", C["stroke"])
            out += t(bx + bw * 0.28, y + h - bh - 22, f"{v} bpm", 11, 600, C["text"], "middle")
    return out + "</g>"


def sparkline(x, y, w, h, vals, color):
    lo, hi = min(vals), max(vals)
    pts = [(x + i * w / (len(vals) - 1), y + h - (v - lo) / max(1, hi - lo) * h) for i, v in enumerate(vals)]
    d = "M" + " L".join(f"{a:.1f} {b:.1f}" for a, b in pts)
    return f'<path d="{d}" stroke="{color}" stroke-width="2" fill="none" stroke-linecap="round" stroke-linejoin="round"/>'


def defs():
    bars = ""
    for name, top, bot in (("green", "#A3E635", "#3F6212"), ("lime", "#FDE047", "#4D7C0F"),
                           ("orange", "#FB923C", "#65A30D"), ("red", "#F43F5E", "#CA8A04")):
        bars += (f'<linearGradient id="bar-{name}" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="{top}"/>'
                 f'<stop offset="1" stop-color="{bot}"/></linearGradient>')
    return f"""<defs>
  <linearGradient id="glass" x1="0" y1="0" x2="0" y2="1">
    <stop offset="0" stop-color="#11292B"/><stop offset="1" stop-color="#0A1517"/>
  </linearGradient>
  <radialGradient id="tealGlow" cx="0.5" cy="0.5" r="0.6">
    <stop offset="0" stop-color="#2DD4BF" stop-opacity="0.35"/><stop offset="1" stop-color="#2DD4BF" stop-opacity="0"/>
  </radialGradient>
  <radialGradient id="ringGlow" cx="0.5" cy="0.5" r="0.5">
    <stop offset="0.6" stop-color="#2DD4BF" stop-opacity="0.18"/><stop offset="1" stop-color="#2DD4BF" stop-opacity="0"/>
  </radialGradient>
  <linearGradient id="waveFade" x1="0" y1="0" x2="1" y2="0">
    <stop offset="0" stop-color="#5EEAD4" stop-opacity="0"/><stop offset="0.25" stop-color="#5EEAD4" stop-opacity="0.5"/>
    <stop offset="0.75" stop-color="#5EEAD4" stop-opacity="1"/><stop offset="1" stop-color="#5EEAD4" stop-opacity="0.2"/>
  </linearGradient>
  <linearGradient id="progress" x1="0" y1="0" x2="1" y2="0">
    <stop offset="0" stop-color="#1E5A57"/><stop offset="1" stop-color="#2B6F6A"/>
  </linearGradient>
  <linearGradient id="bgStripe" x1="0" y1="0" x2="1" y2="0">
    <stop offset="0" stop-color="#2DD4BF" stop-opacity="0"/><stop offset="0.5" stop-color="#2DD4BF" stop-opacity="0.10"/>
    <stop offset="1" stop-color="#2DD4BF" stop-opacity="0"/>
  </linearGradient>
  <linearGradient id="lineFill" x1="0" y1="0" x2="0" y2="1">
    <stop offset="0" stop-color="#5EEAD4" stop-opacity="0.35"/><stop offset="1" stop-color="#5EEAD4" stop-opacity="0"/>
  </linearGradient>
  <pattern id="dots" width="8" height="8" patternUnits="userSpaceOnUse"><circle cx="2" cy="2" r="0.9" fill="#5EEAD4" opacity="0.35"/></pattern>
  <pattern id="hatch" width="5" height="5" patternUnits="userSpaceOnUse" patternTransform="rotate(45)">
    <rect width="5" height="5" fill="#BEF264"/><rect width="2" height="5" fill="#365314"/>
  </pattern>
  <filter id="blur8" x="-30%" y="-30%" width="160%" height="160%"><feGaussianBlur stdDeviation="8"/></filter>
  <filter id="blur3"><feGaussianBlur stdDeviation="3"/></filter>
  {bars}
</defs>"""


def frame(name, body, w=W, h=H, bg=True):
    back = ""
    if bg:
        back = f'<rect id="Background" width="{w}" height="{h}" fill="{C["bg"]}"/>'
        back += f'<rect id="TopGlow" x="-100" y="-260" width="{w + 200}" height="520" fill="url(#tealGlow)" opacity="0.35"/>'
    svg = (f'<svg xmlns="http://www.w3.org/2000/svg" width="{w}" height="{h}" viewBox="0 0 {w} {h}">'
           f'{defs()}<g id="{name}">{back}{body}</g></svg>')
    path = os.path.join(OUT, name + ".svg")
    with open(path, "w", encoding="utf-8") as f:
        f.write(svg)
    print("wrote", os.path.relpath(path))


def status_bar():
    out = '<g id="StatusBar">' + t(28, 30, "9:41", 15, 600)
    out += icon("wifi", 336, 16, 18) + rect(360, 19, 24, 12, 3.5, None, C["text"], 1.2) + rect(362.5, 21.5, 17, 7, 1.5, C["text"])
    return out + "</g>"


def bottom_nav(active):
    items = [("home", "Home", 52), ("history", "History", 132), ("air", "Air", 280), ("settings", "Settings", 360)]
    out = '<g id="BottomNav">' + rect(0, 812, W, 80, 0, "#081011") + f'<line x1="0" y1="812" x2="{W}" y2="812" stroke="{C["stroke"]}"/>'
    for ic, label, cx in items:
        on = label == active
        col = C["teal"] if on else C["mute"]
        if on:
            out += rect(cx - 28, 822, 56, 30, 15, C["tealDeep"])
        out += icon(ic, cx - 11, 826, 22, col) + t(cx, 870, label, 11, 600 if on else 500, col, "middle")
    out += '<g id="FAB-Measure">'
    out += f'<circle cx="206" cy="818" r="38" fill="url(#tealGlow)"/>'
    out += f'<circle cx="206" cy="818" r="30" fill="{C["teal2"]}" stroke="#99F6E4" stroke-width="2"/>'
    out += icon("heart", 194, 806, 24, "#04201D")
    out += t(206, 870, "Measure", 11, 600, C["teal"] if active == "Measure" else C["sub"], "middle")
    return out + "</g></g>"


def home_indicator():
    return rect(145, 878, 122, 4, 2, C["text"], opacity=0.35, id_="HomeIndicator")


# ================================================================ 00 LO-FI
def lofi_screen(ox, oy, title, blocks):
    """Wireframe xám đơn giản – dùng ở bước brainstorm bố cục."""
    out = f'<g id="LoFi-{title}">' + rect(ox, oy, 260, 560, 28, "#FFFFFF", "#9CA3AF", 2)
    out += t(ox + 130, oy - 14, title, 16, 700, "#111827", "middle")
    for b in blocks:
        kind = b[0]
        x, y, w, h = ox + b[1], oy + b[2], b[3], b[4]
        if kind == "box":
            out += rect(x, y, w, h, 10, "#E5E7EB", "#9CA3AF", 1)
            if len(b) > 5:
                out += t(x + w / 2, y + h / 2 + 4, b[5], 11, 500, "#4B5563", "middle")
        elif kind == "circle":
            out += f'<circle cx="{x + w / 2}" cy="{y + h / 2}" r="{w / 2}" fill="#E5E7EB" stroke="#9CA3AF"/>'
            if len(b) > 5:
                out += t(x + w / 2, y + h / 2 + 4, b[5], 11, 500, "#4B5563", "middle")
        elif kind == "line":
            out += rect(x, y, w, 8, 4, "#D1D5DB")
        elif kind == "x":
            out += rect(x, y, w, h, 6, "#F3F4F6", "#9CA3AF", 1)
            out += f'<path d="M{x} {y} L{x + w} {y + h} M{x + w} {y} L{x} {y + h}" stroke="#D1D5DB"/>'
    out += rect(ox, oy + 510, 260, 50, 0, "#F3F4F6", "#9CA3AF", 1)
    for i in range(5):
        out += f'<circle cx="{ox + 30 + i * 50}" cy="{oy + 535}" r="{11 if i == 2 else 7}" fill="#9CA3AF"/>'
    return out + "</g>"


def lofi():
    W0, H0 = 1600, 1440
    body = rect(0, 0, W0, H0, 0, "#F9FAFB")
    body += t(60, 70, "PulseSense — Step 1: Low-fidelity wireframes", 30, 800, "#111827")
    body += t(60, 102, "Paper-style greyscale layouts used to agree on information hierarchy before any colour or styling.", 15, 400, "#4B5563")
    s = [
        ("Dashboard", [("box", 16, 30, 228, 22, "Greeting + device status"), ("box", 16, 64, 228, 110, "HR gauge (Normal/High)"),
                       ("box", 16, 184, 70, 60, "Min"), ("box", 95, 184, 70, 60, "Avg"), ("box", 174, 184, 70, 60, "Max"),
                       ("box", 16, 254, 228, 80, "Weather + AQI + advice"), ("box", 16, 344, 228, 150, "7-day bar chart")]),
        ("Measure", [("circle", 16, 20, 40, 40, "<"), ("circle", 204, 20, 40, 40, "x"), ("circle", 60, 80, 140, 140, "BPM ring"),
                     ("line", 50, 245, 160, 8), ("line", 70, 260, 120, 8), ("box", 16, 290, 228, 130, "Live waveform"),
                     ("box", 16, 440, 228, 50, "Progress  67%")]),
        ("Save sheet", [("box", 0, 200, 260, 310, ""), ("line", 100, 212, 60, 8), ("box", 16, 230, 228, 50, "Avg / Min / Max"),
                        ("box", 16, 290, 228, 60, "Activity tag chips"), ("box", 16, 360, 228, 70, "Note"),
                        ("box", 16, 445, 108, 44, "Discard"), ("box", 136, 445, 108, 44, "Save")]),
        ("History", [("box", 16, 30, 228, 34, "Search"), ("box", 16, 74, 228, 26, "Filter chips"),
                     ("box", 16, 112, 228, 64, "Row: icon | bpm, tag | spark"), ("box", 16, 184, 228, 64, "Row"),
                     ("box", 16, 256, 228, 64, "Row"), ("box", 16, 328, 228, 64, "Row"), ("circle", 196, 450, 48, 48, "+")]),
        ("Detail", [("box", 16, 30, 228, 30, "< Session      edit  del"), ("box", 16, 70, 228, 140, "Sample line chart"),
                    ("box", 16, 220, 108, 60, "Min/Max"), ("box", 136, 220, 108, 60, "SpO2"),
                    ("box", 16, 290, 228, 90, "Environment snapshot"), ("box", 16, 390, 228, 80, "Note + tag")]),
        ("Add / Edit", [("box", 16, 30, 228, 30, "x  Add reading   Save"), ("box", 16, 80, 228, 50, "Heart rate (bpm)"),
                        ("box", 16, 140, 228, 50, "SpO2 % (optional)"), ("box", 16, 200, 228, 50, "Date & time"),
                        ("box", 16, 260, 228, 60, "Activity chips"), ("box", 16, 330, 228, 90, "Note"), ("box", 16, 440, 228, 50, "Save")]),
        ("Air", [("box", 16, 30, 228, 26, "Location"), ("box", 16, 66, 228, 130, "AQI gauge + label"),
                 ("box", 16, 206, 108, 60, "PM2.5"), ("box", 136, 206, 108, 60, "PM10"), ("box", 16, 274, 108, 60, "O3"),
                 ("box", 136, 274, 108, 60, "NO2"), ("box", 16, 344, 228, 70, "Hourly list  >>>"), ("box", 16, 424, 228, 70, "Heart-smart tip")]),
        ("Settings", [("box", 16, 30, 228, 50, "ESP32 IP address"), ("box", 16, 90, 228, 40, "Test connection"),
                      ("box", 16, 140, 228, 40, "Transport: HTTP | WebSocket"), ("box", 16, 190, 228, 40, "Demo mode  [o ]"),
                      ("box", 16, 250, 228, 50, "Age / Max HR"), ("box", 16, 310, 228, 50, "City"), ("box", 16, 420, 228, 40, "Delete all data")]),
    ]
    for i, (title, blocks) in enumerate(s):
        ox = 60 + (i % 4) * 380
        oy = 170 + (i // 4) * 640
        body += lofi_screen(ox, oy, title, blocks)
    frame("00_lowfi_wireframes", body, W0, H0, bg=False)


# ================================================================ 01 DESIGN SYSTEM
def design_system():
    W0, H0 = 1600, 1180
    b = rect(0, 0, W0, H0, 0, C["bg"])
    b += t(60, 80, "PulseSense — Step 2: Design system", 34, 800)
    b += t(60, 114, "Dark, glassy, teal-accented health UI. Every token below maps 1:1 to res/values/colors.xml, dimens.xml and themes.xml.", 15, 400, C["sub"])
    # colours
    b += t(60, 180, "Colour", 20, 700)
    sw = [("bg", "Background"), ("surface", "Surface"), ("card", "Card"), ("stroke", "Stroke"), ("teal", "Primary"),
          ("teal2", "Primary dark"), ("text", "On surface"), ("sub", "Secondary text"), ("mute", "Disabled")]
    for i, (k, label) in enumerate(sw):
        x = 60 + i * 160
        b += f'<g id="Swatch-{label}">' + rect(x, 200, 140, 90, 16, C[k], C["stroke"]) + t(x, 312, label, 13, 600) + t(x, 330, C[k], 12, 400, C["sub"]) + "</g>"
    b += t(60, 380, "Heart-rate zones (semantic)", 20, 700)
    zones = [("blue", "Low  < 60"), ("teal2", "Resting 60–100"), ("green", "Light 100–120"), ("yellow", "Moderate 120–140"),
             ("orange", "Hard 140–160"), ("red", "Peak > 160")]
    for i, (k, label) in enumerate(zones):
        x = 60 + i * 200
        b += f'<g id="Zone-{k}">' + rect(x, 400, 180, 54, 27, C[k]) + t(x + 90, 433, label, 13, 700, "#06100F", "middle") + "</g>"
    b += t(60, 494, "AQI bands use the same ramp: Good · Fair · Moderate · Poor · Very poor · Extremely poor (European AQI)", 13, 400, C["sub"])
    # type
    b += t(60, 560, "Typography (Inter / Roboto fallback)", 20, 700)
    ty = [("Display / 72 Light", 72, 300, "78"), ("Headline / 28 SemiBold", 28, 600, "Heart Rate"),
          ("Title / 18 SemiBold", 18, 600, "Environment · Hawthorn"), ("Body / 15 Regular", 15, 400, "Keep your finger on the sensor"),
          ("Label / 12 Medium", 12, 500, "MIN  ·  AVERAGE  ·  MAX")]
    yy = 640
    for label, size, wt, sample in ty:
        b += t(60, yy, sample, size, wt) + t(560, yy, label, 13, 400, C["sub"])
        yy += max(size + 26, 46)
    # components
    b += t(860, 560, "Components", 20, 700)
    b += circle_btn(890, 620, 30, "back", "IconButton") + circle_btn(960, 620, 30, "mute", "IconButton-Mute")
    b += pill(1020, 600, 110, 40, "Resting", C["tealDeep"], C["teal"], C["teal2"], id_="Chip-Selected")
    b += pill(1140, 600, 110, 40, "Exercise", id_="Chip-Default")
    b += pill(1260, 600, 150, 40, "ESP32 online", dot=C["green"], id_="StatusPill")
    b += card(860, 670, 140, 110, 22, "StatTile") + f'<g transform="translate(876,690)">' + icon("heart", 0, 0, 18, C["teal"]) + "</g>"
    b += t(876, 730, "Min", 12, 500, C["sub"]) + t(876, 762, "81", 28, 500) + t(914, 762, "bpm", 12, 400, C["sub"])
    b += f'<g id="ProgressButton">' + rect(1020, 690, 380, 64, 32, C["card"], C["stroke"]) + rect(1020, 690, 250, 64, 32, "url(#progress)")
    b += t(1210, 729, "Measuring… (67%)", 17, 500, C["text"], "middle") + "</g>"
    b += f'<g id="PrimaryButton">' + rect(860, 800, 260, 56, 28, C["teal2"]) + t(990, 834, "Save session", 16, 700, "#04201D", "middle") + "</g>"
    b += f'<g id="TextField">' + rect(1140, 800, 260, 56, 16, C["surface"], C["stroke"]) + t(1156, 822, "Heart rate (bpm)", 11, 500, C["sub"]) + t(1156, 844, "78", 16, 500) + "</g>"
    b += f'<g id="TextField-Error">' + rect(1140, 876, 260, 56, 16, C["surface"], C["red"], 1.5) + t(1156, 898, "Heart rate (bpm)", 11, 500, C["red"]) + t(1156, 920, "300", 16, 500) + t(1140, 950, "Enter a value between 30 and 220", 11, 500, C["red"]) + "</g>"
    b += t(860, 900, "Icons (Material, shared with res/drawable)", 13, 600, C["sub"])
    for i, name in enumerate(["heart", "home", "history", "air", "settings", "search", "add", "edit", "delete", "wifi", "sun", "drop", "wind", "pin", "refresh", "calendar"]):
        b += icon(name, 860 + (i % 8) * 34, 920 + (i // 8) * 34, 22, C["teal"] if i % 3 == 0 else C["text"])
    b += t(60, 1000, "Spacing 4/8/12/16/20/24 · Radius: chip 999, button 32, card 24, field 16 · Touch targets ≥ 48dp · Contrast ≥ 4.5:1 for body text", 14, 400, C["sub"])
    b += t(60, 1030, "Motion: ring pulses at measured BPM, waveform scrolls at 25 px/s, list items animate via DiffUtil.", 14, 400, C["sub"])
    frame("01_design_system", b, W0, H0, bg=False)


# ================================================================ 10 DASHBOARD
def dashboard():
    b = status_bar()
    b += t(20, 84, "Good evening", 14, 400, C["sub"]) + t(20, 114, "Your heart today", 26, 600)
    b += pill(258, 90, 134, 34, "ESP32 online", dot=C["green"], size=12, id_="DeviceStatus")
    # gauge card
    b += card(20, 140, 372, 236, 28, "Card-CurrentHR", glow=True)
    b += t(44, 182, "Normal", 17, 500) + icon("check", 106, 166, 20, C["green"])
    b += t(170, 186, "78", 34, 400) + t(212, 186, "bpm", 13, 400, C["sub"])
    b += circle_btn(356, 176, 20, "info", "InfoButton", size=20)
    b += gauge(206, 350, 126, 78, id_="Gauge-HR")
    b += t(206, 344, "Last reading · 2 min ago · Resting", 12, 400, C["sub"], "middle")
    # stat tiles
    for i, (lab, val, col) in enumerate((("Min", "71", C["teal2"]), ("Average", "79", C["yellow"]), ("Max", "92", C["orange"]))):
        x = 20 + i * 128
        b += card(x, 392, 116, 96, 22, f"StatTile-{lab}") + icon("heart", x + 14, 406, 18, col)
        b += t(x + 14, 446, lab, 12, 500, C["sub"]) + t(x + 14, 476, val, 26, 400) + t(x + 14 + 15 * len(val), 476, "bpm", 11, 400, C["sub"])
    # environment card
    b += card(20, 504, 372, 120, 24, "Card-Environment")
    b += icon("pin", 36, 518, 16, C["teal"]) + t(56, 531, "Hawthorn · now", 13, 600) + icon("refresh", 362, 516, 18, C["sub"])
    for i, (ic, val, lab, col) in enumerate((("sun", "24°", "Clear", C["yellow"]), ("drop", "62%", "Humidity", C["blue"]), ("air", "42", "AQI · Fair", C["green"]))):
        x = 36 + i * 120
        b += rect(x, 546, 40, 40, 20, C["card2"]) + icon(ic, x + 9, 555, 22, col)
        b += t(x + 50, 563, val, 18, 600) + t(x + 50, 581, lab, 11, 400, C["sub"])
    b += t(36, 610, "Air is fine — a good time for a light outdoor walk.", 12, 400, C["teal"])
    # weekly chart
    b += card(20, 640, 372, 160, 24, "Card-Weekly")
    b += circle_btn(48, 668, 18, "heart", "HRIcon", size=16) + t(76, 673, "Last 7 days", 15, 500)
    b += circle_btn(330, 668, 18, "calendar", "CalBtn", size=16) + circle_btn(370, 668, 18, "arrowUpRight", "OpenHistory", size=16)
    b += bars_chart(36, 694, 340, 92, [72, 76, 80, 84, 78, 88, 74, 93, 79, 82, 98, 101, 95, 88], 50, 115, labels=False, highlight=7)
    b += bottom_nav("Home") + home_indicator()
    frame("10_dashboard", b)


# ================================================================ 11 MEASURE
def measure(progress=0.67, offline=False, name="11_measure_live"):
    b = status_bar()
    b += circle_btn(52, 86, 30, "back", "BackButton") + circle_btn(360, 86, 30, "mute", "MuteButton")
    b += t(206, 92, "Offline" if offline else "Live · HTTP 4 Hz", 13, 500, C["red"] if offline else C["teal"], "middle")
    b += ring(206, 290, 112, grey=offline)
    if offline:
        b += icon("wifi", 182, 250, 48, C["mute"]) + t(206, 330, "No signal", 16, 500, C["sub"], "middle")
    else:
        b += t(198, 318, "78", 76, 300, C["text"], "middle") + icon("heart", 240, 252, 26, C["text"]) + t(258, 318, "bpm", 15, 400, C["sub"], "middle")
    if offline:
        b += card(20, 440, 372, 150, 24, "Card-Error")
        b += icon("error", 40, 462, 26, C["red"]) + t(76, 482, "Can't reach the sensor", 17, 600)
        b += t(40, 516, "No response from 192.168.1.50 within 3 s.", 13, 400, C["sub"])
        b += t(40, 538, "Check that the ESP32 and phone share the same Wi-Fi.", 13, 400, C["sub"])
        b += pill(40, 554, 120, 30, "Retry", C["tealDeep"], C["teal"], C["teal2"], 13, 600)
        b += pill(170, 554, 160, 30, "Use demo sensor", size=13)
        b += t(206, 640, "Your previous sessions are still available in History.", 12, 400, C["mute"], "middle")
    else:
        b += pill(112, 426, 88, 30, "SpO₂ 97%", size=12, id_="Chip-SpO2")
        b += pill(208, 426, 104, 30, "Signal good", size=12, dot=C["green"], id_="Chip-Signal")
        b += t(206, 490, "Keep your finger on the sensor", 14, 400, C["sub"], "middle")
        b += t(206, 510, "for accurate results", 14, 400, C["sub"], "middle")
        b += card(20, 538, 372, 196, 30, "Card-Waveform", glow=True)
        b += rect(36, 554, 340, 164, 22, "url(#dots)", opacity=0.6)
        d, pts = ppg_path(36, 580, 340, 120, phase=0.35)
        b += f'<path id="Waveform" d="{d}" stroke="url(#waveFade)" stroke-width="2.4" fill="none" stroke-linejoin="round"/>'
        px, py = pts[int(len(pts) * 0.72)]
        b += f'<circle cx="{px:.1f}" cy="{py:.1f}" r="9" fill="#5EEAD4" opacity="0.35" filter="url(#blur3)"/><circle cx="{px:.1f}" cy="{py:.1f}" r="4.5" fill="#fff"/>'
        b += f'<g id="ProgressButton">' + rect(20, 752, 372, 66, 33, C["card"], C["stroke"]) + rect(20, 752, 372 * progress, 66, 33, "url(#progress)")
        b += t(206, 792, f"Measuring… ({int(progress * 100)}%)", 18, 500, C["text"], "middle") + "</g>"
    b += home_indicator()
    frame(name, b)


# ================================================================ 12 SAVE SHEET
def save_sheet():
    b = status_bar() + ring(206, 250, 100) + t(200, 276, "79", 64, 300, C["text"], "middle")
    b += rect(0, 0, W, H, 0, "#000", opacity=0.6, id_="Scrim")
    b += '<g id="BottomSheet">' + rect(0, 360, W, 540, 30, C["surface"], C["stroke"]) + rect(186, 372, 40, 5, 2.5, C["mute"])
    b += t(24, 414, "Session complete", 22, 600) + t(24, 438, "30 s · 118 samples · ESP32 sensor", 13, 400, C["sub"])
    for i, (lab, val) in enumerate((("Average", "79"), ("Min", "71"), ("Max", "92"), ("SpO₂", "97%"))):
        x = 24 + i * 92
        b += rect(x, 456, 84, 68, 18, C["card"], C["stroke"]) + t(x + 12, 480, lab, 11, 500, C["sub"]) + t(x + 12, 510, val, 22, 500)
    b += t(24, 556, "What were you doing?", 14, 600)
    chips = [("Resting", True), ("Walking", False), ("Exercise", False), ("After coffee", False), ("Stressed", False), ("Waking up", False)]
    x, y = 24, 570
    for lab, sel in chips:
        w = 18 + len(lab) * 7.6
        if x + w > 390:
            x, y = 24, y + 44
        b += pill(x, y, w, 36, lab, C["tealDeep"] if sel else C["card"], C["teal"] if sel else C["text"], C["teal2"] if sel else None, 13)
        x += w + 8
    b += rect(24, 666, 364, 72, 16, C["card"], C["stroke"]) + t(40, 688, "Note (optional)", 11, 500, C["sub"]) + t(40, 712, "Felt calm after lunch", 15, 400)
    b += icon("air", 24, 750, 16, C["green"]) + t(46, 763, "Saved with 24°C · 62% humidity · AQI 42 (Fair)", 12, 400, C["sub"])
    b += pill(24, 786, 170, 52, "Discard", size=15, weight=600, id_="Btn-Discard")
    b += pill(206, 786, 182, 52, "Save session", C["teal2"], "#04201D", C["teal2"], 15, 700, id_="Btn-Save")
    b += "</g>" + home_indicator()
    frame("12_measure_save_sheet", b)


# ================================================================ 13 HISTORY
ROWS = [
    ("Today", [(79, "Resting", "Normal", "10:42 · SpO₂ 97% · ESP32", C["teal2"], [76, 78, 81, 79, 77, 80, 82, 79]),
               (124, "Exercise", "Moderate", "08:15 · SpO₂ 95% · ESP32", C["yellow"], [98, 110, 118, 126, 131, 124, 120, 116])]),
    ("Yesterday", [(68, "Waking up", "Normal", "06:50 · Manual entry", C["teal2"], [70, 69, 68, 67, 68, 69, 68, 67]),
                   (102, "After coffee", "Light", "14:05 · SpO₂ 98% · Demo", C["green"], [92, 96, 101, 104, 103, 100, 102, 104]),
                   (88, "Stressed", "Normal", "21:30 · SpO₂ 96% · ESP32", C["teal2"], [84, 86, 90, 92, 88, 87, 86, 89])]),
]


def history_row(y, row, swiped=0):
    bpm, tag, zone, meta, col, spark = row
    out = f'<g id="Row-{bpm}-{tag}">'
    if swiped:
        out += rect(20, y, 372, 84, 22, "#4C0519") + icon("delete", 344, y + 30, 24, C["red"]) + t(334, y + 47, "Delete", 12, 600, C["red"], "end")
    x = 20 - swiped
    out += card(x, y, 372, 84, 22, "RowCard")
    out += f'<circle cx="{x + 40}" cy="{y + 42}" r="22" fill="{col}" opacity="0.18"/>' + icon("heart", x + 28, y + 30, 24, col)
    out += t(x + 74, y + 38, str(bpm), 22, 600) + t(x + 74 + 13 * len(str(bpm)) + 4, y + 38, "bpm", 12, 400, C["sub"])
    out += pill(x + 150, y + 21, 18 + len(tag) * 7, 22, tag, C["card2"], col, col, 11, 600)
    out += t(x + 74, y + 62, f"{zone} · {meta}", 12, 400, C["sub"])
    out += sparkline(x + 292, y + 26, 52, 22, spark, col) + icon("chevron", x + 346, y + 30, 22, C["mute"])
    return out + "</g>"


def history(swipe=False, name="13_history_list"):
    b = status_bar() + t(20, 96, "History", 30, 700) + t(20, 120, "12 sessions · avg 84 bpm", 13, 400, C["sub"])
    b += f'<g id="SearchField">' + rect(20, 138, 372, 48, 24, C["surface"], C["stroke"]) + icon("search", 36, 150, 22, C["sub"]) + t(68, 168, "Search notes or tags", 14, 400, C["mute"]) + "</g>"
    x = 20
    for lab, sel in (("All", True), ("Resting", False), ("Exercise", False), ("Manual", False), ("This week", False)):
        w = 24 + len(lab) * 7.5
        b += pill(x, 198, w, 34, lab, C["tealDeep"] if sel else C["card"], C["teal"] if sel else C["text"], C["teal2"] if sel else None, 13)
        x += w + 8
    y = 252
    for header, rows in ROWS:
        b += t(20, y + 12, header.upper(), 11, 600, C["sub"], ls=1.2)
        y += 24
        for i, r in enumerate(rows):
            b += history_row(y, r, 120 if (swipe and header == "Yesterday" and i == 1) else 0)
            y += 94
    if swipe:
        b += f'<g id="Snackbar">' + rect(20, 734, 372, 56, 14, "#E6F2F1") + t(40, 768, "Session deleted", 14, 500, "#06100F") + t(372, 768, "UNDO", 14, 700, "#0F766E", "end") + "</g>"
    else:
        b += f'<g id="FAB-Add"><rect x="316" y="728" width="60" height="60" rx="20" fill="{C["card2"]}" stroke="{C["teal2"]}"/>' + icon("add", 334, 746, 24, C["teal"]) + "</g>"
    b += bottom_nav("History") + home_indicator()
    frame(name, b)


# ================================================================ 15 DETAIL
def detail():
    b = status_bar() + circle_btn(48, 86, 26, "back", "BackButton", size=20)
    b += t(206, 92, "Session", 18, 600, C["text"], "middle")
    b += circle_btn(318, 86, 24, "edit", "EditButton", size=18) + circle_btn(370, 86, 24, "delete", "DeleteButton", icfill=C["red"], size=18)
    b += card(20, 128, 372, 244, 26, "Card-Chart", glow=True)
    b += t(40, 160, "Mon 7 Dec · 10:42", 13, 400, C["sub"]) + t(40, 202, "79", 40, 400) + t(92, 202, "bpm avg", 13, 400, C["sub"])
    b += pill(296, 176, 78, 28, "Normal", C["tealDeep"], C["teal"], C["teal2"], 12, 600)
    vals = [76, 77, 79, 81, 80, 78, 77, 79, 82, 84, 83, 80, 78, 77, 79, 81, 80, 79, 78, 80]
    x0, y0, w0, h0 = 40, 226, 332, 120
    pts = [(x0 + i * w0 / (len(vals) - 1), y0 + h0 - (v - 70) / 18 * h0) for i, v in enumerate(vals)]
    d = "M" + " L".join(f"{a:.1f} {c:.1f}" for a, c in pts)
    b += f'<path d="{d} L{x0 + w0} {y0 + h0} L{x0} {y0 + h0} Z" fill="url(#lineFill)"/>'
    b += f'<path id="LineChart" d="{d}" stroke="{C["teal"]}" stroke-width="2.5" fill="none" stroke-linejoin="round"/>'
    b += t(40, 362, "0 s", 10, 400, C["mute"]) + t(372, 362, "30 s", 10, 400, C["mute"], "end")
    for i, (lab, val, col) in enumerate((("Min", "71", C["teal2"]), ("Max", "92", C["orange"]), ("SpO₂", "97%", C["blue"]))):
        x = 20 + i * 128
        b += card(x, 386, 116, 78, 20, f"Tile-{lab}") + t(x + 14, 412, lab, 12, 500, C["sub"]) + t(x + 14, 446, val, 24, 500, col)
    b += card(20, 478, 372, 128, 24, "Card-EnvSnapshot")
    b += t(40, 506, "Environment at measurement", 14, 600) + t(40, 524, "Open-Meteo · Hawthorn", 11, 400, C["mute"])
    for i, (ic, val, lab, col) in enumerate((("sun", "24°C", "Temp", C["yellow"]), ("drop", "62%", "Humidity", C["blue"]), ("air", "42", "AQI", C["green"]), ("wind", "8.1", "PM2.5", C["purple"]))):
        x = 40 + i * 88
        b += icon(ic, x, 540, 20, col) + t(x, 580, val, 17, 600) + t(x, 596, lab, 11, 400, C["sub"])
    b += card(20, 620, 372, 110, 24, "Card-Note")
    b += t(40, 648, "Note", 14, 600) + pill(300, 630, 74, 26, "Resting", C["card2"], C["teal"], C["teal2"], 11, 600)
    b += t(40, 676, "Felt calm after lunch. Sitting at desk,", 14, 400, C["sub"]) + t(40, 698, "no caffeine today.", 14, 400, C["sub"])
    b += t(40, 720, "Source: ESP32 · 118 samples · HTTP polling", 11, 400, C["mute"])
    b += home_indicator()
    frame("15_session_detail", b)


# ================================================================ 16 ADD / EDIT
def edit_form():
    b = status_bar() + circle_btn(48, 86, 26, "close", "CloseButton", size=20) + t(206, 92, "Add reading", 18, 600, C["text"], "middle")
    b += t(20, 150, "Log a reading taken with another device (e.g. a smartwatch or blood-pressure cuff).", 13, 400, C["sub"])
    # bpm error
    b += f'<g id="Field-BPM-Error">' + rect(20, 170, 372, 64, 16, C["surface"], C["red"], 1.5) + t(36, 194, "Heart rate (bpm) *", 12, 500, C["red"]) + t(36, 220, "300", 18, 500)
    b += icon("error", 356, 190, 22, C["red"]) + t(24, 254, "Enter a value between 30 and 220 bpm", 12, 500, C["red"]) + "</g>"
    b += f'<g id="Field-SpO2">' + rect(20, 270, 372, 64, 16, C["surface"], C["stroke"]) + t(36, 294, "SpO₂ % (optional)", 12, 500, C["sub"]) + t(36, 320, "97", 18, 500) + "</g>"
    b += f'<g id="Field-Date">' + rect(20, 346, 180, 64, 16, C["surface"], C["stroke"]) + t(36, 370, "Date", 12, 500, C["sub"]) + t(36, 396, "07 Dec 2026", 16, 500) + icon("calendar", 164, 368, 20, C["sub"]) + "</g>"
    b += f'<g id="Field-Time">' + rect(212, 346, 180, 64, 16, C["surface"], C["stroke"]) + t(228, 370, "Time", 12, 500, C["sub"]) + t(228, 396, "06:50", 16, 500) + "</g>"
    b += t(20, 444, "Activity", 14, 600)
    x, y = 20, 458
    for lab, sel in (("Resting", False), ("Walking", False), ("Exercise", False), ("After coffee", False), ("Stressed", False), ("Waking up", True)):
        w = 18 + len(lab) * 7.6
        if x + w > 392:
            x, y = 20, y + 44
        b += pill(x, y, w, 36, lab, C["tealDeep"] if sel else C["card"], C["teal"] if sel else C["text"], C["teal2"] if sel else None, 13)
        x += w + 8
    b += f'<g id="Field-Note">' + rect(20, 560, 372, 110, 16, C["surface"], C["stroke"]) + t(36, 584, "Note", 12, 500, C["sub"]) + t(36, 610, "Measured with smartwatch right after", 15, 400) + t(36, 632, "waking up.", 15, 400) + t(376, 658, "48/200", 11, 400, C["mute"], "end") + "</g>"
    b += pill(20, 744, 372, 58, "Save reading", C["mute"], "#1F2A2B", C["mute"], 16, 700, id_="Btn-Save-Disabled")
    b += t(206, 830, "Save is disabled until all required fields are valid", 12, 400, C["mute"], "middle")
    b += home_indicator()
    frame("16_add_edit_validation", b)


# ================================================================ 17 AIR
def air():
    b = status_bar() + t(20, 96, "Air & Weather", 30, 700)
    b += icon("pin", 20, 108, 16, C["teal"]) + t(40, 121, "Hawthorn, VIC · updated 5 min ago", 13, 400, C["sub"])
    b += card(20, 140, 372, 220, 28, "Card-AQI", glow=True)
    b += t(44, 178, "European AQI", 14, 500, C["sub"]) + t(368, 178, "Fair", 15, 700, C["green"], "end")
    b += gauge(206, 330, 118, 42, 0, 100, 16, "Gauge-AQI", ["#2DD4BF", "#84CC16", "#FACC15", "#FB923C", "#F43F5E", "#A21CAF"])
    b += t(206, 312, "42", 46, 300, C["text"], "middle") + t(206, 336, "PM2.5 dominant", 12, 400, C["sub"], "middle")
    polls = [("PM2.5", "8.1", "µg/m³", 0.32, C["green"]), ("PM10", "14.2", "µg/m³", 0.28, C["green"]),
             ("O₃", "61", "µg/m³", 0.5, C["yellow"]), ("NO₂", "12", "µg/m³", 0.15, C["teal2"])]
    for i, (lab, val, unit, f, col) in enumerate(polls):
        x = 20 + (i % 2) * 192
        y = 376 + (i // 2) * 86
        b += card(x, y, 180, 74, 20, f"Pollutant-{lab}") + t(x + 16, y + 26, lab, 13, 600) + t(x + 164, y + 26, unit, 10, 400, C["mute"], "end")
        b += t(x + 16, y + 54, val, 20, 500) + rect(x + 80, y + 46, 84, 6, 3, C["card2"]) + rect(x + 80, y + 46, 84 * f, 6, 3, col)
    b += t(20, 566, "Next 12 hours", 15, 600) + t(392, 566, "Swipe →", 12, 400, C["sub"], "end")
    hours = [("Now", "sun", 24, 42), ("19", "sun", 22, 45), ("20", "cloud", 20, 51), ("21", "cloud", 19, 58), ("22", "cloud", 18, 63)]
    for i, (h, ic, temp, aqi) in enumerate(hours):
        x = 20 + i * 80
        on = i == 0
        b += f'<g id="HourCard-{h}">' + rect(x, 580, 72, 112, 22, C["tealDeep"] if on else C["card"], C["teal2"] if on else C["stroke"])
        b += t(x + 36, 604, h, 12, 600, C["teal"] if on else C["sub"], "middle") + icon(ic, x + 24, 614, 24, C["yellow"] if ic == "sun" else C["sub"])
        b += t(x + 36, 660, f"{temp}°", 16, 600, C["text"], "middle")
        b += f'<circle cx="{x + 22}" cy="{677}" r="4" fill="{C["green"] if aqi < 50 else C["yellow"]}"/>' + t(x + 30, 681, str(aqi), 11, 500, C["sub"]) + "</g>"
    b += card(20, 706, 372, 94, 22, "Card-Tip")
    b += circle_btn(52, 740, 18, "heart", "TipIcon", C["tealDeep"], C["teal"], 16)
    b += t(80, 736, "Heart-smart tip", 14, 600) + t(80, 758, "AQI rises to 63 after 22:00. Your resting", 12, 400, C["sub"])
    b += t(80, 776, "HR is 79 — evening walk before 21:00 is best.", 12, 400, C["sub"])
    b += bottom_nav("Air") + home_indicator()
    frame("17_air_quality", b)


# ================================================================ 18 SETTINGS
def settings():
    b = status_bar() + t(20, 96, "Settings", 30, 700)
    b += t(20, 138, "SENSOR (ESP32 + MAX30102)", 11, 600, C["sub"], ls=1.2)
    b += card(20, 150, 372, 236, 24, "Card-Sensor")
    b += rect(36, 166, 340, 58, 14, C["surface"], C["teal2"], 1.5) + t(52, 188, "Device address", 11, 500, C["teal"]) + t(52, 212, "192.168.1.50", 16, 500)
    b += pill(36, 236, 150, 36, "Test connection", C["tealDeep"], C["teal"], C["teal2"], 13, 600)
    b += icon("check", 198, 244, 18, C["green"]) + t(220, 252, "fw 1.0 · RSSI −58 dBm", 12, 400, C["sub"])
    b += t(36, 298, "Transport", 13, 600)
    b += f'<g id="Segmented-Transport">' + rect(140, 280, 236, 36, 18, C["surface"], C["stroke"]) + rect(142, 282, 116, 32, 16, C["tealDeep"])
    b += t(200, 303, "HTTP poll", 13, 600, C["teal"], "middle") + t(317, 303, "WebSocket", 13, 500, C["sub"], "middle") + "</g>"
    b += t(36, 352, "Demo sensor (no hardware)", 14, 500) + t(36, 370, "Simulated PPG for testing & demos", 11, 400, C["mute"])
    b += f'<g id="Switch-Demo">' + rect(324, 342, 52, 30, 15, C["card2"], C["stroke"]) + f'<circle cx="340" cy="357" r="11" fill="{C["mute"]}"/></g>'
    b += t(20, 420, "PROFILE", 11, 600, C["sub"], ls=1.2)
    b += card(20, 432, 372, 128, 24, "Card-Profile")
    b += t(36, 466, "Age", 14, 500) + t(376, 466, "21 years", 14, 600, C["teal"], "end")
    b += rect(36, 482, 340, 6, 3, C["card2"]) + rect(36, 482, 96, 6, 3, C["teal2"]) + f'<circle cx="132" cy="485" r="9" fill="{C["teal"]}"/>'
    b += t(36, 520, "Estimated max HR", 13, 400, C["sub"]) + t(376, 520, "199 bpm (Tanaka)", 13, 600, C["text"], "end")
    b += t(36, 544, "Zones adapt to your age", 11, 400, C["mute"])
    b += t(20, 594, "LOCATION FOR WEATHER & AIR", 11, 600, C["sub"], ls=1.2)
    b += card(20, 606, 372, 64, 20, "Card-City") + icon("pin", 36, 626, 22, C["teal"]) + t(68, 643, "Hawthorn, VIC", 15, 500) + icon("chevron", 356, 626, 22, C["mute"])
    b += f'<g id="Btn-DeleteAll">' + rect(20, 690, 372, 56, 18, "#1F0A10", "#4C0519") + icon("delete", 40, 706, 22, C["red"]) + t(72, 723, "Delete all sessions", 15, 600, C["red"]) + "</g>"
    b += t(206, 776, "PulseSense 1.0 · Open-Meteo data (CC BY 4.0)", 11, 400, C["mute"], "middle")
    b += bottom_nav("Settings") + home_indicator()
    frame("18_settings", b)


# ================================================================ 20 USER FLOW
def user_flow():
    W0, H0 = 1700, 900
    b = rect(0, 0, W0, H0, 0, "#F8FAFC")
    b += t(60, 70, "PulseSense — Step 4: User flow & prototype links", 30, 800, "#0F172A")
    b += t(60, 102, "Each arrow is a Figma prototype interaction (On tap → Navigate to, Smart animate 250 ms) and a <action> in res/navigation/nav_graph.xml.", 15, 400, "#475569")
    nodes = {
        "dash": (120, 300, "Dashboard", "HomeFragment"),
        "measure": (460, 180, "Measure", "MeasureFragment"),
        "save": (800, 180, "Save sheet", "SaveSessionBottomSheet"),
        "history": (460, 420, "History", "HistoryFragment"),
        "detail": (800, 420, "Session detail", "SessionDetailFragment"),
        "edit": (1140, 420, "Add / Edit", "EditSessionFragment"),
        "air": (460, 660, "Air & Weather", "AirFragment"),
        "settings": (800, 660, "Settings", "SettingsFragment"),
        "esp": (1140, 180, "ESP32 sensor", "HTTP / WebSocket"),
        "meteo": (1140, 660, "Open-Meteo APIs", "forecast + air-quality"),
    }
    edges = [("dash", "measure", "FAB / Start"), ("measure", "save", "100% done"), ("save", "history", "Save → Room insert"),
             ("dash", "history", "Bottom nav"), ("history", "detail", "Tap row"), ("detail", "edit", "Edit icon"),
             ("history", "edit", "FAB +"), ("edit", "detail", "Save → Room update"), ("dash", "air", "Bottom nav"),
             ("dash", "settings", "Bottom nav"), ("measure", "esp", "poll 4 Hz"), ("air", "meteo", "Retrofit"),
             ("settings", "esp", "Test connection")]
    for a, c, lab in edges:
        x1, y1 = nodes[a][0] + 220, nodes[a][1] + 40
        x2, y2 = nodes[c][0], nodes[c][1] + 40
        if x2 <= x1 - 200:
            x1, x2 = nodes[a][0] + 110, nodes[c][0] + 110
            y1, y2 = nodes[a][1] + 80, nodes[c][1]
        mx = (x1 + x2) / 2
        b += f'<path d="M{x1} {y1} C{mx} {y1} {mx} {y2} {x2} {y2}" stroke="#0D9488" stroke-width="2" fill="none" marker-end="url(#arrow)"/>'
        b += rect(mx - 64, (y1 + y2) / 2 - 13, 128, 24, 12, "#FFFFFF", "#99F6E4")
        b += t(mx, (y1 + y2) / 2 + 4, lab, 11, 500, "#0F766E", "middle")
    for k, (x, y, title, sub) in nodes.items():
        ext = k in ("esp", "meteo")
        b += rect(x, y, 220, 80, 18, "#ECFEFF" if ext else "#FFFFFF", "#0E7490" if ext else "#0F172A", 2, dash="6 4" if ext else None)
        b += t(x + 110, y + 36, title, 17, 700, "#0F172A", "middle") + t(x + 110, y + 58, sub, 12, 400, "#64748B", "middle")
    svg_defs = '<marker id="arrow" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="7" markerHeight="7" orient="auto-start-reverse"><path d="M0 0L10 5L0 10z" fill="#0D9488"/></marker>'
    b = b.replace("", "", 1)
    frame("20_user_flow", f"<defs>{svg_defs}</defs>" + b, W0, H0, bg=False)


if __name__ == "__main__":
    lofi()
    design_system()
    dashboard()
    measure()
    measure(offline=True, name="14_measure_offline")
    save_sheet()
    history()
    history(swipe=True, name="13b_history_swipe_delete")
    detail()
    edit_form()
    air()
    settings()
    user_flow()
