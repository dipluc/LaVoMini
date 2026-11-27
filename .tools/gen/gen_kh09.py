"""Sinh layout KH09 · Đánh giá dịch vụ (co giãn, sao bấm được, chip chọn nhiều)."""
import sys

OUT = sys.argv[1]


def stars(prefix):
    return "\n".join(
        f'          <TextView android:id="@+id/{prefix}{i}" android:layout_width="44dp" android:layout_height="44dp" '
        f'android:gravity="center" android:text="★" android:textSize="30sp" android:textColor="#FFF2B33D" '
        f'android:includeFontPadding="false" android:clickable="true" android:focusable="true" '
        f'android:background="?attr/selectableItemBackgroundBorderless" />'
        for i in range(1, 6)
    )


def chip(id_, text, first=False):
    ms = "" if first else ' android:layout_marginStart="8dp"'
    return (
        f'          <TextView android:id="@+id/{id_}" android:layout_width="0dp" android:layout_height="36dp" '
        f'android:layout_weight="1"{ms} android:gravity="center" android:fontFamily="@font/inter_medium" '
        f'android:textSize="12.5sp" android:includeFontPadding="false" android:text="{text}" '
        f'android:textColor="@color/text_secondary" android:background="@drawable/bg_segmented_unselected" '
        f'android:clickable="true" android:focusable="true" />'
    )


CARD = 'android:layout_width="match_parent" android:layout_height="wrap_content" android:orientation="vertical" android:padding="16dp" android:background="@drawable/bg_white_r15"'
H = 'android:layout_width="wrap_content" android:layout_height="wrap_content" android:fontFamily="@font/inter_semibold" android:textSize="15sp" android:includeFontPadding="false" android:textColor="@color/text_primary"'

xml = f'''<?xml version="1.0" encoding="utf-8"?>
<!-- KH09 · Đánh giá dịch vụ — sao bấm được, chip chọn nhiều, lưu vào bảng reviews. -->
<androidx.constraintlayout.widget.ConstraintLayout xmlns:android="http://schemas.android.com/apk/res/android" xmlns:app="http://schemas.android.com/apk/res-auto" xmlns:tools="http://schemas.android.com/tools" android:id="@+id/main" android:layout_width="match_parent" android:layout_height="match_parent" android:background="@color/surface_page" tools:context=".feature.customer.Kh09Activity">
  <androidx.constraintlayout.widget.ConstraintLayout android:id="@+id/topBar" android:layout_width="match_parent" android:layout_height="64dp" android:background="@color/surface_card" app:layout_constraintTop_toTopOf="parent">
    <ImageView android:id="@+id/back" android:layout_width="40dp" android:layout_height="40dp" android:layout_marginStart="12dp" android:padding="9dp" android:src="@drawable/ic_arrow_left_dark" android:contentDescription="Quay lại" android:background="?attr/selectableItemBackgroundBorderless" app:tint="@color/text_primary" app:layout_constraintStart_toStartOf="parent" app:layout_constraintTop_toTopOf="parent" app:layout_constraintBottom_toBottomOf="parent" />
    <TextView android:layout_width="0dp" android:layout_height="wrap_content" android:layout_marginStart="56dp" android:layout_marginEnd="56dp" android:gravity="center" android:fontFamily="@font/inter_semibold" android:textSize="17sp" android:includeFontPadding="false" android:text="Đánh giá dịch vụ" android:textColor="@color/text_primary" app:layout_constraintStart_toStartOf="parent" app:layout_constraintEnd_toEndOf="parent" app:layout_constraintTop_toTopOf="parent" app:layout_constraintBottom_toBottomOf="parent" />
  </androidx.constraintlayout.widget.ConstraintLayout>
  <androidx.core.widget.NestedScrollView android:layout_width="0dp" android:layout_height="0dp" android:fillViewport="true" android:scrollbars="none" app:layout_constraintTop_toBottomOf="@id/topBar" app:layout_constraintBottom_toTopOf="@id/actionBar" app:layout_constraintStart_toStartOf="parent" app:layout_constraintEnd_toEndOf="parent">
    <LinearLayout android:layout_width="match_parent" android:layout_height="wrap_content" android:orientation="vertical" android:paddingStart="16dp" android:paddingEnd="16dp" android:paddingTop="16dp" android:paddingBottom="24dp">
      <LinearLayout {CARD}>
        <TextView android:layout_width="wrap_content" android:layout_height="wrap_content" android:fontFamily="@font/inter_semibold" android:textSize="11sp" android:includeFontPadding="false" android:text="ĐƠN ĐÃ HOÀN TẤT" android:textColor="@color/brand_800" />
        <TextView android:id="@+id/tvShopName" android:layout_width="match_parent" android:layout_height="wrap_content" android:layout_marginTop="8dp" android:fontFamily="@font/inter_semibold" android:textSize="16sp" android:includeFontPadding="false" android:text="Giặt Sạch 24h" android:textColor="@color/text_primary" />
        <TextView android:id="@+id/tvOrderMeta" android:layout_width="match_parent" android:layout_height="wrap_content" android:layout_marginTop="6dp" android:fontFamily="@font/inter_medium" android:textSize="12sp" android:includeFontPadding="false" android:text="Đã hoàn tất" android:textColor="@color/text_tertiary" />
      </LinearLayout>
      <LinearLayout {CARD} android:layout_marginTop="12dp">
        <TextView {H} android:text="Đánh giá tiệm" />
        <LinearLayout android:layout_width="wrap_content" android:layout_height="wrap_content" android:layout_gravity="center_horizontal" android:layout_marginTop="8dp" android:orientation="horizontal">
{stars("shopStar")}
        </LinearLayout>
        <TextView android:id="@+id/tvShopStarLabel" android:layout_width="match_parent" android:layout_height="wrap_content" android:gravity="center" android:fontFamily="@font/inter_medium" android:textSize="13sp" android:text="Rất hài lòng" android:textColor="@color/brand_800" />
        <TextView android:layout_width="wrap_content" android:layout_height="wrap_content" android:layout_marginTop="14dp" android:fontFamily="@font/inter_medium" android:textSize="12sp" android:includeFontPadding="false" android:text="Điều bạn thích (chọn nhiều)" android:textColor="@color/text_tertiary" />
        <LinearLayout android:layout_width="match_parent" android:layout_height="wrap_content" android:layout_marginTop="8dp" android:orientation="horizontal">
{chip("tagClean", "Sạch thơm", True)}
{chip("tagOnTime", "Đúng hẹn")}
{chip("tagFolded", "Gấp gọn")}
        </LinearLayout>
        <LinearLayout android:layout_width="match_parent" android:layout_height="wrap_content" android:layout_marginTop="8dp" android:orientation="horizontal">
{chip("tagFriendly", "Thân thiện", True)}
{chip("tagPrice", "Giá hợp lý")}
{chip("tagPacked", "Đóng gói kỹ")}
        </LinearLayout>
      </LinearLayout>
      <LinearLayout {CARD} android:layout_marginTop="12dp">
        <TextView {H} android:text="Đánh giá shipper" />
        <TextView android:id="@+id/tvShipperName" android:layout_width="match_parent" android:layout_height="wrap_content" android:layout_marginTop="4dp" android:fontFamily="@font/inter_medium" android:textSize="12sp" android:includeFontPadding="false" android:text="Tài xế giao nhận" android:textColor="@color/text_tertiary" />
        <LinearLayout android:layout_width="wrap_content" android:layout_height="wrap_content" android:layout_gravity="center_horizontal" android:layout_marginTop="8dp" android:orientation="horizontal">
{stars("shipStar")}
        </LinearLayout>
        <TextView android:id="@+id/tvShipStarLabel" android:layout_width="match_parent" android:layout_height="wrap_content" android:gravity="center" android:fontFamily="@font/inter_medium" android:textSize="13sp" android:text="Rất hài lòng" android:textColor="@color/brand_800" />
      </LinearLayout>
      <LinearLayout {CARD} android:layout_marginTop="12dp">
        <TextView {H} android:text="Chia sẻ trải nghiệm" />
        <EditText android:id="@+id/etComment" android:layout_width="match_parent" android:layout_height="wrap_content" android:layout_marginTop="10dp" android:minHeight="96dp" android:gravity="top|start" android:padding="12dp" android:background="@drawable/bg_input_field" android:fontFamily="@font/inter_medium" android:textSize="14sp" android:hint="Đồ có sạch thơm, giao đúng hẹn không?" android:textColorHint="@color/text_tertiary" android:textColor="@color/text_primary" android:inputType="textMultiLine|textCapSentences" android:maxLength="300" android:importantForAutofill="no" />
        <TextView android:id="@+id/tvCommentCount" android:layout_width="match_parent" android:layout_height="wrap_content" android:layout_marginTop="6dp" android:gravity="end" android:fontFamily="@font/inter_medium" android:textSize="11sp" android:text="0/300" android:textColor="@color/text_tertiary" />
        <TextView android:id="@+id/btnAddPhoto" android:layout_width="match_parent" android:layout_height="44dp" android:layout_marginTop="8dp" android:gravity="center" android:fontFamily="@font/inter_semibold" android:textSize="13.5sp" android:includeFontPadding="false" android:text="＋  Thêm ảnh (0/5)" android:textColor="@color/brand_800" android:background="@drawable/bg_chip" android:clickable="true" android:focusable="true" />
      </LinearLayout>
      <LinearLayout android:layout_width="match_parent" android:layout_height="wrap_content" android:layout_marginTop="12dp" android:orientation="horizontal" android:gravity="center_vertical" android:padding="14dp" android:background="@drawable/bg_mint_soft_r14">
        <ImageView android:layout_width="22dp" android:layout_height="22dp" android:src="@drawable/ic_shield_check_teal" android:contentDescription="@null" app:tint="@color/brand_800" />
        <TextView android:layout_width="0dp" android:layout_height="wrap_content" android:layout_weight="1" android:layout_marginStart="10dp" android:fontFamily="@font/inter_medium" android:textSize="12.5sp" android:lineSpacingExtra="3dp" android:text="Đánh giá trung thực giúp khách khác chọn tiệm và giúp đối tác cải thiện." android:textColor="@color/brand_800" />
      </LinearLayout>
    </LinearLayout>
  </androidx.core.widget.NestedScrollView>
  <LinearLayout android:id="@+id/actionBar" android:layout_width="0dp" android:layout_height="wrap_content" android:orientation="vertical" android:paddingStart="16dp" android:paddingEnd="16dp" android:paddingTop="12dp" android:paddingBottom="14dp" android:background="@color/surface_card" app:layout_constraintBottom_toBottomOf="parent" app:layout_constraintStart_toStartOf="parent" app:layout_constraintEnd_toEndOf="parent">
    <TextView android:id="@+id/guiDanhGia" android:layout_width="match_parent" android:layout_height="48dp" android:gravity="center" android:fontFamily="@font/inter_semibold" android:textSize="15sp" android:includeFontPadding="false" android:text="Gửi đánh giá" android:textColor="@color/brand_800" android:background="@drawable/bg_cyan_primary_r13" android:clickable="true" android:focusable="true" />
    <TextView android:layout_width="match_parent" android:layout_height="wrap_content" android:layout_marginTop="6dp" android:gravity="center" android:fontFamily="@font/inter_medium" android:textSize="11.5sp" android:text="Tên hiển thị của bạn sẽ xuất hiện cùng đánh giá." android:textColor="@color/text_tertiary" />
  </LinearLayout>
</androidx.constraintlayout.widget.ConstraintLayout>
'''

with open(OUT, "w", encoding="utf-8") as f:
    f.write(xml)
print("wrote", OUT)
