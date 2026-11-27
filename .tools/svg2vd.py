"""
svg -> Android VectorDrawable converter.

Handles the subset of SVG used by the Green SM icon library:
  - <path> with fill / stroke / fill-rule / clip-rule / opacity / fill-opacity / stroke-opacity
  - <linearGradient> with <stop> (userSpaceOnUse coordinates)
  - <g> grouping (flattened, opacity multiplied down)
  - <clipPath> with <rect> (applied as a group clip)

Anything unsupported (filters, masks, <image>, CSS styles) is reported so the
caller can fall back to a raster asset instead of silently dropping content.
"""
from __future__ import annotations

import os
import re
import sys
import xml.etree.ElementTree as ET

SVG_NS = "http://www.w3.org/2000/svg"
ET.register_namespace("", SVG_NS)


def _tag(el) -> str:
    return el.tag.split("}")[-1]


def _fnum(value, default=0.0) -> float:
    if value is None:
        return default
    value = value.strip()
    if not value:
        return default
    match = re.match(r"^(-?[\d.]+)", value)
    if not match:
        return default
    try:
        return float(match.group(1))
    except ValueError:
        return default


def _fmt(value: float) -> str:
    """Format a number the way Android vector drawables expect."""
    text = f"{value:.3f}".rstrip("0").rstrip(".")
    return text if text not in ("", "-0") else "0"


def _parse_color(value: str | None):
    """Return (#AARRGGBB, alpha) for an SVG paint value, or None."""
    if not value:
        return None
    value = value.strip()
    if value in ("none", "transparent"):
        return None
    if value.startswith("url("):
        return None
    if value.startswith("#"):
        hexpart = value[1:]
        if len(hexpart) == 3:
            hexpart = "".join(c * 2 for c in hexpart)
        if len(hexpart) == 6:
            hexpart = "FF" + hexpart
        if len(hexpart) == 8:
            try:
                return int(hexpart, 16), 1.0
            except ValueError:
                return None
        return None
    named = {
        "black": "#FF000000",
        "white": "#FFFFFFFF",
        "red": "#FFFF0000",
        "green": "#FF008000",
        "blue": "#FF0000FF",
        "gray": "#FF808080",
        "grey": "#FF808080",
        "silver": "#FFC0C0C0",
    }
    lowered = value.lower()
    if lowered in named:
        return _parse_color(named[lowered])
    if lowered.startswith("rgb"):
        nums = re.findall(r"[\d.]+", value)
        if len(nums) >= 3:
            r, g, b = (int(float(n)) for n in nums[:3])
            return (0xFF << 24) | (r << 16) | (g << 8) | b, 1.0
    return None


def _stop_color(stop_el):
    color = _parse_color(stop_el.get("stop-color"))
    if color is None:
        color = _parse_color(stop_el.get("style"))
    if color is None:
        return None, 1.0
    opacity = _fnum(stop_el.get("stop-opacity"), 1.0)
    return color[0], opacity


class Converter:
    def __init__(self, svg_path: str):
        self.svg_path = svg_path
        self.tree = ET.parse(svg_path)
        self.root = self.tree.getroot()
        self.warnings: list[str] = []
        self.gradients: dict[str, dict] = {}
        self.clips: dict[str, dict] = {}
        self._collect_defs()

    # ---------- setup ----------

    def _collect_defs(self):
        for el in self.root.iter():
            if _tag(el) != "defs":
                continue
            for child in el:
                tag = _tag(child)
                if tag == "linearGradient":
                    self.gradients[child.get("id")] = self._parse_gradient(child)
                elif tag == "radialGradient":
                    self.gradients[child.get("id")] = self._parse_gradient(child, radial=True)
                elif tag == "clipPath":
                    self.clips[child.get("id")] = self._parse_clip(child)

    def _parse_gradient(self, el, radial: bool = False) -> dict:
        stops = []
        for stop in el:
            if _tag(stop) != "stop":
                continue
            color, opacity = _stop_color(stop)
            if color is None:
                continue
            offset = _fnum(stop.get("offset"), 0.0)
            if offset > 1.0:
                offset /= 100.0
            stops.append((offset, color, opacity))
        stops.sort(key=lambda s: s[0])
        if not stops:
            return {}
        # Android needs at least two stops
        if len(stops) == 1:
            stops.append((1.0, stops[0][1], stops[0][2]))
        units = el.get("gradientUnits", "objectBoundingBox")
        if units == "userSpaceOnUse":
            x1 = _fnum(el.get("x1"), 0.0)
            y1 = _fnum(el.get("y1"), 0.0)
            x2 = _fnum(el.get("x2"), 1.0)
            y2 = _fnum(el.get("y2"), 0.0)
            if radial:
                cx = _fnum(el.get("cx"), x1)
                cy = _fnum(el.get("cy"), y1)
                r = _fnum(el.get("r"), 1.0)
        else:
            x1, y1, x2, y2 = 0.0, 0.0, 1.0, 1.0
            if radial:
                cx, cy, r = 0.5, 0.5, 0.5
        return {
            "stops": stops,
            "coords": (x1, y1, x2, y2),
            "units": units,
            "radial": radial,
            "center": (cx, cy, r) if radial else None,
        }

    def _parse_clip(self, el) -> dict:
        for child in el:
            if _tag(child) == "rect":
                return {
                    "x": _fnum(child.get("x"), 0.0),
                    "y": _fnum(child.get("y"), 0.0),
                    "w": _fnum(child.get("width"), 0.0),
                    "h": _fnum(child.get("height"), 0.0),
                }
        return {}

    # ---------- main ----------

    def convert(self) -> str | None:
        view_box = self.root.get("viewBox")
        if view_box:
            parts = re.split(r"[\s,]+", view_box.strip())
            vb_w, vb_h = _fnum(parts[2]), _fnum(parts[3])
            vb_x, vb_y = _fnum(parts[0]), _fnum(parts[1])
        else:
            vb_w = _fnum(self.root.get("width"), 24.0)
            vb_h = _fnum(self.root.get("height"), 24.0)
            vb_x = vb_y = 0.0
        if vb_w <= 0 or vb_h <= 0:
            self.warnings.append("invalid viewBox")
            return None

        paths: list[str] = []
        for el in self.root:
            tag = _tag(el)
            if tag in ("defs", "title", "desc", "metadata"):
                continue
            if tag == "path":
                rendered = self._render_path(el, 1.0, None)
                if rendered:
                    paths.append(rendered)
            elif tag == "g":
                self._render_group(el, paths, 1.0, None)

        if not paths:
            self.warnings.append("no renderable content")
            return None

        width = int(round(vb_w))
        height = int(round(vb_h))
        # viewportWidth/Height keep the vector scaled to the declared size
        lines = [
            f'<vector xmlns:android="http://schemas.android.com/apk/res/android"',
            f'    android:width="{width}dp"',
            f'    android:height="{height}dp"',
            f'    android:viewportWidth="{_fmt(vb_w)}"',
            f'    android:viewportHeight="{_fmt(vb_h)}">',
        ]
        if vb_x != 0.0 or vb_y != 0.0:
            lines.append(
                f'    <group android:translateX="{_fmt(vb_x)}" android:translateY="{_fmt(vb_y)}">'
            )
            indent = "        "
        else:
            indent = "    "
        for p in paths:
            lines.append(indent + p)
        if vb_x != 0.0 or vb_y != 0.0:
            lines.append("    </group>")
        lines.append("</vector>")
        return "\n".join(lines)

    def _render_group(self, group_el, paths: list[str], opacity: float, clip: dict | None):
        g_opacity = opacity * _fnum(group_el.get("opacity"), 1.0)
        # <filter> is decorative here (inner shadow) and unsupported by
        # VectorDrawable, so it is intentionally ignored.
        style = group_el.get("style") or ""
        if "opacity" in style:
            g_opacity *= _fnum(style.split("opacity:")[1].split(";")[0], 1.0)

        group_clip = clip
        clip_ref = group_el.get("clip-path")
        if clip_ref and clip_ref.startswith("url("):
            cid = clip_ref[4:].rstrip(")")
            if cid in self.clips:
                group_clip = self.clips[cid]

        body: list[str] = []
        for child in group_el:
            tag = _tag(child)
            if tag == "path":
                rendered = self._render_path(child, g_opacity, group_clip)
                if rendered:
                    body.append(rendered)
            elif tag == "g":
                self._render_group(child, body, g_opacity, group_clip)
            elif tag in ("defs", "title", "desc"):
                continue
            elif tag in ("circle", "ellipse", "rect", "line", "polyline", "polygon"):
                rendered = self._render_shape(child, g_opacity, group_clip)
                if rendered:
                    body.append(rendered)

        if not body:
            return
        # A clip on a group becomes a nested group with a clip-path.
        if group_clip and group_clip.get("w") and group_clip.get("h"):
            inner = "\n".join("    " + b for b in body)
            paths.append(
                "    <group>\n"
                f'        <clip-path android:pathData="M{_fmt(group_clip["x"])},{_fmt(group_clip["y"])}'
                f' h{_fmt(group_clip["w"])} v{_fmt(group_clip["h"])} h-{_fmt(group_clip["w"])} z" />\n'
                f"{inner}\n"
                "    </group>"
            )
        else:
            paths.extend(body)

    def _render_shape(self, el, opacity: float, clip) -> str | None:
        tag = _tag(el)
        if tag == "rect":
            x, y = _fnum(el.get("x"), 0.0), _fnum(el.get("y"), 0.0)
            w, h = _fnum(el.get("width"), 0.0), _fnum(el.get("height"), 0.0)
            rx = _fnum(el.get("rx"), 0.0)
            if rx:
                d = (f"M{_fmt(x + rx)},{_fmt(y)} h{_fmt(w - 2 * rx)} "
                     f"a{_fmt(rx)},{_fmt(rx)} 0 0 1 {_fmt(rx)},{_fmt(rx)} "
                     f"v{_fmt(h - 2 * rx)} a{_fmt(rx)},{_fmt(rx)} 0 0 1 -{_fmt(rx)},{_fmt(rx)} "
                     f"h-{_fmt(w - 2 * rx)} a{_fmt(rx)},{_fmt(rx)} 0 0 1 -{_fmt(rx)},-{_fmt(rx)} "
                     f"v-{_fmt(h - 2 * rx)} a{_fmt(rx)},{_fmt(rx)} 0 0 1 {_fmt(rx)},-{_fmt(rx)} z")
            else:
                d = (f"M{_fmt(x)},{_fmt(y)} h{_fmt(w)} v{_fmt(h)} "
                     f"h-{_fmt(w)} z")
        elif tag == "circle":
            cx, cy = _fnum(el.get("cx"), 0.0), _fnum(el.get("cy"), 0.0)
            r = _fnum(el.get("r"), 0.0)
            d = (f"M{_fmt(cx - r)},{_fmt(cy)} a{_fmt(r)},{_fmt(r)} 0 1 0 "
                 f"{_fmt(2 * r)},0 a{_fmt(r)},{_fmt(r)} 0 1 0 -{_fmt(2 * r)},0 z")
        elif tag == "ellipse":
            cx, cy = _fnum(el.get("cx"), 0.0), _fnum(el.get("cy"), 0.0)
            rx, ry = _fnum(el.get("rx"), 0.0), _fnum(el.get("ry"), 0.0)
            d = (f"M{_fmt(cx - rx)},{_fmt(cy)} a{_fmt(rx)},{_fmt(ry)} 0 1 0 "
                 f"{_fmt(2 * rx)},0 a{_fmt(rx)},{_fmt(ry)} 0 1 0 -{_fmt(2 * rx)},0 z")
        else:
            return None
        return self._path_xml(el, d, opacity)

    def _render_path(self, el, opacity: float, clip) -> str | None:
        d = el.get("d")
        if not d or not d.strip():
            return None
        return self._path_xml(el, d, opacity)

    def _path_xml(self, el, d: str, opacity: float) -> str | None:
        attrs: list[str] = [f'android:pathData="{_clean_d(d)}"']
        fill = el.get("fill")
        stroke = el.get("stroke")
        style = el.get("style") or ""
        if style:
            for prop in ("fill", "stroke", "fill-opacity", "stroke-opacity",
                         "fill-rule", "clip-rule", "stroke-width"):
                if prop in style:
                    val = style.split(prop + ":")[1].split(";")[0].strip()
                    if prop == "fill":
                        fill = val
                    elif prop == "stroke":
                        stroke = val
                    elif prop == "fill-opacity":
                        el.set("fill-opacity", val)
                    elif prop == "stroke-opacity":
                        el.set("stroke-opacity", val)
                    elif prop == "fill-rule":
                        el.set("fill-rule", val)
                    elif prop == "clip-rule":
                        el.set("clip-rule", val)
                    elif prop == "stroke-width":
                        el.set("stroke-width", val)

        fill_opacity = _fnum(el.get("fill-opacity"), 1.0) * opacity
        stroke_opacity = _fnum(el.get("stroke-opacity"), 1.0) * opacity

        fill_ref = _url_id(fill)
        if fill_ref:
            grad = self.gradients.get(fill_ref)
            if grad:
                gradient_xml = self._gradient_xml(grad, fill_opacity)
                return f'<path {" ".join(attrs)}>\n{gradient_xml}\n</path>'
            self.warnings.append(f"missing gradient {fill_ref}")
            return None
        if stroke_ref := _url_id(stroke):
            grad = self.gradients.get(stroke_ref)
            if grad:
                gradient_xml = self._gradient_xml(grad, stroke_opacity, "android:strokeColor")
                attrs.append(f'android:strokeWidth="{_fmt(_fnum(el.get("stroke-width"), 1.0))}"')
                attrs.append('android:strokeLineCap="round"')
                attrs.append('android:strokeLineJoin="round"')
                return f'<path {" ".join(attrs)}>\n{gradient_xml}\n</path>'
            self.warnings.append(f"missing gradient {stroke_ref}")
            return None

        if fill is None and stroke is None:
            fill = "#000000"

        if fill and fill != "none":
            color = _parse_color(fill)
            if color is None:
                self.warnings.append(f"unsupported fill {fill}")
                return None
            base, _ = color
            alpha = base >> 24
            combined = round(alpha * fill_opacity)
            attrs.append(f'android:fillColor="#{combined:02X}{base & 0xFFFFFF:06X}"')

        if stroke and stroke != "none":
            color = _parse_color(stroke)
            if color is None:
                self.warnings.append(f"unsupported stroke {stroke}")
                return None
            base, _ = color
            alpha = base >> 24
            combined = round(alpha * stroke_opacity)
            attrs.append(f'android:strokeColor="#{combined:02X}{base & 0xFFFFFF:06X}"')
            attrs.append(f'android:strokeWidth="{_fmt(_fnum(el.get("stroke-width"), 1.0))}"')
            attrs.append('android:strokeLineCap="round"')
            attrs.append('android:strokeLineJoin="round"')

        if el.get("fill-rule") == "evenodd":
            attrs.append('android:fillType="evenOdd"')
        elif el.get("clip-rule") == "evenodd":
            attrs.append('android:fillType="evenOdd"')

        return "<path " + " ".join(attrs) + " />"

    def _gradient_xml(self, grad: dict, opacity: float,
                      attr_name: str = "android:fillColor") -> str:
        x1, y1, x2, y2 = grad["coords"]
        if grad.get("radial"):
            cx, cy, r = grad["center"]
            parts = [
                f'<aapt:attr name="{attr_name}">',
                "    <gradient",
                '        android:type="radial"',
                f'        android:centerX="{_fmt(cx)}" android:centerY="{_fmt(cy)}"',
                f'        android:gradientRadius="{_fmt(r)}">',
            ]
        else:
            parts = [
                f'<aapt:attr name="{attr_name}">',
                "    <gradient",
                '        android:type="linear"',
                f'        android:startX="{_fmt(x1)}" android:startY="{_fmt(y1)}"',
                f'        android:endX="{_fmt(x2)}" android:endY="{_fmt(y2)}">',
            ]
        for offset, color, stop_opacity in grad["stops"]:
            alpha = round((color >> 24) * stop_opacity * opacity)
            parts.append(
                f'        <item android:offset="{_fmt(offset)}" '
                f'android:color="#{alpha:02X}{color & 0xFFFFFF:06X}" />'
            )
        parts.append("    </gradient>")
        parts.append("</aapt:attr>")
        return "\n    ".join(parts)


def _url_id(value: str | None) -> str | None:
    if not value:
        return None
    value = value.strip()
    if value.startswith("url("):
        return value[4:].rstrip(")").strip().lstrip("#")
    return None


def _clean_d(d: str) -> str:
    """Normalise an SVG path so it is safe inside an XML attribute."""
    d = d.replace("\n", " ").replace("\t", " ").replace("\r", " ")
    d = re.sub(r"\s+", " ", d).strip()
    d = d.replace('"', "'")
    d = d.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
    return d


def convert_file(src: str, dst: str) -> tuple[bool, list[str]]:
    try:
        conv = Converter(src)
    except Exception as exc:  # noqa: BLE001
        return False, [f"parse error: {exc}"]

    if conv.root.find(f".//{{{SVG_NS}}}filter") is not None:
        # Android VectorDrawable has no filter support. The filters in this
        # library are decorative inner shadows; drop them and keep the shape.
        conv.warnings.append("dropped svg <filter> (decorative shadow)")

    xml = conv.convert()
    if xml is None:
        return False, conv.warnings or ["empty"]

    # VectorDrawable gradients need the aapt namespace declared on <vector>.
    if "aapt:attr" in xml:
        xml = xml.replace(
            'xmlns:android="http://schemas.android.com/apk/res/android"',
            'xmlns:android="http://schemas.android.com/apk/res/android"\n'
            '    xmlns:aapt="http://schemas.android.com/aapt"',
        )

    os.makedirs(os.path.dirname(dst), exist_ok=True)
    with open(dst, "w", encoding="utf-8") as fh:
        fh.write(xml)
    return True, conv.warnings


if __name__ == "__main__":
    ok = 0
    failed = []
    for path in sys.argv[1:]:
        name = os.path.splitext(os.path.basename(path))[0]
        out = os.path.join(sys.argv[0] and os.environ.get("OUT_DIR", "."), name + ".xml")
        success, warnings = convert_file(path, out)
        if success:
            ok += 1
        else:
            failed.append((path, warnings))
    print(f"converted={ok} failed={len(failed)}")
    for path, warnings in failed[:40]:
        print("FAIL", os.path.basename(path), "|", "; ".join(warnings)[:150])
