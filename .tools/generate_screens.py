"""Generate the Android layouts for every screen in the Figma design.

The generator reads
  * the positioned node tree from the Figma dump, and
  * the rendering of every node, measured from the reference screenshot,

then emits a layout that reproduces the design's geometry, palette and type.

Coordinates in the dump are relative to the parent frame. The generator walks
the tree carrying absolute screen coordinates; absolute coordinates are what
gets sampled from the reference image, while the relative offsets become the
margins in the layout.

Usage:
    python generate_screens.py               # every screen that has a reference
    python generate_screens.py KH01 AUTH02   # selected screens
"""
import copy
import os
import sys

from figma_tree import parse
from gen_common import (activity_class, color_ref, font_family_for,
                        font_resource, font_size_for, layout_name, package_of,
                        screen_key, screen_title, view_id)
from measure import ScreenPixels, hex_of, reference_path

HERE = os.path.dirname(os.path.abspath(__file__))
PROJECT = os.path.dirname(HERE)
LAYOUT_DIR = os.path.join(PROJECT, "app", "src", "main", "res", "layout")
DRAWABLE_DIR = os.path.join(PROJECT, "app", "src", "main", "res", "drawable")

INDENT = "    "

# Icons that the design draws as a leaf frame.
def icon_drawable(node_name):
    if node_name == "back":
        return "gsm_ic_arrowleft"
    lowered = node_name.lower()
    if "sóng" in lowered or "wi-fi" in lowered or "pin" in lowered:
        return "gh_status_bar"
    return None


def leaf_drawable(node_name, w, h):
    """Pick the illustration for a leaf frame (icon, map or photo).

    Returns (drawable, scale_type, as_background). Small icon tiles become a
    neutral background; maps use the map snapshot; KH38 gallery uses photos
    cropped from the Figma reference; everything else large uses the shop
    illustration cropped to fill.
    (KH01 keeps a static map snapshot for visual parity; Kh01Activity's
    live-map setup is null-safe and simply no-ops.)
    """
    icon = icon_drawable(node_name)
    if icon:
        return (icon, "centerInside", False)
    lowered = node_name.lower()
    # KH38 gallery: use photos cropped from the Figma reference itself.
    if "mặt tiền" in lowered or "mat tien" in lowered:
        return ("gh_kh38_hero", "centerCrop", False)
    if "thiết bị" in lowered or "thiet bi" in lowered:
        return ("gh_kh38_dev", "centerCrop", False)
    if "gấp" in lowered or "đóng gói" in lowered or "dong goi" in lowered:
        return ("gh_kh38_pack", "centerCrop", False)
    if "bản đồ" in lowered or "ban do" in lowered or "map" in lowered:
        return ("gh_map_bg", "centerCrop", False)
    if (w or 0) <= 48 and (h or 0) <= 48:
        return ("bg_icon_tile", None, True)
    return ("gh_shop_illustration", "centerCrop", False)
    if (w or 0) <= 48 and (h or 0) <= 48:
        return ("bg_icon_tile", None, True)
    return ("gh_shop_illustration", "centerCrop", False)


def text_lines(node):
    """Use explicit line breaks, which the Figma dump preserves."""
    return max(1, len(display_text(node).splitlines()))


def text_size(node, pixels, ax, ay):
    """Estimate sp from sampled reference glyph height rather than box height."""
    _, ink_height = pixels.text(node, ax, ay)
    if not ink_height:
        return font_size_for(node.h or 0, text_lines(node))
    return max(11, min(30, round((ink_height / pixels.scale) / 0.78 / text_lines(node))))


def display_text(node):
    """Restore copy known to be truncated in the source design dump."""
    overrides = {
        "5:4316": "Nếu chuyển khoản đã được xác nhận, COD phải thu chuyển về 0đ. Không thu lại tiền mặt.",
        "5:4638": "Chỉ cung cấp mã khi đã nhận đủ túi. Nếu chuyển khoản được xác nhận, số tiền COD cần thu là 0đ.",
    }
    return overrides.get(node.id, node.name)


def esc(text):
    return (text.replace("&", "&amp;").replace("<", "&lt;")
            .replace(">", "&gt;").replace('"', "&quot;")
            .replace("\n", "&#10;"))


def dp(value):
    if value is None:
        return "0dp"
    return f"{round(value)}dp"


def sp(value):
    if value is None:
        return "13sp"
    return f"{round(value)}sp"


class ShapeCache:
    """Creates a drawable per (fill, radius) pair the design uses."""

    def __init__(self, directory):
        self.directory = directory
        self.shapes = {}
        os.makedirs(directory, exist_ok=True)

    def drawable(self, fill_hex, radius):
        fill_hex = (fill_hex or "#FFFFFF").upper()
        radius = max(0, int(round(radius)))
        key = (fill_hex, radius)
        if key in self.shapes:
            return self.shapes[key]

        name = f"gh_shape_{fill_hex[1:].lower()}_{radius}"
        path = os.path.join(self.directory, name + ".xml")
        colour = color_ref(fill_hex) or ("#FF" + fill_hex[1:])
        with open(path, "w", encoding="utf-8") as handle:
            handle.write(
                '<?xml version="1.0" encoding="utf-8"?>\n'
                '<shape xmlns:android="http://schemas.android.com/apk/res/android"\n'
                '    android:shape="rectangle">\n'
                f'    <solid android:color="{colour}" />\n'
                f'    <corners android:radius="{radius}dp" />\n'
                '</shape>\n')
        self.shapes[key] = name
        return name


class Emitter:
    """Writes XML where attributes stay inside the opening tag."""

    def __init__(self):
        self.lines = []
        self.depth = 0
        self.counter = {}

    def raw(self, text=""):
        self.lines.append(text)

    def begin(self, tag):
        """Start an element; attributes follow via attr(), then start()."""
        self.lines.append((INDENT * self.depth) + tag)
        self.depth += 1

    def attr(self, text):
        self.lines.append((INDENT * self.depth) + text)

    def start(self):
        """Close the opening tag started by begin()."""
        last = len(self.lines) - 1
        self.lines[last] = self.lines[last] + ">"

    def empty(self):
        """Self-close an element opened with begin() (no children)."""
        last = len(self.lines) - 1
        self.lines[last] = self.lines[last] + " />"
        self.depth -= 1

    def close(self, tag):
        self.depth -= 1
        self.lines.append((INDENT * self.depth) + f"</{tag}>")

    def unique(self, base):
        self.counter[base] = self.counter.get(base, 0) + 1
        if self.counter[base] == 1:
            return base
        suffix = str(self.counter[base])
        # keep camelCase: chaoMung -> chaoMung2
        return f"{base}{suffix}"

    def text(self):
        return "\n".join(self.lines)


# --------------------------------------------------------------- emitters --

def emit_position(em, x, y):
    """Pin a child to its offset inside a ConstraintLayout."""
    em.attr('app:layout_constraintStart_toStartOf="parent"')
    em.attr('app:layout_constraintTop_toTopOf="parent"')
    if x:
        em.attr(f'android:layout_marginStart="{dp(x)}"')
    if y:
        em.attr(f'android:layout_marginTop="{dp(y)}"')


def emit_text(em, node, pixels, colour, x, y, size=None):
    name = em.unique(view_id(node.name))
    if size is None:
        size = text_size(node, pixels, x, y)
    em.begin("<TextView")
    em.attr(f'android:id="@+id/{name}"')
    em.attr(f'android:layout_width="{dp(node.w)}"')
    em.attr('android:layout_height="wrap_content"')
    em.attr(f'android:fontFamily="{font_resource(font_family_for(size, colour))}"')
    em.attr(f'android:textSize="{sp(size)}"')
    em.attr('android:letterSpacing="0"')
    em.attr('android:includeFontPadding="false"')
    em.attr(f'android:text="{esc(display_text(node))}"')
    em.attr(f'android:textColor="{color_ref(colour) or "@color/text_primary"}"')
    emit_position(em, x, y)
    em.start()
    em.close("TextView")


def emit_button(em, node, pixels, shapes, ax, ay):
    """A frame holding a single caption: the design's primary button."""
    label = node.children[0]
    name = em.unique(view_id(node.name))
    size = text_size(label, pixels, ax + (label.x or 0), ay + (label.y or 0))
    colour, _ = pixels.text(label, ax + (label.x or 0), ay + (label.y or 0))
    fill = pixels.fill(node, ax, ay)
    radius = pixels.radius(node, ax, ay, fill) if fill else 0
    background = shapes.drawable(hex_of(fill), radius)
    em.begin("<TextView")
    em.attr(f'android:id="@+id/{name}"')
    em.attr(f'android:layout_width="{dp(node.w)}"')
    em.attr(f'android:layout_height="{dp(node.h)}"')
    em.attr('android:gravity="center"')
    em.attr(f'android:fontFamily="{font_resource(font_family_for(size, colour))}"')
    em.attr(f'android:textSize="{sp(size)}"')
    em.attr('android:letterSpacing="0"')
    em.attr('android:includeFontPadding="false"')
    em.attr(f'android:text="{esc(label.name)}"')
    em.attr(f'android:textColor="{color_ref(hex_of(colour)) or "@color/brand_800"}"')
    em.attr(f'android:background="@drawable/{background}"')
    emit_position(em, node.x or 0, node.y or 0)
    em.start()
    em.close("TextView")


def emit_input(em, node, pixels, ax, ay):
    """A frame holding a single caption: the design's input field."""
    label = node.children[0]
    name = em.unique(view_id(node.name))
    size = text_size(label, pixels, ax + (label.x or 0), ay + (label.y or 0))
    colour, _ = pixels.text(label, ax + (label.x or 0), ay + (label.y or 0))
    em.begin("<EditText")
    em.attr(f'android:id="@+id/{name}"')
    em.attr(f'android:layout_width="{dp(node.w)}"')
    em.attr(f'android:layout_height="{dp(node.h)}"')
    em.attr('android:background="@drawable/bg_input_field"')
    em.attr('android:gravity="center_vertical"')
    em.attr('android:paddingTop="14dp"')
    em.attr('android:paddingBottom="14dp"')
    em.attr('android:paddingStart="14dp"')
    em.attr('android:paddingEnd="14dp"')
    em.attr(f'android:fontFamily="{font_resource(font_family_for(size, colour))}"')
    em.attr(f'android:textSize="{sp(size)}"')
    em.attr('android:letterSpacing="0"')
    em.attr('android:textColor="@color/text_primary"')
    em.attr('android:textColorHint="@color/text_tertiary"')
    em.attr('android:includeFontPadding="false"')
    em.attr('android:maxLines="1"')
    em.attr(f'android:hint="{esc(label.name)}"')
    emit_position(em, node.x or 0, node.y or 0)
    em.start()
    em.close("EditText")


def emit_node(em, node, pixels, shapes, ax, ay):
    """Emit one node; (ax, ay) is its absolute position on the screen."""
    fill = pixels.fill(node, ax, ay)
    fill_hex = hex_of(fill) if fill else None

    if node.tag == "text":
        colour, _ = pixels.text(node, ax, ay)
        emit_text(em, node, pixels, hex_of(colour) if colour else None,
                  node.x or 0, node.y or 0)
        return

    if node.tag == "rounded-rectangle":
        name = em.unique(view_id(node.name))
        drawable, scale, as_bg = leaf_drawable(node.name, node.w, node.h)
        lowered_rr = node.name.lower()
        is_gesture = ("thanh cử chỉ" in lowered_rr or "thanh dieu huong" in lowered_rr)
        is_photo = ("minh h" in lowered_rr or "minh hoa" in lowered_rr
                    or "bản đồ" in lowered_rr or "ban do" in lowered_rr
                    or "map" in lowered_rr or "mặt tiền" in lowered_rr
                    or "thiết bị" in lowered_rr or "gấp" in lowered_rr
                    or "đóng gói" in lowered_rr)
        if is_gesture:
            em.begin("<View")
            em.attr(f'android:id="@+id/{name}"')
            em.attr(f'android:layout_width="{dp(node.w)}"')
            em.attr(f'android:layout_height="{dp(node.h)}"')
            em.attr('android:background="@drawable/bg_home_indicator"')
            emit_position(em, node.x or 0, node.y or 0)
            em.start()
            em.close("View")
            return
        if is_photo:
            em.begin("<ImageView")
            em.attr(f'android:id="@+id/{name}"')
            em.attr(f'android:layout_width="{dp(node.w)}"')
            em.attr(f'android:layout_height="{dp(node.h)}"')
            em.attr('android:contentDescription="@null"')
            if as_bg:
                em.attr(f'android:background="@drawable/{drawable}"')
            else:
                em.attr(f'android:src="@drawable/{drawable}"')
                em.attr(f'android:scaleType="{scale}"')
            emit_position(em, node.x or 0, node.y or 0)
            em.start()
            em.close("ImageView")
            return
        fill = pixels.fill(node, ax, ay)
        background = shapes.drawable(hex_of(fill), pixels.radius(node, ax, ay, fill))
        em.begin("<View")
        em.attr(f'android:id="@+id/{name}"')
        em.attr(f'android:layout_width="{dp(node.w)}"')
        em.attr(f'android:layout_height="{dp(node.h)}"')
        em.attr(f'android:background="@drawable/{background}"')
        emit_position(em, node.x or 0, node.y or 0)
        em.start()
        em.close("View")
        return

    if not node.children:
        # A leaf frame is an icon, a map snapshot or a photo illustration.
        name = em.unique(view_id(node.name))
        drawable, scale, as_bg = leaf_drawable(node.name, node.w, node.h)
        if as_bg:
            em.begin("<View")
            em.attr(f'android:id="@+id/{name}"')
            em.attr(f'android:layout_width="{dp(node.w)}"')
            em.attr(f'android:layout_height="{dp(node.h)}"')
            em.attr(f'android:background="@drawable/{drawable}"')
            emit_position(em, node.x or 0, node.y or 0)
            em.start()
            em.close("View")
            return
        em.begin("<ImageView")
        em.attr(f'android:id="@+id/{name}"')
        em.attr(f'android:layout_width="{dp(node.w)}"')
        em.attr(f'android:layout_height="{dp(node.h)}"')
        em.attr('android:contentDescription="@null"')
        em.attr(f'android:src="@drawable/{drawable}"')
        em.attr(f'android:scaleType="{scale}"')
        emit_position(em, node.x or 0, node.y or 0)
        em.start()
        em.close("ImageView")
        return

    # A frame with a single caption is a button or an input field.
    if len(node.children) == 1 and node.children[0].tag == "text":
        if (node.w or 0) > 180 and (node.h or 0) <= 70:
            emit_button(em, node, pixels, shapes, ax, ay)
            return
        if (node.w or 0) > 250 and (node.h or 0) <= 60:
            emit_input(em, node, pixels, ax, ay)
            return

    name = em.unique(view_id(node.name))
    radius = pixels.radius(node, ax, ay, fill) if fill else 0
    background = shapes.drawable(fill_hex, radius)
    em.begin("<androidx.constraintlayout.widget.ConstraintLayout")
    em.attr(f'android:id="@+id/{name}"')
    em.attr(f'android:layout_width="{dp(node.w)}"')
    em.attr(f'android:layout_height="{dp(node.h)}"')
    em.attr(f'android:background="@drawable/{background}"')
    emit_position(em, node.x or 0, node.y or 0)
    em.start()
    for child in node.children:
        emit_node(em, child, pixels, shapes,
                  ax + (child.x or 0), ay + (child.y or 0))
    em.close("androidx.constraintlayout.widget.ConstraintLayout")


def emit_header(em, node, pixels, shapes, title=None):
    """The screen's top bar.

    The design dump reuses one placeholder caption ("Chi tiết shop") for the
    header of most screens, so it is replaced by the screen's own title.
    """
    em.begin("<androidx.constraintlayout.widget.ConstraintLayout")
    em.attr('android:id="@+id/topBar"')
    em.attr('android:layout_width="match_parent"')
    em.attr(f'android:layout_height="{dp(node.h or 100)}"')
    em.attr('android:background="@color/surface_card"')
    em.attr('app:layout_constraintTop_toTopOf="parent"')
    em.start()
    for child in node.children:
        if child.tag == "text" and title and child.name != "9:41":
            if child.y and child.y > 40:
                child = copy.copy(child)
                child.name = title
                child.h = max(child.h or 0, 23)
        emit_node(em, child, pixels, shapes, child.x or 0, child.y or 0)
    em.close("androidx.constraintlayout.widget.ConstraintLayout")


def emit_content(em, node, pixels, shapes):
    """The scrolling column, placed just below the top bar."""
    em.begin("<androidx.core.widget.NestedScrollView")
    em.attr('android:id="@+id/contentScroll"')
    em.attr('android:layout_width="0dp"')
    em.attr('android:layout_height="0dp"')
    em.attr('android:fillViewport="true"')
    em.attr('android:scrollbars="none"')
    em.attr('android:clipToPadding="false"')
    em.attr('app:layout_constraintBottom_toTopOf="@id/actionBar"')
    em.attr('app:layout_constraintEnd_toEndOf="parent"')
    em.attr('app:layout_constraintStart_toStartOf="parent"')
    em.attr('app:layout_constraintTop_toBottomOf="@id/topBar"')
    em.start()
    em.begin("<androidx.constraintlayout.widget.ConstraintLayout")
    em.attr('android:layout_width="match_parent"')
    em.attr('android:layout_height="wrap_content"')
    em.start()
    for child in node.children:
        emit_node(em, child, pixels, shapes,
                  (node.x or 0) + (child.x or 0), (node.y or 0) + (child.y or 0))
    em.close("androidx.constraintlayout.widget.ConstraintLayout")
    em.close("androidx.core.widget.NestedScrollView")


def emit_footer(em, node, pixels, shapes):
    """The action footer, pinned to the bottom of the screen."""
    em.begin("<androidx.constraintlayout.widget.ConstraintLayout")
    em.attr('android:id="@+id/actionBar"')
    em.attr('android:layout_width="0dp"')
    em.attr(f'android:layout_height="{dp(node.h or 100)}"')
    em.attr('android:background="@color/surface_card"')
    em.attr('app:layout_constraintBottom_toBottomOf="parent"')
    em.attr('app:layout_constraintEnd_toEndOf="parent"')
    em.attr('app:layout_constraintStart_toStartOf="parent"')
    em.start()
    for child in node.children:
        emit_node(em, child, pixels, shapes,
                  (node.x or 0) + (child.x or 0), (node.y or 0) + (child.y or 0))
    em.close("androidx.constraintlayout.widget.ConstraintLayout")


def generate_screen(name, root, pixels, shapes):
    em = Emitter()
    em.raw('<?xml version="1.0" encoding="utf-8"?>')
    em.raw("<!--")
    em.raw(f"  {name}")
    em.raw("  Generated from the Figma frame; offsets are logical pixels.")
    em.raw("-->")
    em.begin("<androidx.constraintlayout.widget.ConstraintLayout")
    em.attr('xmlns:android="http://schemas.android.com/apk/res/android"')
    em.attr('xmlns:app="http://schemas.android.com/apk/res-auto"')
    em.attr('xmlns:tools="http://schemas.android.com/tools"')
    em.attr('android:id="@+id/main"')
    em.attr('android:layout_width="match_parent"')
    em.attr('android:layout_height="match_parent"')
    em.attr('android:background="@color/surface_page"')
    em.attr(f'tools:context=".{package_of(name).rsplit(".", 1)[-1]}.{activity_class(name)}"')
    em.start()

    for child in root.children:
        block = child.name
        if block.startswith("Nội dung"):
            emit_content(em, child, pixels, shapes)
        elif block.startswith("Hành động"):
            emit_footer(em, child, pixels, shapes)
        elif block.startswith("Thanh tiêu đề"):
            emit_header(em, child, pixels, shapes, title=screen_title(name))
        else:
            emit_node(em, child, pixels, shapes, child.x or 0, child.y or 0)

    em.close("androidx.constraintlayout.widget.ConstraintLayout")
    em.raw("")

    path = os.path.join(LAYOUT_DIR, layout_name(name) + ".xml")
    os.makedirs(LAYOUT_DIR, exist_ok=True)
    with open(path, "w", encoding="utf-8") as handle:
        handle.write(em.text() + "\n")
    return path


def main() -> int:
    screens = parse()
    wanted = set(sys.argv[1:])
    shapes = ShapeCache(DRAWABLE_DIR)
    written = 0
    for name, root in screens.items():
        key = screen_key(name)
        if wanted and key not in wanted:
            continue
        path = reference_path(key)
        if not path:
            print("skipped", key, "no reference")
            continue
        pixels = ScreenPixels(path)
        out = generate_screen(name, root, pixels, shapes)
        print("wrote", os.path.relpath(out, PROJECT))
        written += 1
    print(f"{written} screens generated")
    return 0


if __name__ == "__main__":
    sys.exit(main())
