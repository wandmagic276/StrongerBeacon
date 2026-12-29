"""Generate standalone pyramid icon proposals and UI mockups.

This script only writes into pyramid-icon-previews/; it never touches the mod
source, resources, or jar.
"""

from pathlib import Path
from PIL import Image, ImageDraw, ImageFont


HERE = Path(__file__).resolve().parent
PREVIEW = HERE / "sprites"
PREVIEW.mkdir(parents=True, exist_ok=True)

BG = (33, 33, 33)
BG_RGBA = (*BG, 255)
GREEN = [(175, 253, 205), (98, 245, 154), (0, 176, 56), (0, 159, 42), (0, 123, 24)]
EMPTY = [(59, 74, 65), (45, 72, 55), (26, 59, 37), (26, 56, 34), (26, 49, 31)]
BEAM = {(74, 72, 65), (107, 103, 91)}
GOLD = {(254, 251, 96), (253, 199, 51)}

# Five shades follow the exact light/mid/shadow positions of the vanilla
# emerald palette, so the brick weave and grain are preserved.
PALETTES = {
    "emerald": GREEN,
    "iron": [(248, 251, 255), (202, 213, 223), (147, 163, 178), (119, 136, 150), (86, 102, 115)],
    "diamond": [(200, 247, 255), (106, 223, 246), (42, 191, 224), (30, 159, 192), (19, 122, 156)],
    "netherite": [(189, 165, 179), (140, 115, 131), (98, 79, 91), (74, 60, 70), (51, 42, 50)],
}

GUI = Image.open(HERE / "vanilla_beacon_gui.png").convert("RGB")
TEMPLATE = GUI.crop((155, 21, 180, 43)).convert("RGBA")
TEMPLATE_LEFT = [
    GUI.crop((15, 21, 40, 43)).convert("RGBA"),
    GUI.crop((15, 46, 40, 68)).convert("RGBA"),
    GUI.crop((15, 71, 40, 93)).convert("RGBA"),
]

ICON_W, ICON_H = 25, 22


def layer_for_row(y: int) -> int | None:
    if 12 <= y <= 13:
        return 0
    if 14 <= y <= 15:
        return 1
    if 16 <= y <= 17:
        return 2
    if 18 <= y <= 20:
        return 3
    return None


def make_transparent(template: Image.Image) -> Image.Image:
    out = Image.new("RGBA", template.size, (0, 0, 0, 0))
    for y in range(template.height):
        for x in range(template.width):
            color = template.getpixel((x, y))[:3]
            if color != BG:
                out.putpixel((x, y), (*color, 255))
    return out


def recolor_partial(template: Image.Image, fill_palette) -> Image.Image:
    """Recolor every filled green pixel, keeping empty grey-green layers."""
    out = Image.new("RGBA", template.size, (0, 0, 0, 0))
    for y in range(template.height):
        for x in range(template.width):
            color = template.getpixel((x, y))[:3]
            if color == BG:
                continue
            if color in GREEN:
                color = fill_palette[GREEN.index(color)]
            out.putpixel((x, y), (*color, 255))
    return out


def recolor_full(template: Image.Image, layers) -> Image.Image:
    """Build a four-layer full pyramid from per-layer material palettes."""
    out = Image.new("RGBA", template.size, (0, 0, 0, 0))
    for y in range(template.height):
        layer = layer_for_row(y)
        for x in range(template.width):
            color = template.getpixel((x, y))[:3]
            if color == BG:
                continue
            if color in GREEN:
                if layer is None:
                    raise ValueError(f"green pixel outside pyramid rows at {x},{y}")
                color = layers[layer][GREEN.index(color)]
            out.putpixel((x, y), (*color, 255))
    return out


def save(name: str, image: Image.Image) -> Path:
    path = PREVIEW / f"{name}.png"
    image.save(path)
    return path


icons = {}
# Page one: the four original decorative pyramids, green -> silver-white iron,
# while already-empty layers stay unchanged grey-green.
for index, template in enumerate(TEMPLATE_LEFT, start=1):
    icons[f"iron_fill{index}"] = recolor_partial(template, PALETTES["iron"])
    save(f"iron_fill{index}", icons[f"iron_fill{index}"])
icons["iron_fill4"] = recolor_partial(TEMPLATE, PALETTES["iron"])
save("iron_fill4", icons["iron_fill4"])

icons["emerald5"] = recolor_full(TEMPLATE, [PALETTES["emerald"]] * 4)
save("emerald_level5", icons["emerald5"])
icons["diamond6"] = recolor_full(TEMPLATE, [PALETTES["diamond"]] * 4)
save("diamond_level6", icons["diamond6"])
icons["level7"] = recolor_full(
    TEMPLATE,
    [PALETTES["netherite"], PALETTES["netherite"], PALETTES["diamond"], PALETTES["diamond"]],
)
save("netherite2_diamond2_level7", icons["level7"])
icons["netherite8"] = recolor_full(TEMPLATE, [PALETTES["netherite"]] * 4)
save("netherite_level8", icons["netherite8"])

# Keep a copy of the source-art reference as a standalone transparent icon.
save("vanilla_emerald_full", icons["emerald5"])


# ---------------------------------------------------------------------------
# Contact sheet
# ---------------------------------------------------------------------------
FONT_REGULAR = r"C:\Windows\Fonts\msyh.ttc"
FONT_BOLD = r"C:\Windows\Fonts\msyhbd.ttc"


def font(size: int, bold: bool = False) -> ImageFont.FreeTypeFont:
    return ImageFont.truetype(FONT_BOLD if bold else FONT_REGULAR, size)


def paste_icon(canvas: Image.Image, icon: Image.Image, x: int, y: int, zoom: int) -> None:
    scaled = icon.resize((ICON_W * zoom, ICON_H * zoom), Image.Resampling.NEAREST)
    canvas.alpha_composite(scaled, (x, y))


def make_sheet() -> Image.Image:
    width, height = 1540, 1010
    canvas = Image.new("RGBA", (width, height), (22, 22, 25, 255))
    draw = ImageDraw.Draw(canvas)
    draw.text((60, 30), "StrongerBeacon · 金字塔等级图标方案（预览 v1）", font=font(34, True), fill=(245, 247, 250, 255))
    draw.text(
        (62, 78),
        "保留原版金色信标、淡白/灰柱与颗粒织纹；仅按材质替换填充层。所有图标在界面中按 1:1 像素显示，下方为 5 倍放大预览。",
        font=font(16),
        fill=(160, 171, 181, 255),
    )

    big_tiles = [
        ("原版参考 · 4 层绿宝石", "原版界面右侧完整金字塔；金顶、光柱、织纹均未改", "vanilla_reference", "emerald5"),
        ("第一页 · 铁块 4 级", "原版绿色填充 → 银白；灰绿空层保持不变", "page1", "iron_fill4"),
        ("幸运左侧 · 绿宝石 5 级", "四层全部为绿宝石色，代表全绿宝石底座", "luck", "emerald5"),
        ("饱和上方 · 钻石 6 级", "四层全部为钻石蓝，代表全钻石底座", "saturation", "diamond6"),
        ("村庄英雄左侧 · 混合 7 级", "上两层下界合金色调 + 下两层钻石蓝", "hero", "level7"),
        ("飞行左侧 / III 增幅上方 · 下界合金 8 级", "四层全部为下界合金色调，代表全下界合金底座", "flight", "netherite8"),
    ]
    for index, (title, subtitle, _tag, icon_key) in enumerate(big_tiles):
        col = index % 3
        row = index // 3
        x = 60 + col * 480
        y = 120 + row * 285
        tw, th = 460, 265
        draw.rounded_rectangle((x, y, x + tw, y + th), radius=10, fill=(33, 33, 33, 255), outline=(60, 63, 68, 255), width=2)
        icon = icons[icon_key]
        zoom = 5
        ix = x + (tw - ICON_W * zoom) // 2
        iy = y + 16
        paste_icon(canvas, icon, ix, iy, zoom)
        draw.text((x + tw // 2, y + 155), title, font=font(21, True), fill=(242, 244, 247, 255), anchor="mm")
        draw.text((x + tw // 2, y + 190), subtitle, font=font(15), fill=(160, 171, 181, 255), anchor="mm")
        # tiny swatch row for each material layer
        draw.text((x + tw // 2, y + 225), f"1px 预览（实际界面大小）", font=font(13), fill=(120, 130, 140, 255), anchor="mm")
        paste_icon(canvas, icon, x + tw // 2 - ICON_W // 2, y + 233, 1)

    # Bottom strip: the four page-one iron fill states.
    draw.text((60, 704), "第一页四枚原版位置图标（填充层数与原版图案一致）", font=font(22, True), fill=(230, 234, 238, 255))
    draw.text((60, 735), "从左到右依次为原版左列 1/2/3 层填充与右侧 4 层填充；空层继续使用原始灰绿色砖块。", font=font(15), fill=(150, 160, 170, 255))
    labels = ["1 层铁", "2 层铁", "3 层铁", "4 层铁（4 级）"]
    for index in range(4):
        x = 86 + index * 346
        y = 775
        tw, th = 330, 210
        draw.rounded_rectangle((x, y, x + tw, y + th), radius=10, fill=(33, 33, 33, 255), outline=(60, 63, 68, 255), width=2)
        paste_icon(canvas, icons[f"iron_fill{index + 1}"], x + (tw - ICON_W * 4) // 2, y + 15, 4)
        draw.text((x + tw // 2, y + 126), labels[index], font=font(20, True), fill=(242, 244, 247, 255), anchor="mm")
        draw.text((x + tw // 2, y + 158), "保留灰绿空层", font=font(14), fill=(155, 165, 175, 255), anchor="mm")
        paste_icon(canvas, icons[f"iron_fill{index + 1}"], x + tw // 2 - ICON_W // 2, y + 174, 1)

    draw.text(
        (60, 990),
        "颜色说明：绿宝石沿用原版配色；铁=冷银白；钻石=钻石蓝；下界合金=暗紫灰；空层=原版灰绿。金顶和光柱在所有图标中保持不变。",
        font=font(13),
        fill=(130, 140, 150, 255),
    )
    return canvas


sheet = make_sheet()
sheet.save(HERE / "pyramid-icons-sheet-v1.png")


# ---------------------------------------------------------------------------
# Real-UI mockups (using the already captured 3x GUI crops)
# ---------------------------------------------------------------------------
def load_ui(name: str) -> Image.Image:
    return Image.open(HERE.parent / "verification" / name).convert("RGBA")


def clear_old_vanilla_icons(canvas: Image.Image) -> None:
    draw = ImageDraw.Draw(canvas)
    for x, y in [(15, 21), (15, 46), (15, 71), (155, 21)]:
        draw.rectangle((x * 3, y * 3, (x + 25) * 3 - 1, (y + 22) * 3 - 1), fill=(33, 33, 33, 255))


def overlay(canvas: Image.Image, icon_key: str, gx: int, gy: int) -> None:
    icon = icons[icon_key].resize((ICON_W * 3, ICON_H * 3), Image.Resampling.NEAREST)
    canvas.alpha_composite(icon, (gx * 3, gy * 3))


page1 = load_ui("page1-strength-ii.png")
clear_old_vanilla_icons(page1)
overlay(page1, "iron_fill1", 15, 21)
overlay(page1, "iron_fill2", 15, 46)
overlay(page1, "iron_fill3", 15, 71)
overlay(page1, "iron_fill4", 155, 21)
page1.save(HERE / "mockup_page1_iron.png")

page2 = load_ui("page2-flight-iii.png")
# Her first remove the vanilla decorative pyramids baked into the background,
# then place the new per-effect icons in the same slots / above each button.
clear_old_vanilla_icons(page2)
overlay(page2, "emerald5", 15, 21)
overlay(page2, "level7", 15, 46)
overlay(page2, "netherite8", 15, 71)
# Final agreed position: each auxiliary icon sits one pixel further left than
# the initial preview so it is optically centred over its button.
overlay(page2, "diamond6", 142, 21)
overlay(page2, "netherite8", 166, 21)
page2.save(HERE / "mockup_page2_levels.png")

# A compact side-by-side mockup for convenient review.
both = Image.new("RGBA", (1400, 720), (18, 18, 22, 255))
both.alpha_composite(page1, (10, 50))
both.alpha_composite(page2, (700, 50))
bd = ImageDraw.Draw(both)
bd.text((20, 10), "第一页预览（铁块 1～4 级填充）", font=font(24, True), fill=(240, 243, 247, 255))
bd.text((710, 10), "第二页预览（5 / 6 / 7 / 8 级材料）", font=font(24, True), fill=(240, 243, 247, 255))
both.save(HERE / "mockup_pages_side_by_side.png")

print("generated standalone icons:", len(list(PREVIEW.glob("*.png"))))
print("sheet:", HERE / "pyramid-icons-sheet-v1.png")
