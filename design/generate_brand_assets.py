#!/usr/bin/env python3
"""Generate final CloudPivot (云枢) brand assets and Android launcher resources.

Selected concept: 01 云核 (Cloud Core) — a solid cloud with a diamond pivot cutout.
All artwork is original geometric construction; no third-party logo resources are used.
"""
from __future__ import annotations

import shutil
from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = Path(__file__).resolve().parent.parent
RES = ROOT / "app" / "src" / "main" / "res"
BRAND = ROOT / "docs" / "brand"
EXPORTS = BRAND / "exports"
CONCEPTS = BRAND / "concepts"
for d in (BRAND, EXPORTS, CONCEPTS):
    d.mkdir(parents=True, exist_ok=True)

# ---- geometry (108 x 108 adaptive-icon viewport) ----
S = 16  # supersample scale -> 1728 px master mask
VIEW = 108.0


def hex2rgb(h: str):
    h = h.lstrip("#")
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))


def lerp(a, b, t):
    return tuple(int(round(a[i] + (b[i] - a[i]) * t)) for i in range(3))


def gradient_rgb(w: int, h: int, stops, weight_y=1.15) -> Image.Image:
    cols = [hex2rgb(c) for c in stops]
    g = Image.new("RGB", (w, h))
    px = g.load()
    segments = len(cols) - 1
    for y in range(h):
        for x in range(w):
            t = (x + y * weight_y) / (w + h * weight_y)
            seg_t = min(segments - 1e-6, max(0.0, t * segments))
            i = int(seg_t)
            local = seg_t - i
            px[x, y] = lerp(cols[i], cols[i + 1], local)
    return g


def P(v: float) -> float:
    return v * S


def new_mask(n: int) -> Image.Image:
    return Image.new("L", (n, n), 0)


def cloud_mask(n: int, scale: float = 1.0, cx: float = 54.0, cy: float = 54.0) -> Image.Image:
    """Cloud silhouette: rounded base + three lobes, scaled around (54,54)."""
    m = new_mask(n)

    def tx(v):
        return P(cx + (v - cx) * scale)

    def ty(v):
        return P(cy + (v - cy) * scale)

    d = ImageDraw.Draw(m)
    # base rounded rectangle (23.5,50.5)-(84.5,75.5), r=12.5
    d.rounded_rectangle([tx(23.5), ty(50.5), tx(84.5), ty(75.5)], radius=P(12.5 * scale), fill=255)
    for ccx, ccy, r in ((41.5, 51.0, 13.8), (60.0, 43.5, 17.0), (75.0, 54.5, 12.0)):
        d.ellipse([tx(ccx - r), ty(ccy - r), tx(ccx + r), ty(ccy + r)], fill=255)
    return m


FINAL_SCALE = 1.0
FINAL_DX = -1.25  # optical centering: cloud bbox x 23.5..87.0 -> centered on 54
FINAL_DY = 3.0    # optical centering: cloud bbox y 26.5..75.5 -> centered on 54


def mark_mask(n: int, scale: float = FINAL_SCALE, dx: float = FINAL_DX, dy: float = FINAL_DY) -> Image.Image:
    """Final Cloud Core mark: cloud minus diamond pivot + core dot.

    The render target is normalized to n x n regardless of pixel size; geometry is
    authored in 108-unit coordinates. dx/dy shift the whole mark in 108 units.
    """
    from PIL import ImageChops

    k = n / VIEW

    def tx(v):
        return (v * scale + dx) * k

    def ty(v):
        return (v * scale + dy) * k

    cloud = new_mask(n)
    d = ImageDraw.Draw(cloud)

    def rect(x0, y0, x1, y1, r, fill=255):
        d.rounded_rectangle([tx(x0), ty(y0), tx(x1), ty(y1)], radius=r * scale * k, fill=fill)

    def ell(cx, cy, r, fill=255):
        d.ellipse([tx(cx - r), ty(cy - r), tx(cx + r), ty(cy + r)], fill=fill)

    rect(23.5, 50.5, 84.5, 75.5, 12.5)
    for ccx, ccy, r in ((41.5, 51.0, 13.8), (60.0, 43.5, 17.0), (75.0, 54.5, 12.0)):
        ell(ccx, ccy, r)

    # diamond cutout: rounded square rotated 45 deg around (54,58)
    cut = Image.new("L", (n, n), 0)
    cd = ImageDraw.Draw(cut)
    half = 13.0 * 0.70710678
    cd.rounded_rectangle(
        [tx(54 - half), ty(58 - half), tx(54 + half), ty(58 + half)],
        radius=2.6 * scale * k, fill=255)
    cut = cut.rotate(45, resample=Image.BICUBIC, center=(tx(54), ty(58)))
    cloud = ImageChops.subtract(cloud, cut)

    # core dot
    dot = Image.new("L", (n, n), 0)
    dd = ImageDraw.Draw(dot)
    dd.ellipse([tx(54 - 3.2), ty(58 - 3.2), tx(54 + 3.2), ty(58 + 3.2)], fill=255)
    return ImageChops.lighter(cloud, dot)


def background_rgba(n: int, dark: bool = False) -> Image.Image:
    stops = ("#0B1B33", "#12305C", "#1B4BB8") if dark else ("#173B70", "#1E4FA8", "#2563EB")
    g = gradient_rgb(512, 512, stops).resize((n, n), Image.LANCZOS)
    hl = Image.new("RGBA", (n, n), (0, 0, 0, 0))
    hd = ImageDraw.Draw(hl)
    hd.ellipse([-n * 0.35, -n * 0.45, n * 0.75, n * 0.55], fill=(255, 255, 255, 22))
    hl = hl.filter(ImageFilter.GaussianBlur(max(1, int(n * 0.09))))
    return Image.alpha_composite(g.convert("RGBA"), hl)


def rounded_mask(n: int, radius_ratio: float = 0.225) -> Image.Image:
    m = Image.new("L", (n, n), 0)
    ImageDraw.Draw(m).rounded_rectangle([0, 0, n - 1, n - 1], radius=int(n * radius_ratio), fill=255)
    return m


def circle_mask(n: int) -> Image.Image:
    m = Image.new("L", (n, n), 0)
    ImageDraw.Draw(m).ellipse([1, 1, n - 2, n - 2], fill=255)
    return m


def colored_mark(mask_l: Image.Image, color: str, size: int) -> Image.Image:
    layer = Image.new("RGBA", mask_l.size, hex2rgb(color) + (255,))
    layer.putalpha(mask_l)
    if layer.size != (size, size):
        layer = layer.resize((size, size), Image.LANCZOS)
    return layer


def tile_icon(size: int, dark: bool = False, round_icon: bool = False, mark_scale: float = 1.0) -> Image.Image:
    """Rounded-tile legacy/master icon. Render at `size`."""
    render = max(1024, size * 2)
    bg = background_rgba(render, dark)
    mark = mark_mask(render, scale=mark_scale)
    fg = colored_mark(mark, "#FFFFFF", render)
    tile = Image.alpha_composite(bg, fg)
    mask = circle_mask(render) if round_icon else rounded_mask(render, 0.225)
    out = Image.new("RGBA", (render, render), (0, 0, 0, 0))
    out.paste(tile, (0, 0), mask)
    return out.resize((size, size), Image.LANCZOS)


def adaptive_foreground(size: int, monochrome: bool = False) -> Image.Image:
    render = max(864, size * 2)
    mark = mark_mask(render, scale=1.0)
    # Full-bleed 108dp canvas; transparent background, white mark inside 66dp safe zone.
    return colored_mark(mark, "#FFFFFF", size)


def save_rgb(img: Image.Image, path: Path):
    path.parent.mkdir(parents=True, exist_ok=True)
    img.convert("RGB").save(path, "PNG", optimize=True)


def save_rgba(img: Image.Image, path: Path):
    path.parent.mkdir(parents=True, exist_ok=True)
    img.save(path, "PNG", optimize=True)


def font(path: str, size: int) -> ImageFont.FreeTypeFont:
    return ImageFont.truetype(path, size)


def text_spaced(draw: ImageDraw.ImageDraw, xy, text: str, fnt, fill, spacing: float = 0):
    x, y = xy
    for ch in text:
        draw.text((x, y), ch, font=fnt, fill=fill)
        x += draw.textlength(ch, font=fnt) + spacing
    return x


# ---------------------------------------------------------------------------
# 1) Concept proposals & comparison sheet
# ---------------------------------------------------------------------------
def proposal_2(n: int) -> Image.Image:
    """Pivot Loop: outlined cloud + solid diamond pivot with hole."""
    from PIL import ImageChops

    outer = markless_cloud(n)
    inner = cloud_mask(n, scale=0.86)
    inner = ImageChops.offset(inner, 0, int(P(0.2)))
    outline = ImageChops.subtract(outer, inner)
    d = Image.new("L", (n, n), 0)
    ImageDraw.Draw(d).rounded_rectangle([P(54 - 8.4), P(57 - 8.4), P(54 + 8.4), P(57 + 8.4)], radius=P(2.2), fill=255)
    d = d.rotate(45, resample=Image.BICUBIC, center=(P(54), P(57)))
    hole = Image.new("L", (n, n), 0)
    ImageDraw.Draw(hole).ellipse([P(54 - 2.6), P(57 - 2.6), P(54 + 2.6), P(57 + 2.6)], fill=0)
    # cut hole
    hole_fill = Image.new("L", (n, n), 0)
    ImageDraw.Draw(hole_fill).ellipse([P(54 - 2.6), P(57 - 2.6), P(54 + 2.6), P(57 + 2.6)], fill=255)
    d = ImageChops.subtract(d, hole_fill)
    return ImageChops.lighter(outline, d)


def markless_cloud(n: int) -> Image.Image:
    return cloud_mask(n)


def proposal_3(n: int) -> Image.Image:
    """Linked Cloud: outlined cloud + ring/bridge pivot node."""
    from PIL import ImageChops

    outer = cloud_mask(n)
    inner = cloud_mask(n, scale=0.80)
    inner = ImageChops.offset(inner, int(-P(1.0)), int(-P(0.6)))
    loop = ImageChops.subtract(outer, inner)
    node = Image.new("L", (n, n), 0)
    nd = ImageDraw.Draw(node)
    nd.ellipse([P(62.5 - 9.2), P(59.5 - 9.2), P(62.5 + 9.2), P(59.5 + 9.2)], fill=255)
    hole = Image.new("L", (n, n), 0)
    ImageDraw.Draw(hole).ellipse([P(62.5 - 4.3), P(59.5 - 4.3), P(62.5 + 4.3), P(59.5 + 4.3)], fill=255)
    node = ImageChops.subtract(node, hole)
    bridge = Image.new("L", (n, n), 0)
    ImageDraw.Draw(bridge).rounded_rectangle([P(46), P(55.5), P(64), P(63.2)], radius=P(3.8), fill=255)
    mark = ImageChops.subtract(ImageChops.lighter(ImageChops.lighter(loop, node), bridge), hole)
    dot = Image.new("L", (n, n), 0)
    ImageDraw.Draw(dot).ellipse([P(62.5 - 1.8), P(59.5 - 1.8), P(62.5 + 1.8), P(59.5 + 1.8)], fill=255)
    return ImageChops.lighter(mark, dot)


def build_proposals():
    from PIL import ImageChops

    n = 1024
    bg = background_rgba(n, False).convert("RGB")
    props = [
        ("logo-option-1-cloud-core.png", "01 云核 Cloud Core", mark_mask(1728, 1.0)),
        ("logo-option-2-pivot-loop.png", "02 枢环 Pivot Loop", proposal_2(1728)),
        ("logo-option-3-linked-cloud.png", "03 云链 Linked Cloud", proposal_3(1728)),
    ]
    tiles = []
    for fname, label, mask in props:
        fg = colored_mark(mask.resize((n, n), Image.LANCZOS), "#FFFFFF", n)
        full = Image.alpha_composite(bg.convert("RGBA"), fg)
        out = Image.new("RGBA", (n, n), (0, 0, 0, 0))
        out.paste(full, (0, 0), rounded_mask(n, 0.225))
        tiles.append((fname, label, out, mask.resize((n, n), Image.LANCZOS)))
        # Keep individual proposal images at 1024 (compressed RGBA, optimized)
        out.save(CONCEPTS / fname, "PNG", optimize=True)

    # Comparison sheet with large tile, 96px, 48px, monochrome and dark previews
    cell = 512
    pad = 36
    sheet_w = cell * 3 + pad * 4
    sheet_h = 86 + cell + 210
    sheet = Image.new("RGB", (sheet_w, sheet_h), "#F5F7FA")
    d = ImageDraw.Draw(sheet)
    f_title = font("C:/Windows/Fonts/msyhbd.ttc", 26)
    f_caption = font("C:/Windows/Fonts/msyh.ttc", 17)
    d.text((pad, 22), "云枢 CloudPivot · APP Logo 三方案比较（108dp 自适应图标网格）", font=f_title, fill="#173B70")
    for i, (fname, label, tile, mask) in enumerate(tiles):
        x = pad + i * (cell + pad)
        y = 76
        big = tile.resize((cell, cell), Image.LANCZOS)
        sheet.paste(big, (x, y), big)
        d.text((x, y + cell + 12), label, font=f_title, fill="#173B70")
        small = big.resize((96, 96), Image.LANCZOS)
        sheet.paste(small, (x, y + cell + 58), small)
        s48 = big.resize((48, 48), Image.LANCZOS)
        sheet.paste(s48, (x + 108, y + cell + 82), s48)
        # monochrome on light
        mono = colored_mark(mask.resize((96, 96), Image.LANCZOS), "#173B70", 96)
        sheet.paste(mono, (x + 176, y + cell + 58), mono)
        # dark background + white mark
        dark = background_rgba(128, True).resize((96, 96), Image.LANCZOS)
        dm = colored_mark(mask.resize((96, 96), Image.LANCZOS), "#FFFFFF", 96)
        dk = Image.alpha_composite(dark, dm)
        sheet.paste(dk, (x + 292, y + cell + 58), dk)
        d.text((x + 108, y + cell + 142), "48 px", font=f_caption, fill="#6B7280")
        d.text((x + 176, y + cell + 164), "单色 / 浅底", font=f_caption, fill="#6B7280")
        d.text((x + 292, y + cell + 164), "深色 / 壁纸", font=f_caption, fill="#6B7280")
    sheet.save(CONCEPTS / "logo-comparison.png", "PNG", optimize=True)


# ---------------------------------------------------------------------------
# 2) Final masters, lockup, preview sheet
# ---------------------------------------------------------------------------
def build_masters():
    # 1024 tile master
    master = tile_icon(1024, dark=False, round_icon=False, mark_scale=1.0)
    save_rgba(master, BRAND / "cloudpivot-logo-master-1024.png")

    # transparent standalone marks
    for name, color in (("cloudpivot-logo-mark-white-1024.png", "#FFFFFF"), ("cloudpivot-logo-mark-blue-1024.png", "#173B70")):
        m = mark_mask(1728, 1.0).resize((1024, 1024), Image.LANCZOS)
        save_rgba(colored_mark(m, color, 1024), BRAND / name)

    # SVG vector masters (tile + standalone mark)
    svg_defs = '''<defs>
    <linearGradient id="cpBg" x1="0" y1="0" x2="1" y2="1">
      <stop offset="0" stop-color="#173B70"/>
      <stop offset="0.5" stop-color="#1E4FA8"/>
      <stop offset="1" stop-color="#2563EB"/>
    </linearGradient>
    <mask id="cpMark">
      <g transform="translate(-1.25 3)">
        <rect x="23.5" y="50.5" width="61" height="25" rx="12.5" fill="#fff"/>
        <circle cx="41.5" cy="51" r="13.8" fill="#fff"/>
        <circle cx="60" cy="43.5" r="17" fill="#fff"/>
        <circle cx="75" cy="54.5" r="12" fill="#fff"/>
        <rect x="44.81" y="48.81" width="18.38" height="18.38" rx="2.6" transform="rotate(45 54 58)" fill="#000"/>
        <circle cx="54" cy="58" r="3.2" fill="#fff"/>
      </g>
    </mask>
  </defs>'''
    svg_tile = f'''<svg xmlns="http://www.w3.org/2000/svg" width="1024" height="1024" viewBox="0 0 108 108">
  <title>云枢 CloudPivot App Icon</title>
  {svg_defs}
  <rect width="108" height="108" rx="24.3" fill="url(#cpBg)"/>
  <rect width="108" height="108" fill="#FFFFFF" mask="url(#cpMark)"/>
</svg>
'''
    (BRAND / "cloudpivot-logo-master.svg").write_text(svg_tile, encoding="utf-8")
    svg_mark = f'''<svg xmlns="http://www.w3.org/2000/svg" width="1024" height="1024" viewBox="0 0 108 108">
  <title>云枢 CloudPivot Mark</title>
  {svg_defs}
  <rect width="108" height="108" fill="#173B70" mask="url(#cpMark)"/>
</svg>
'''
    (BRAND / "cloudpivot-logo-mark.svg").write_text(svg_mark, encoding="utf-8")

    # Horizontal brand lockup
    W, H = 1800, 640
    lk = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    tile = tile_icon(400, dark=False)
    lk.alpha_composite(tile, (90, 120))
    ld = ImageDraw.Draw(lk)
    f_cn = font("C:/Windows/Fonts/msyhbd.ttc", 190)
    f_en = font("C:/Windows/Fonts/segoeuib.ttf", 86)
    f_tag = font("C:/Windows/Fonts/msyh.ttc", 38)
    ld.text((560, 125), "云枢", font=f_cn, fill="#173B70")
    text_spaced(ld, (572, 365), "CloudPivot", f_en, "#2563EB", spacing=5)
    ld.rounded_rectangle([574, 488, 650, 494], radius=3, fill="#2563EB")
    ld.text((674, 465), "企业移动办公客户端", font=f_tag, fill="#6B7280")
    save_rgba(lk, BRAND / "cloudpivot-logo-lockup.png")


def build_preview():
    W, H = 1760, 1120
    sheet = Image.new("RGB", (W, H), "#F5F7FA")
    d = ImageDraw.Draw(sheet)
    f_h1 = font("C:/Windows/Fonts/msyhbd.ttc", 38)
    f_h2 = font("C:/Windows/Fonts/msyhbd.ttc", 24)
    f_cap = font("C:/Windows/Fonts/msyh.ttc", 19)
    f_small = font("C:/Windows/Fonts/msyh.ttc", 16)
    d.text((64, 46), "云枢 CloudPivot · Android 图标适配预览", font=f_h1, fill="#173B70")
    d.text((64, 106), "108dp 自适应图标体系：圆形 / 圆角方形 / 超椭圆 / 方形遮罩、单色主题图标与深色模式", font=f_cap, fill="#6B7280")

    def card(box, radius=24, fill="#FFFFFF", outline="#E5E7EB"):
        x0, y0, x1, y1 = box
        w, h = x1 - x0, y1 - y0
        c = Image.new("RGBA", (w, h), (0, 0, 0, 0))
        ImageDraw.Draw(c).rounded_rectangle([0, 0, w - 1, h - 1], radius=radius, fill=fill, outline=outline, width=2)
        sheet.paste(c, (x0, y0), c)

    master = tile_icon(1024, False)

    def masked_tile(mask, size=240):
        render = 1024
        bg = background_rgba(render, False)
        fg = colored_mark(mark_mask(render, 1.0), "#FFFFFF", render)
        full = Image.alpha_composite(bg, fg)
        if mask == "circle":
            m = circle_mask(render)
        elif mask == "squircle":
            m = Image.new("L", (render, render), 0)
            ImageDraw.Draw(m).rounded_rectangle([0, 0, render - 1, render - 1], radius=int(render * 0.30), fill=255)
        elif mask == "rrect":
            m = rounded_mask(render, 0.20)
        else:
            m = Image.new("L", (render, render), 255)
        out = Image.new("RGBA", (render, render), (0, 0, 0, 0))
        out.paste(full, (0, 0), m)
        return out.resize((size, size), Image.LANCZOS)

    # Row 1: launcher masks
    d.text((64, 162), "启动器遮罩适配", font=f_h2, fill="#1F2937")
    y0 = 206
    card((64, y0, W - 64, y0 + 356))
    labels = [("circle", "圆形遮罩"), ("squircle", "HyperOS 超椭圆"), ("rrect", "圆角方形"), ("square", "方形")]
    for i, (mask, lab) in enumerate(labels):
        cx = 108 + i * 252
        t = masked_tile(mask, 232)
        sheet.paste(t, (cx, y0 + 28), t)
        tw = d.textlength(lab, font=f_cap)
        d.text((cx + (232 - tw) / 2, y0 + 290), lab, font=f_cap, fill="#4B5563")
    # master on the right
    hero = master.resize((272, 272), Image.LANCZOS)
    sheet.paste(hero, (1310, y0 + 26), hero)
    tw = d.textlength("1024 × 1024 母版", font=f_cap)
    d.text((1310 + (272 - tw) / 2, y0 + 304), "1024 × 1024 母版", font=f_cap, fill="#4B5563")

    # Row 2: size ladder, themed monochrome, dark wallpaper
    y1 = 602
    d.text((64, y1 - 36), "缩放、单色主题与深色壁纸", font=f_h2, fill="#1F2937")
    card((64, y1, W - 64, y1 + 438))
    d.text((104, y1 + 24), "桌面图标缩放（144 / 96 / 72 / 48 px）", font=f_cap, fill="#6B7280")
    xs = [108, 286, 404, 500]
    for i, sz in enumerate((144, 96, 72, 48)):
        t = master.resize((sz, sz), Image.LANCZOS)
        sheet.paste(t, (xs[i], y1 + 96 + (144 - sz) // 2), t)
        lab = f"{sz} px"
        tw = d.textlength(lab, font=f_small)
        d.text((xs[i] + (144 - tw) / 2, y1 + 254), lab, font=f_small, fill="#6B7280")

    # monochrome themed icons
    d.text((650, y1 + 24), "单色主题图标（Monochrome / Android 13+）", font=f_cap, fill="#6B7280")
    mono_mask = mark_mask(1024, 1.0)
    for i, (bgc, fgc, lab) in enumerate((("#E8F0FF", "#173B70", "浅色主题"), ("#173B70", "#FFFFFF", "品牌底色"), ("#1F2937", "#BFDBFE", "深色主题"))):
        cx = 650 + i * 158
        cm = circle_mask(136)
        cimg = Image.new("RGBA", (136, 136), hex2rgb(bgc) + (255,))
        out = Image.new("RGBA", (136, 136), (0, 0, 0, 0))
        out.paste(cimg, (0, 0), cm)
        out = Image.alpha_composite(out, colored_mark(mono_mask.resize((136, 136), Image.LANCZOS), fgc, 136))
        sheet.paste(out, (cx, y1 + 88), out)
        tw = d.textlength(lab, font=f_small)
        d.text((cx + (136 - tw) / 2, y1 + 238), lab, font=f_small, fill="#6B7280")

    # dark wallpaper simulation
    d.text((1184, y1 + 24), "深色壁纸 / 深色模式背景", font=f_cap, fill="#6B7280")
    wall = Image.new("RGB", (360, 210), "#0B1220")
    for yy in range(210):
        for xx in range(360):
            t = (xx + yy) / 570
            wall.putpixel((xx, yy), lerp(hex2rgb("#0B1220"), hex2rgb("#1E3A5F"), t))
    wm = Image.new("L", (360, 210), 0)
    ImageDraw.Draw(wm).rounded_rectangle([0, 0, 359, 209], radius=20, fill=255)
    wp = Image.new("RGBA", (360, 210), (0, 0, 0, 0))
    wp.paste(wall, (0, 0), wm)
    dark_tile = tile_icon(128, dark=True)
    normal_tile = tile_icon(128, dark=False)
    wp.alpha_composite(dark_tile, (30, 41))
    wp.alpha_composite(normal_tile, (202, 41))
    sheet.paste(wp, (1184, y1 + 78), wp)
    d.text((1214, y1 + 300), "深色图标", font=f_small, fill="#6B7280")
    d.text((1386, y1 + 300), "标准图标", font=f_small, fill="#6B7280")
    d.text((1184, y1 + 342), "夜间自动切换深色自适应背景；主题图标使用同一单色图层，", font=f_small, fill="#6B7280")
    d.text((1184, y1 + 368), "由系统着色，兼容小米 HyperOS 与原生 Android 桌面。", font=f_small, fill="#6B7280")

    d.text((64, H - 44), "所有图形为原创几何设计 · 无第三方商标 / 受保护素材 · 适配 Android 8.0+（API 24+）及 Android 13+ 主题图标", font=font("C:/Windows/Fonts/msyh.ttc", 16), fill="#6B7280")
    sheet.save(BRAND / "icon-preview.png", "PNG", optimize=True)


def build_exports():
    # adaptive layers at 432 px
    save_rgba(adaptive_foreground(432), EXPORTS / "ic_launcher_foreground_432.png")
    save_rgba(adaptive_foreground(432, True), EXPORTS / "ic_launcher_monochrome_432.png")
    save_rgb(background_rgba(432, False), EXPORTS / "ic_launcher_background_432.png")
    save_rgb(background_rgba(432, True), EXPORTS / "ic_launcher_background_dark_432.png")
    save_rgba(tile_icon(512, False), EXPORTS / "app-icon-512.png")
    save_rgba(tile_icon(512, False, round_icon=True), EXPORTS / "app-icon-round-512.png")
    save_rgba(tile_icon(512, True), EXPORTS / "app-icon-dark-512.png")


# ---------------------------------------------------------------------------
# 3) Android resources
# ---------------------------------------------------------------------------
ANDROID_DENSITIES = {"mdpi": 1.0, "hdpi": 1.5, "xhdpi": 2.0, "xxhdpi": 3.0, "xxxhdpi": 4.0}


def build_android():
    mip = RES / "mipmap-anydpi-v26"
    mip.mkdir(parents=True, exist_ok=True)
    adaptive_xml = '''<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@mipmap/ic_launcher_background" />
    <foreground android:drawable="@mipmap/ic_launcher_foreground" />
    <monochrome android:drawable="@mipmap/ic_launcher_monochrome" />
</adaptive-icon>
'''
    (mip / "ic_launcher.xml").write_text(adaptive_xml, encoding="utf-8")
    (mip / "ic_launcher_round.xml").write_text(adaptive_xml, encoding="utf-8")

    # remove obsolete drawable launcher layers from v0.2.x
    for old in ("drawable/ic_launcher_background.xml", "drawable/ic_launcher_foreground.xml"):
        p = RES / old
        if p.exists():
            p.unlink()

    for bucket, factor in ANDROID_DENSITIES.items():
        legacy = int(round(48 * factor))
        adaptive = int(round(108 * factor))
        d = RES / f"mipmap-{bucket}"
        d.mkdir(parents=True, exist_ok=True)
        tile_icon(legacy, False, False, 1.0).save(d / "ic_launcher.png", "PNG", optimize=True)
        tile_icon(legacy, False, True, 1.0).save(d / "ic_launcher_round.png", "PNG", optimize=True)
        adaptive_foreground(adaptive).save(d / "ic_launcher_foreground.png", "PNG", optimize=True)
        adaptive_foreground(adaptive, True).save(d / "ic_launcher_monochrome.png", "PNG", optimize=True)
        save_rgb(background_rgba(adaptive, False), d / "ic_launcher_background.png")

        # dark-mode adaptive background (resources in mipmap-night-* override only the background)
        dn = RES / f"mipmap-night-{bucket}"
        dn.mkdir(parents=True, exist_ok=True)
        save_rgb(background_rgba(adaptive, True), dn / "ic_launcher_background.png")

        # toolbar brand navigation mark, 24dp with mark fitted to ~21dp width
        nav_px = int(round(24 * factor))
        render = max(512, nav_px * 4)
        # Render mark individually scaled and centered in a square 24dp canvas.
        # In 108 units the cloud spans x 23.5..87, y 26.5..75.5.
        s = 20.4 / 63.5
        dx = 12 / s - 55.25  # center of cloud x (23.5+87)/2 = 55.25
        dy = 12 / s - 51.0   # center of cloud y (26.5+75.5)/2 = 51.0
        # mark_mask transforms coordinates as v*scale+dx, but we need /scale. Use direct high-res raster.
        big = 108 * 16
        mm = mark_mask(big, 1.0)
        # crop cloud bounds then resize to fit 24dp canvas
        bbox = mm.getbbox()
        cropped = mm.crop(bbox)
        max_w = nav_px * 0.90
        ratio = min(max_w / cropped.width, (nav_px * 0.90) / cropped.height)
        nw, nh = max(1, int(cropped.width * ratio)), max(1, int(cropped.height * ratio))
        small = cropped.resize((nw, nh), Image.LANCZOS)
        canvas = Image.new("L", (nav_px, nav_px), 0)
        canvas.paste(small, ((nav_px - nw) // 2, (nav_px - nh) // 2))
        dd = RES / f"drawable-{bucket}"
        dd.mkdir(parents=True, exist_ok=True)
        colored_mark(canvas, "#FFFFFF", nav_px).save(dd / "ic_brand_nav.png", "PNG", optimize=True)


if __name__ == "__main__":
    build_proposals()
    build_masters()
    build_preview()
    build_exports()
    build_android()
    print("Brand assets generated:")
    for p in sorted(BRAND.rglob("*.png")):
        print(" ", p.relative_to(ROOT))
