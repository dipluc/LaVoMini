"""Sinh layout KH08 · Phương thức thanh toán của tài khoản."""
import sys

OUT = sys.argv[1]

CARD = 'android:layout_width="match_parent" android:layout_height="wrap_content" android:orientation="vertical" android:padding="16dp" android:background="@drawable/bg_white_r15"'
LABEL = 'android:layout_width="wrap_content" android:layout_height="wrap_content" android:fontFamily="@font/inter_semibold" android:textSize="11sp" android:includeFontPadding="false" android:textColor="@color/brand_800"'


def option(id_, radio_id, icon, title, sub, top):
    return f'''        <LinearLayout android:id="@+id/{id_}" android:layout_width="match_parent" android:layout_height="wrap_content" android:layout_marginTop="{top}dp" android:orientation="horizontal" android:gravity="center_vertical" android:padding="12dp" android:background="@drawable/bg_segmented_unselected" android:clickable="true" android:focusable="true">
          <ImageView android:layout_width="36dp" android:layout_height="36dp" android:padding="6dp" android:src="@drawable/{icon}" android:contentDescription="@null" android:background="@drawable/bg_white_r15" />
          <LinearLayout android:layout_width="0dp" android:layout_height="wrap_content" android:layout_weight="1" android:layout_marginStart="12dp" android:orientation="vertical">
            <TextView android:layout_width="match_parent" android:layout_height="wrap_content" android:fontFamily="@font/inter_semibold" android:textSize="14.5sp" android:includeFontPadding="false" android:text="{title}" android:textColor="@color/text_primary" />
            <TextView android:layout_width="match_parent" android:layout_height="wrap_content" android:layout_marginTop="4dp" android:fontFamily="@font/inter_medium" android:textSize="12sp" android:text="{sub}" android:textColor="@color/text_tertiary" />
          </LinearLayout>
          <TextView android:id="@+id/{radio_id}" android:layout_width="wrap_content" android:layout_height="wrap_content" android:layout_marginStart="8dp" android:text="○" android:textSize="20sp" android:includeFontPadding="false" android:textColor="@color/text_tertiary" />
        </LinearLayout>
'''


xml = f'''<?xml version="1.0" encoding="utf-8"?>
<!-- KH08 · Phương thức thanh toán của tài khoản: mặc định khi đặt đơn + tài khoản nhận hoàn tiền. -->
<androidx.constraintlayout.widget.ConstraintLayout xmlns:android="http://schemas.android.com/apk/res/android" xmlns:app="http://schemas.android.com/apk/res-auto" xmlns:tools="http://schemas.android.com/tools" android:id="@+id/main" android:layout_width="match_parent" android:layout_height="match_parent" android:background="@color/surface_page" tools:context=".feature.customer.Kh08Activity">
  <androidx.constraintlayout.widget.ConstraintLayout android:id="@+id/topBar" android:layout_width="match_parent" android:layout_height="64dp" android:background="@color/surface_card" app:layout_constraintTop_toTopOf="parent">
    <ImageView android:id="@+id/back" android:layout_width="40dp" android:layout_height="40dp" android:layout_marginStart="12dp" android:padding="9dp" android:src="@drawable/ic_arrow_left_dark" android:contentDescription="Quay lại" android:background="?attr/selectableItemBackgroundBorderless" app:tint="@color/text_primary" app:layout_constraintStart_toStartOf="parent" app:layout_constraintTop_toTopOf="parent" app:layout_constraintBottom_toBottomOf="parent" />
    <TextView android:layout_width="0dp" android:layout_height="wrap_content" android:layout_marginStart="56dp" android:layout_marginEnd="56dp" android:gravity="center" android:fontFamily="@font/inter_semibold" android:textSize="17sp" android:includeFontPadding="false" android:text="Phương thức thanh toán" android:textColor="@color/text_primary" app:layout_constraintStart_toStartOf="parent" app:layout_constraintEnd_toEndOf="parent" app:layout_constraintTop_toTopOf="parent" app:layout_constraintBottom_toBottomOf="parent" />
  </androidx.constraintlayout.widget.ConstraintLayout>
  <androidx.core.widget.NestedScrollView android:layout_width="0dp" android:layout_height="0dp" android:fillViewport="true" android:scrollbars="none" app:layout_constraintTop_toBottomOf="@id/topBar" app:layout_constraintBottom_toBottomOf="parent" app:layout_constraintStart_toStartOf="parent" app:layout_constraintEnd_toEndOf="parent">
    <LinearLayout android:layout_width="match_parent" android:layout_height="wrap_content" android:orientation="vertical" android:paddingStart="16dp" android:paddingEnd="16dp" android:paddingTop="16dp" android:paddingBottom="24dp">
      <LinearLayout {CARD}>
        <TextView {LABEL} android:text="MẶC ĐỊNH KHI ĐẶT ĐƠN" />
{option("optCod", "rdCod", "ic_banknote_outline", "Tiền mặt khi nhận đồ", "Trả shipper lúc giao trả đồ", 12)}{option("optTransfer", "rdTransfer", "ic_credit_card_outline", "Chuyển khoản (VietQR)", "Quét mã ở bước xác nhận đơn, tự điền số tiền", 8)}        <TextView android:layout_width="match_parent" android:layout_height="wrap_content" android:layout_marginTop="10dp" android:fontFamily="@font/inter_medium" android:textSize="12sp" android:text="Bạn vẫn đổi được phương thức cho từng đơn khi đặt." android:textColor="@color/text_tertiary" />
      </LinearLayout>
      <LinearLayout {CARD} android:layout_marginTop="12dp">
        <TextView {LABEL} android:text="TÀI KHOẢN NHẬN HOÀN TIỀN" />
        <TextView android:layout_width="match_parent" android:layout_height="wrap_content" android:layout_marginTop="6dp" android:fontFamily="@font/inter_medium" android:textSize="12sp" android:lineSpacingExtra="2dp" android:text="Dùng khi tiệm hoàn tiền chênh lệch cân hoặc bồi thường khiếu nại." android:textColor="@color/text_tertiary" />
        <LinearLayout android:id="@+id/accountList" android:layout_width="match_parent" android:layout_height="wrap_content" android:orientation="vertical" />
        <TextView android:id="@+id/tvNoAccount" android:layout_width="match_parent" android:layout_height="wrap_content" android:layout_marginTop="12dp" android:gravity="center" android:padding="14dp" android:background="@drawable/bg_segmented_unselected" android:fontFamily="@font/inter_medium" android:textSize="13sp" android:text="Chưa có tài khoản nào" android:textColor="@color/text_tertiary" />
        <TextView android:id="@+id/btnAddAccount" android:layout_width="match_parent" android:layout_height="44dp" android:layout_marginTop="12dp" android:gravity="center" android:fontFamily="@font/inter_semibold" android:textSize="13.5sp" android:includeFontPadding="false" android:text="＋  Thêm tài khoản ngân hàng" android:textColor="@color/brand_800" android:background="@drawable/bg_chip" android:clickable="true" android:focusable="true" />
      </LinearLayout>
      <LinearLayout android:layout_width="match_parent" android:layout_height="wrap_content" android:layout_marginTop="12dp" android:orientation="horizontal" android:gravity="center_vertical" android:padding="14dp" android:background="@drawable/bg_mint_soft_r14">
        <ImageView android:layout_width="22dp" android:layout_height="22dp" android:src="@drawable/ic_shield_check_teal" android:contentDescription="@null" app:tint="@color/brand_800" />
        <TextView android:layout_width="0dp" android:layout_height="wrap_content" android:layout_weight="1" android:layout_marginStart="10dp" android:fontFamily="@font/inter_medium" android:textSize="12.5sp" android:lineSpacingExtra="3dp" android:text="Số tài khoản chỉ lưu trên máy này và được che khi hiển thị. GiặtHub không bao giờ hỏi mật khẩu hay mã OTP." android:textColor="@color/brand_800" />
      </LinearLayout>
    </LinearLayout>
  </androidx.core.widget.NestedScrollView>
</androidx.constraintlayout.widget.ConstraintLayout>
'''
open(OUT, "w", encoding="utf-8").write(xml)
print("wrote", OUT)
