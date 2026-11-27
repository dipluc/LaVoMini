import glob, io, os

LAYOUT_DIR = os.path.join("app","src","main","res","layout")

# 1) topBar height 100dp -> 68dp (scoped: height line immediately followed by surface_card bg)
OLD_H = 'android:layout_height="100dp"\n        android:background="@color/surface_card"\n        app:layout_constraintTop_toTopOf="parent">'
NEW_H = 'android:layout_height="68dp"\n        android:background="@color/surface_card"\n        app:layout_constraintTop_toTopOf="parent">'

# 2) back icon: 22dp @ marginTop 59 -> 40dp padded @ marginTop 20, marginStart 12
OLD_BACK = (
    '            android:layout_width="22dp"\n'
    '            android:layout_height="22dp"\n'
    '            android:contentDescription="@null"\n'
    '            android:src="@drawable/gsm_ic_arrowleft"\n'
    '            android:scaleType="centerInside"\n'
    '            app:layout_constraintStart_toStartOf="parent"\n'
    '            app:layout_constraintTop_toTopOf="parent"\n'
    '            android:layout_marginStart="20dp"\n'
    '            android:layout_marginTop="59dp">'
)
NEW_BACK = (
    '            android:layout_width="40dp"\n'
    '            android:layout_height="40dp"\n'
    '            android:padding="9dp"\n'
    '            android:contentDescription="Quay lại"\n'
    '            android:src="@drawable/gsm_ic_arrowleft"\n'
    '            android:scaleType="centerInside"\n'
    '            android:background="?attr/selectableItemBackgroundBorderless"\n'
    '            app:layout_constraintStart_toStartOf="parent"\n'
    '            app:layout_constraintTop_toTopOf="parent"\n'
    '            android:layout_marginStart="12dp"\n'
    '            android:layout_marginTop="16dp">'
)

# 3) title: marginStart 60 + marginTop 59 -> marginStart 56 + marginTop 24 (near back center)
OLD_TITLE = 'android:layout_marginStart="60dp"\n            android:layout_marginTop="59dp">'
NEW_TITLE = 'android:layout_marginStart="56dp"\n            android:layout_marginTop="24dp">'

changed = 0
for path in glob.glob(os.path.join(LAYOUT_DIR, "activity_*.xml")):
    s = io.open(path, encoding="utf-8").read()
    if OLD_H not in s:
        continue
    orig = s
    s = s.replace(OLD_H, NEW_H)
    s = s.replace(OLD_BACK, NEW_BACK)
    s = s.replace(OLD_TITLE, NEW_TITLE)
    if s != orig:
        io.open(path, "w", encoding="utf-8").write(s)
        changed += 1
print("files changed:", changed)
