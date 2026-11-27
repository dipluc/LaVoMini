"""Print the top-level structure of one or more screens from the Figma dump."""
import sys

from figma_tree import parse


def main() -> int:
    screens = parse()
    targets = sys.argv[1:] or list(screens)[:5]
    for name in list(screens):
        if any(t.lower() in name.lower() for t in targets):
            root = screens[name]
            print(f"### {name}  ({root.w}x{root.h})")
            for child in root.children:
                kids = ", ".join(
                    f"{k.tag}:{k.name}" for k in child.children[:12])
                print(f"   {child.tag:<18} {child.name:<34} "
                      f"({child.x},{child.y}) {child.w}x{child.h}")
                if kids:
                    print(f"       {kids}")
            print()
    return 0


if __name__ == "__main__":
    sys.exit(main())
