"""Shared helpers for turning Figma nodes into Android resources.

The generator maps the recurring Figma building blocks (top bar, content
column, action footer, cards, chips, text rows) onto a small set of reusable
Android layouts and styles so that every screen shares the same code.
"""
import re

# ---------------------------------------------------------------- colours --
# Every colour that appears in the GiặtHub design, mapped to a token name.
COLOR_TOKENS = {
    "#075058": "brand_800",
    "#062F33": "brand_900",
    "#0A6169": "brand_700",
    "#24C6CC": "brand_400",
    "#23BCC3": "brand_500",
    "#8BE3DD": "brand_300",
    "#E9FAF8": "brand_100",
    "#F2F7F6": "surface_page",
    "#F7FBFA": "surface_field",
    "#EDF6F4": "surface_auth_end",
    "#FFFFFF": "surface_card",
    "#DCE7E4": "surface_input_border",
    "#202B2D": "text_primary",
    "#162E32": "text_strong",
    "#64787B": "text_tertiary",
    "#3D4B4D": "control_selected",
    "#192627": "text_on_dark",
    "#E3E5E4": "surface_border",
    "#FFF9EC": "gradient_sand_start",
    "#E8FAF8": "gradient_mint_start",
}


def color_ref(hex_value):
    """Return an Android colour reference for a Figma hex value."""
    if not hex_value:
        return None
    value = hex_value.strip().lstrip("#").upper()
    if len(value) == 8:  # Figma writes #RRGGBBAA
        value = value[:6]
    if len(value) != 6:
        return None
    token = COLOR_TOKENS.get("#" + value)
    if token:
        return "@color/" + token
    return "#FF" + value


# ------------------------------------------------------------------ names --

# Transliterate Vietnamese diacritics to ASCII so ids stay stable.
_VI_MAP = str.maketrans({
    "à": "a", "á": "a", "ạ": "a", "ả": "a", "ã": "a",
    "â": "a", "ầ": "a", "ấ": "a", "ậ": "a", "ẩ": "a", "ẫ": "a",
    "ă": "a", "ằ": "a", "ắ": "a", "ặ": "a", "ẳ": "a", "ẵ": "a",
    "è": "e", "é": "e", "ẹ": "e", "ẻ": "e", "ẽ": "e",
    "ê": "e", "ề": "e", "ế": "e", "ệ": "e", "ể": "e", "ễ": "e",
    "ì": "i", "í": "i", "ị": "i", "ỉ": "i", "ĩ": "i",
    "ò": "o", "ó": "o", "ọ": "o", "ỏ": "o", "õ": "o",
    "ô": "o", "ồ": "o", "ố": "o", "ộ": "o", "ổ": "o", "ỗ": "o",
    "ơ": "o", "ờ": "o", "ớ": "o", "ợ": "o", "ở": "o", "ỡ": "o",
    "ù": "u", "ú": "u", "ụ": "u", "ủ": "u", "ũ": "u",
    "ư": "u", "ừ": "u", "ứ": "u", "ự": "u", "ử": "u", "ữ": "u",
    "ỳ": "y", "ý": "y", "ỵ": "y", "ỷ": "y", "ỹ": "y",
    "đ": "d",
})


def slug(text, max_len=24):
    """Turn a Figma node name into a lowercase resource-safe identifier."""
    text = text.lower()
    text = re.sub(r"[^a-z0-9]+", "_", text)
    text = re.sub(r"_+", "_", text).strip("_")
    if not text:
        text = "node"
    if text[0].isdigit():
        text = "n_" + text
    return text[:max_len]


def view_id(text, max_len=40):
    """Turn a Figma node name into a camelCase Android view id.

    AAPT2 silently drops some underscore-heavy ids from R.txt, so every
    generated view uses a plain camelCase identifier instead: the text is
    transliterated to ASCII, split on non-alphanumerics and joined with the
    first word lower-cased and the rest capitalised.
    """
    ascii_text = text.lower().translate(_VI_MAP)
    parts = [p for p in re.split(r"[^a-z0-9]+", ascii_text) if p]
    if not parts:
        return "node"
    if parts[0][0].isdigit():
        parts[0] = "n" + parts[0]
    head = parts[0][:max_len]
    out = head
    for part in parts[1:]:
        if len(out) >= max_len:
            break
        out += part.capitalize()[: max_len - len(out)]
    return out or "node"


def screen_key(name):
    """'KH01 · Khám phá shop' -> 'KH01'."""
    return name.split("·")[0].strip()


def screen_title(name):
    """'KH01 · Khám phá shop' -> 'Khám phá shop'."""
    if "·" in name:
        return name.split("·", 1)[1].strip()
    return name


def feature_of(name):
    """Map a screen prefix onto an Android package."""
    prefix = screen_key(name)[:2].upper()
    return {
        "AU": "auth",
        "KH": "customer",
        "SP": "shipper",
        "SH": "shop",
        "NV": "staff",
        "AD": "admin",
        "EC": "ecosystem",
    }.get(prefix, "misc")


def layout_name(name):
    """'KH01 · Khám phá shop' -> 'activity_kh01'."""
    return "activity_" + slug(screen_key(name))


def activity_class(name):
    """'KH01 · Khám phá shop' -> 'Kh01Activity'."""
    return screen_key(name).capitalize() + "Activity"


def package_of(name):
    return "com.example.myapplication.feature." + feature_of(name)


# ------------------------------------------------------------- typography --

# Figma's text boxes report line heights, while rendered glyphs are shorter.
# Approximate the font size from the text node's measured ink bounds instead.
LINE_HEIGHT = 1.4


def font_size_for(height, lines=1):
    """Estimate a practical sp size from a text node's rendered ink height."""
    if not height or not lines:
        return 14
    size = round((height / 0.78) / lines)
    return max(11, min(30, size))


def font_family_for(size, colour):
    """Pick the weight that matches the role of the text."""
    if size >= 22:
        return "inter_bold"
    if size >= 15:
        return "inter_semibold"
    if size <= 10:
        return "inter_regular"
    return "inter_medium"


def font_resource(family):
    return "@font/" + family
