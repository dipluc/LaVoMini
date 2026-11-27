"""Generate an Activity class for every screen in the Figma design.

The generated activities are intentionally thin: they bind the generated
layout, wire the design's primary action to the next screen in the flow and
delegate everything else to the shared navigation helper.
"""
import os
import sys

from figma_tree import parse
from gen_common import (activity_class, feature_of, layout_name, package_of,
                        screen_key, screen_title, view_id)

HERE = os.path.dirname(os.path.abspath(__file__))
PROJECT = os.path.dirname(HERE)
JAVA_ROOT = os.path.join(PROJECT, "app", "src", "main", "java", "com",
                         "example", "myapplication", "feature")

TEMPLATE = '''package {package};

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.navigation.Flow;

/**
 * {title}.
 *
 * <p>Generated from the Figma frame {node_id}.
 */
public class {cls} extends AppCompatActivity {{

    @Override
    protected void onCreate(Bundle savedInstanceState) {{
        super.onCreate(savedInstanceState);
        setContentView(R.layout.{layout});

{extra}    }}
}}
'''

ACTION_LINE = '        Flow.bindActions(this, R.id.{action_id});\n'
BACK_LINE = '        Flow.bindBack(this, R.id.{back_id});\n'


def footer_children(root):
    """The children of the screen's action footer."""
    for child in root.children:
        if child.name.startswith("Hành động"):
            return child.children
    return []


def action_id(root):
    """The id of the screen's primary action, when the design has one."""
    for sub in footer_children(root):
        if sub.tag == "frame" and sub.children:
            return view_id(sub.name)
    return None


def back_id(root):
    """The id of the screen's secondary link, when the design has one."""
    for sub in footer_children(root):
        if sub.tag == "text":
            return view_id(sub.name)
    return None


def main() -> int:
    screens = parse()
    wanted = set(sys.argv[1:])
    written = 0

    for name, root in screens.items():
        key = screen_key(name)
        if wanted and key not in wanted:
            continue

        package = package_of(name)
        cls = activity_class(name)
        directory = os.path.join(JAVA_ROOT, feature_of(name))
        os.makedirs(directory, exist_ok=True)

        primary = action_id(root)
        back = back_id(root)

        lines = []
        if primary is not None:
            lines.append(ACTION_LINE.format(action_id=primary))
        if back is not None:
            lines.append(BACK_LINE.format(back_id=back))
        if not lines:
            lines.append(BACK_LINE.format(back_id="back"))

        source = TEMPLATE.format(
            package=package,
            cls=cls,
            title=screen_title(name),
            node_id=root.id,
            layout=layout_name(name),
            extra="".join(lines),
        )
        with open(os.path.join(directory, cls + ".java"), "w",
                  encoding="utf-8") as handle:
            handle.write(source)
        written += 1

    print(f"{written} activities generated")
    return 0


if __name__ == "__main__":
    sys.exit(main())
