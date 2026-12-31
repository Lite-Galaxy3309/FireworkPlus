#!/usr/bin/env python3
"""Render ShapePreviewDump JSON into visual verification sheets."""

from __future__ import annotations

import json
import math
import sys
from pathlib import Path

from PIL import Image, ImageChops, ImageDraw, ImageFilter, ImageFont


BG = (4, 6, 14)
PANEL = 340
TITLE_H = 34


def font(size: int):
    try:
        return ImageFont.truetype("C:/Windows/Fonts/consola.ttf", size)
    except Exception:
        try:
            return ImageFont.truetype("C:/Windows/Fonts/arial.ttf", size)
        except Exception:
            return ImageFont.load_default()


def projected(point, view):
    x, y, z = point["x"], point["y"], point["z"]
    if view == "front":
        return x, y
    if view == "side":
        return z, y
    if view == "top":
        return x, z
    # Isometric-ish view from above and diagonally. Y remains vertical.
    return (x - z) * 0.82, y - (x + z) * 0.34


def draw_panel(points, view, size, title, subtitle):
    image = Image.new("RGB", (size, size), BG)
    glow = Image.new("RGB", (size, size), (0, 0, 0))
    draw_glow = ImageDraw.Draw(glow)
    draw = ImageDraw.Draw(image)

    coords = []
    for point in points:
        u, v = projected(point, view)
        coords.append((u, v, point))
    if coords:
        max_u = max(abs(u) for u, _, _ in coords) or 1.0
        max_v = max(abs(v) for _, v, _ in coords) or 1.0
        extent = max(max_u, max_v, 0.1)
        scale = (size * 0.39) / extent
        cx = size / 2.0
        cy = size / 2.0
        for u, v, point in coords:
            px = cx + u * scale
            py = cy - v * scale
            r = int(point["r"] * 255)
            g = int(point["g"] * 255)
            b = int(point["b"] * 255)
            draw_glow.ellipse((px - 5, py - 5, px + 5, py + 5), fill=(r, g, b))
            draw.ellipse((px - 2, py - 2, px + 2, py + 2), fill=(min(255, r + 40), min(255, g + 40), min(255, b + 40)))

    glow = glow.filter(ImageFilter.GaussianBlur(3.0))
    image = ImageChops.add(image, glow)
    draw = ImageDraw.Draw(image)
    draw.rectangle((0, 0, size, 34), fill=(10, 14, 26))
    draw.text((10, 7), title, fill=(230, 236, 248), font=font(17))
    draw.text((10, size - 26), subtitle, fill=(135, 152, 180), font=font(13))
    return image


def render_style(style, age, out_dir: Path):
    points = style["points"]
    subtitle = f"age {age} ticks | {len(points)} sparks | no trail children"
    views = [
        ("front", "front  (X/Y)"),
        ("side", "side  (Z/Y)"),
        ("top", "top  (X/Z)"),
        ("iso", "isometric"),
    ]
    sheet = Image.new("RGB", (PANEL * 4, PANEL + TITLE_H), BG)
    draw = ImageDraw.Draw(sheet)
    draw.text((16, 6), f"/firework {style['id']}", fill=(255, 255, 255), font=font(22))
    for index, (view, label) in enumerate(views):
        panel = draw_panel(points, view, PANEL, label, subtitle)
        sheet.paste(panel, (index * PANEL, TITLE_H))
    sheet.save(out_dir / f"shape_{style['id']}.png")


def render_contact(styles, age, out_dir: Path, view: str, filename: str):
    cell = 280
    cols = 5
    rows = math.ceil(len(styles) / cols)
    sheet = Image.new("RGB", (cell * cols, cell * rows), BG)
    draw = ImageDraw.Draw(sheet)
    for index, style in enumerate(styles):
        panel = draw_panel(style["points"], view, cell, style["id"], f"age {age} | {view}")
        col = index % cols
        row = index // cols
        sheet.paste(panel, (col * cell, row * cell))
    sheet.save(out_dir / filename)


def main():
    source = Path(sys.argv[1])
    out_dir = Path(sys.argv[2])
    out_dir.mkdir(parents=True, exist_ok=True)
    data = json.loads(source.read_text(encoding="utf-8"))
    sheets = []
    for style in data["styles"]:
        render_style(style, data["age"], out_dir)
        sheets.append(Image.open(out_dir / f"shape_{style['id']}.png").convert("RGB"))
    render_contact(data["styles"], data["age"], out_dir, "front", "contact_front_all.png")
    render_contact(data["styles"], data["age"], out_dir, "iso", "contact_iso_all.png")
    pages = [
        Image.open(out_dir / "contact_front_all.png").convert("RGB"),
        Image.open(out_dir / "contact_iso_all.png").convert("RGB"),
    ] + sheets
    pages[0].save(out_dir / "FireworkPlus_style_previews.pdf", "PDF", resolution=110.0,
                  save_all=True, append_images=pages[1:])
    print(f"rendered {len(data['styles'])} styles into {out_dir}")


if __name__ == "__main__":
    main()
