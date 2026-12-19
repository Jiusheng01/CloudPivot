#!/usr/bin/env python3
"""CloudPivot brand mark exploration (three original concepts).

Renders vector-like geometric marks with Pillow at high supersampling.
Canvas convention: 108 x 108 units (Android adaptive icon viewport).
"""
from PIL import Image, ImageDraw, ImageFilter
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / "docs" / "brand" / "concepts"
OUT.mkdir(parents=True, exist_ok=True)

U = 108.0
S = 16  # supersample pixels per unit


def hex2rgb(h):
    h = h.lstrip("#")
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))


def lerp(a, b, t):
    return tuple(int(round(a[i] + (b[i] - a[i]) * t)) for i in range(3))


def gradient(w, h, c1, c2, c3=None):
    c1, c2 = hex2rgb(c1), hex2rgb(c2)
    c3 = hex2rgb(c3) if c3 else None
    g = Image.new("RGB", (w, h))
    px = g.load()
    for y in range(h):
        for x in range(w):
            t = (x + y * 1.15) / (w + h * 1.15)
            if c3:
                px[x, y] = lerp(c1, c2, min(1, t * 2)) if t < 0.5 else lerp(c2, c3, (t - 0.5) * 2)
            else:
                px[x, y] = lerp(c1, c2, t)
    return g


def new_mask(n):
    return Image.new("L", (n, n), 0)


def P(v):
    return v * S


def ellipse(mask, cx, cy, r):
    d = ImageDraw.Draw(mask)
    d.ellipse([P(cx - r), P(cy - r), P(cx + r), P(cy + r)], fill=255)


def rrect(mask, x0, y0, x1, y1, r):
    d = ImageDraw.Draw(mask)
    d.rounded_rectangle([P(x0), P(y0), P(x1), P(y1)], radius=P(r), fill=255)


def ring(mask, cx, cy, r_out, r_in):
    ellipse(mask, cx, cy, r_out)
    d = ImageDraw.Draw(mask)
    d.ellipse([P(cx - r_in), P(cy - r_in), P(cx + r_in), P(cy + r_in)], fill=0)


def minus(dst, src):
    from PIL import ImageChops
    return ImageChops.subtract(dst, src)


def union(*masks):
    from PIL import ImageChops
    out = masks[0]
    for m in masks[1:]:
        out = ImageChops.lighter(out, m)
    return out


def rotate(layer, angle):
    return layer.rotate(angle, resample=Image.BICUBIC, center=(layer.width / 2, layer.height / 2))


def cloud_mask(n, shrink=1.0, dx=0.0, dy=0.0, cx=54.0, cy=55.0):
    """Union cloud silhouette: wide base + three rounded lobes."""
    m = new_mask(n)
    def X(v): return cx + (v - cx) * shrink + dx
    def Y(v): return cy + (v - cy) * shrink + dy
    # base
    x0, y0, x1, y1 = X(23.5), Y(50.5), X(84.5), Y(75.5)
    rrect(m, x0, y0, x1, y1, 12.5 * shrink)
    ellipse(m, X(41.5), Y(51.0), 13.8 * shrink)
    ellipse(m, X(60.0), Y(43.5), 17.0 * shrink)
    ellipse(m, X(75.0), Y(54.5), 12.0 * shrink)
    return m


def compose(bg, mark_mask, color="#FFFFFF", extra_layer=None):
    n = bg.width
    fg = Image.new("RGBA", (n, n), (0, 0, 0, 0))
    fg.paste(Image.new("RGBA", (n, n), hex2rgb(color) + (255,)), (0, 0), mark_mask)
    if extra_layer is not None:
        fg = Image.alpha_composite(fg, extra_layer)
    tile = Image.alpha_composite(bg.convert("RGBA"), fg)
    # rounded tile mask for presentation
    mask = Image.new("L", (n, n), 0)
    ImageDraw.Draw(mask).rounded_rectangle([0, 0, n - 1, n - 1], radius=int(n * 0.225), fill=255)
    out = Image.new("RGBA", (n, n), (0, 0, 0, 0))
    out.paste(tile, (0, 0), mask)
    return out


def brand_bg(n, dark=False):
    g = gradient(512, 512, "#173B70", "#1E4FA8", "#2563EB") if not dark else gradient(512, 512, "#0B1B33", "#12305C", "#1B4BB8")
    g = g.resize((n, n), Image.LANCZOS)
    # soft top-left highlight
    hl = Image.new("RGBA", (n, n), (0, 0, 0, 0))
    hd = ImageDraw.Draw(hl)
    hd.ellipse([-n * 0.35, -n * 0.45, n * 0.75, n * 0.55], fill=(255, 255, 255, 22))
    hl = hl.filter(ImageFilter.GaussianBlur(n * 0.09))
    return Image.alpha_composite(g.convert("RGBA"), hl).convert("RGB")


def mark_option1(n):
    """Cloud Core (selected): filled cloud with a diamond pivot cutout and core dot."""
    cloud = cloud_mask(n)
    cut = new_mask(n)
    r, cy = 13.0, 58.0
    ImageDraw.Draw(cut).rounded_rectangle(
        [P(54 - r * 0.707), P(cy - r * 0.707), P(54 + r * 0.707), P(cy + r * 0.707)],
        radius=P(2.6), fill=255)
    cut = cut.rotate(45, resample=Image.BICUBIC, center=(P(54), P(cy)))
    mark = minus(cloud, cut)
    dot = new_mask(n)
    ellipse(dot, 54, cy, 3.2)
    return union(mark, dot)


def mark_option2(n):
    """Pivot Loop: outlined cloud + compass pivot diamond at the core."""
    outer = cloud_mask(n)
    inner = cloud_mask(n, shrink=0.86, dy=0.2)
    outline = minus(outer, inner)
    # pivot: solid rounded diamond (rotated square) with small notches cut in four directions
    d = new_mask(n)
    ImageDraw.Draw(d).rounded_rectangle([P(54 - 8.4), P(57 - 8.4), P(54 + 8.4), P(57 + 8.4)], radius=P(2.2), fill=255)
    d = d.rotate(45, resample=Image.BICUBIC, center=(P(54), P(57)))
    # small circle cut in center to hint orbit
    hole = new_mask(n)
    ellipse(hole, 54, 57, 2.6)
    return union(outline, minus(d, hole))


def mark_option3(n):
    """Linked Cloud: two interlocking rounded links + pivot node forming a cloud silhouette."""
    # thick cloud arc outline (C-shaped orbit) + solid cloud lobe + central node
    outer = cloud_mask(n)
    inner = cloud_mask(n, shrink=0.80, dx=-1.0, dy=-0.6)
    loop = minus(outer, inner)
    # pivot ring: white outer ring with background hole, centered to the right-bottom
    node = new_mask(n)
    ellipse(node, 62.5, 59.5, 9.2)
    hole = new_mask(n)
    ellipse(hole, 62.5, 59.5, 4.3)
    node = minus(node, hole)
    # connector bridge from loop to node
    bridge = new_mask(n)
    ImageDraw.Draw(bridge).rounded_rectangle([P(46), P(55.5), P(64), P(63.2)], radius=P(3.8), fill=255)
    mark = minus(union(loop, node, bridge), hole)
    # dot in center of pivot
    dot = new_mask(n)
    ellipse(dot, 62.5, 59.5, 1.8)
    return union(mark, dot)


def make_sheet():
    n = 512
    bg = brand_bg(n)
    bg_dark = brand_bg(n, True)
    options = [("01 云核 Cloud Core", mark_option1), ("02 枢环 Pivot Loop", mark_option2), ("03 云链 Linked Cloud", mark_option3)]
    sheet = Image.new("RGB", (n * 3 + 4 * 32, n + 2 * 48 + 190), "#F5F7FA")
    d = ImageDraw.Draw(sheet)
    try:
        from PIL import ImageFont
        f1 = ImageFont.truetype("C:/Windows/Fonts/msyhbd.ttc", 26)
        f2 = ImageFont.truetype("C:/Windows/Fonts/msyh.ttc", 18)
    except Exception:
        f1 = f2 = None
    for i, (label, fn) in enumerate(options):
        x = 32 + i * (n + 32)
        # background tile at n
        tile_bg = bg.resize((n, n), Image.LANCZOS)
        m = fn(n * 1)
        # fn uses S px/unit: n*1 must equal 108*S=1728. Scale masks appropriately.
        mark = fn(1728).resize((n, n), Image.LANCZOS)
        tile = Image.new("RGBA", (n, n), (0, 0, 0, 0))
        tile.paste(tile_bg.convert("RGBA"), (0, 0), Image.new("L", (n, n), 255))
        tile = compose(tile_bg, mark)
        sheet.paste(tile, (x, 48), tile)
        d.text((x, 48 + n + 12), label, font=f1, fill="#173B70")
        # small previews: 96 tile, 48 tile and monochrome
        small = tile.resize((96, 96), Image.LANCZOS)
        sheet.paste(small, (x, 48 + n + 64), small)
        small48 = tile.resize((48, 48), Image.LANCZOS)
        sheet.paste(small48, (x + 112, 48 + n + 88), small48)
        # monochrome mark on light
        mono_m = fn(1728).resize((96, 96), Image.LANCZOS)
        mono = Image.new("RGBA", (96, 96), (0, 0, 0, 0))
        mono.paste(Image.new("RGBA", (96, 96), hex2rgb("#173B70") + (255,)), (0, 0), mono_m)
        sheet.paste(mono, (x + 188, 48 + n + 64), mono)
        # dark background preview
        dark = brand_bg(n, True).resize((96, 96), Image.LANCZOS)
        dk = compose(dark, mono_m)
        sheet.paste(dk.resize((64, 64), Image.LANCZOS), (x + 304, 48 + n + 80), dk.resize((64, 64), Image.LANCZOS))
    out = OUT / "logo-options-contact-sheet.png"
    sheet.save(out)
    print(out)


if __name__ == "__main__":
    make_sheet()
