"""Sinh layout KH10 (Gửi khiếu nại) và KH25 (Theo dõi khiếu nại) — co giãn, cùng phong cách."""
import os
import sys

OUT_DIR = sys.argv[1]

HEAD = '''<?xml version="1.0" encoding="utf-8"?>
<!-- {comment} -->
<androidx.constraintlayout.widget.ConstraintLayout xmlns:android="http://schemas.android.com/apk/res/android" xmlns:app="http://schemas.android.com/apk/res-auto" xmlns:tools="http://schemas.android.com/tools" android:id="@+id/main" android:layout_width="match_parent" android:layout_height="match_parent" android:background="@color/surface_page" tools:context=".feature.customer.{ctx}">
  <androidx.constraintlayout.widget.ConstraintLayout android:id="@+id/topBar" android:layout_width="match_parent" android:layout_height="64dp" android:background="@color/surface_card" app:layout_constraintTop_toTopOf="parent">
    <ImageView android:id="@+id/back" android:layout_width="40dp" android:layout_height="40dp" android:layout_marginStart="12dp" android:padding="9dp" android:src="@drawable/ic_arrow_left_dark" android:contentDescription="Quay lại" android:background="?attr/selectableItemBackgroundBorderless" app:tint="@color/text_primary" app:layout_constraintStart_toStartOf="parent" app:layout_constraintTop_toTopOf="parent" app:layout_constraintBottom_toBottomOf="parent" />
    <TextView android:layout_width="0dp" android:layout_height="wrap_content" android:layout_marginStart="56dp" android:layout_marginEnd="56dp" android:gravity="center" android:fontFamily="@font/inter_semibold" android:textSize="17sp" android:includeFontPadding="false" android:text="{title}" android:textColor="@color/text_primary" app:layout_constraintStart_toStartOf="parent" app:layout_constraintEnd_toEndOf="parent" app:layout_constraintTop_toTopOf="parent" app:layout_constraintBottom_toBottomOf="parent" />
  </androidx.constraintlayout.widget.ConstraintLayout>
  <androidx.core.widget.NestedScrollView android:layout_width="0dp" android:layout_height="0dp" android:fillViewport="true" android:scrollbars="none" app:layout_constraintTop_toBottomOf="@id/topBar" app:layout_constraintBottom_toTopOf="@id/actionBar" app:layout_constraintStart_toStartOf="parent" app:layout_constraintEnd_toEndOf="parent">
    <LinearLayout android:layout_width="match_parent" android:layout_height="wrap_content" android:orientation="vertical" android:paddingStart="16dp" android:paddingEnd="16dp" android:paddingTop="16dp" android:paddingBottom="24dp">
'''

MID = '''    </LinearLayout>
  </androidx.core.widget.NestedScrollView>
  <LinearLayout android:id="@+id/actionBar" android:layout_width="0dp" android:layout_height="wrap_content" android:orientation="vertical" android:paddingStart="16dp" android:paddingEnd="16dp" android:paddingTop="12dp" android:paddingBottom="14dp" android:background="@color/surface_card" app:layout_constraintBottom_toBottomOf="parent" app:layout_constraintStart_toStartOf="parent" app:layout_constraintEnd_toEndOf="parent">
'''

TAIL = '''  </LinearLayout>
</androidx.constraintlayout.widget.ConstraintLayout>
'''

CARD = 'android:layout_width="match_parent" android:layout_height="wrap_content" android:orientation="vertical" android:padding="16dp" android:background="@drawable/bg_white_r15"'
LABEL = 'android:layout_width="wrap_content" android:layout_height="wrap_content" android:fontFamily="@font/inter_semibold" android:textSize="11sp" android:includeFontPadding="false" android:textColor="@color/brand_800"'
H = 'android:layout_width="match_parent" android:layout_height="wrap_content" android:fontFamily="@font/inter_semibold" android:textSize="15sp" android:includeFontPadding="false" android:textColor="@color/text_primary"'
SUB = 'android:layout_width="match_parent" android:layout_height="wrap_content" android:fontFamily="@font/inter_medium" android:textSize="12.5sp" android:lineSpacingExtra="2dp" android:textColor="@color/text_tertiary"'
PRIMARY = 'android:layout_width="match_parent" android:layout_height="48dp" android:gravity="center" android:fontFamily="@font/inter_semibold" android:textSize="15sp" android:includeFontPadding="false" android:textColor="@color/brand_800" android:background="@drawable/bg_cyan_primary_r13" android:clickable="true" android:focusable="true"'
LINK = 'android:layout_width="match_parent" android:layout_height="wrap_content" android:layout_marginTop="8dp" android:gravity="center" android:padding="4dp" android:fontFamily="@font/inter_semibold" android:textSize="12.5sp" android:textColor="@color/brand_800" android:background="?attr/selectableItemBackground" android:clickable="true" android:focusable="true"'
GHOST = 'android:layout_width="match_parent" android:layout_height="44dp" android:gravity="center" android:fontFamily="@font/inter_semibold" android:textSize="13.5sp" android:includeFontPadding="false" android:textColor="@color/brand_800" android:background="@drawable/bg_chip" android:clickable="true" android:focusable="true"'
EDIT = 'android:layout_width="match_parent" android:layout_height="wrap_content" android:gravity="top|start" android:padding="12dp" android:background="@drawable/bg_input_field" android:fontFamily="@font/inter_medium" android:textSize="14sp" android:textColorHint="@color/text_tertiary" android:textColor="@color/text_primary" android:inputType="textMultiLine|textCapSentences" android:importantForAutofill="no"'


def note(text, bg="bg_mint_soft_r14", icon="ic_shield_check_teal", color="@color/brand_800", tint=True, top=12, id_=None):
    idattr = f' android:id="@+id/{id_}"' if id_ else ""
    t = f' app:tint="{color}"' if tint else ""
    return f'''      <LinearLayout{idattr} android:layout_width="match_parent" android:layout_height="wrap_content" android:layout_marginTop="{top}dp" android:orientation="horizontal" android:gravity="center_vertical" android:padding="14dp" android:background="@drawable/{bg}">
        <ImageView android:layout_width="22dp" android:layout_height="22dp" android:src="@drawable/{icon}" android:contentDescription="@null"{t} />
        <TextView android:layout_width="0dp" android:layout_height="wrap_content" android:layout_weight="1" android:layout_marginStart="10dp" android:fontFamily="@font/inter_medium" android:textSize="12.5sp" android:lineSpacingExtra="3dp" android:text="{text}" android:textColor="{color}" />
      </LinearLayout>
'''


def row(label, value_id, value):
    return f'''        <LinearLayout android:layout_width="match_parent" android:layout_height="wrap_content" android:layout_marginTop="10dp" android:orientation="horizontal" android:gravity="center_vertical">
          <TextView android:layout_width="0dp" android:layout_height="wrap_content" android:layout_weight="1" android:fontFamily="@font/inter_medium" android:textSize="13sp" android:text="{label}" android:textColor="@color/text_tertiary" />
          <TextView android:id="@+id/{value_id}" android:layout_width="wrap_content" android:layout_height="wrap_content" android:fontFamily="@font/inter_semibold" android:textSize="13sp" android:text="{value}" android:textColor="@color/text_primary" />
        </LinearLayout>
'''


# ---------------- KH10 · Gửi khiếu nại ----------------
kh10 = HEAD.format(comment="KH10 · Gửi khiếu nại — chọn đơn, vấn đề, mô tả, ảnh; lưu vào support_tickets.", ctx="Kh10Activity", title="Gửi khiếu nại")
kh10 += f'''      <LinearLayout android:id="@+id/orderCard" {CARD} android:clickable="true" android:focusable="true">
        <TextView {LABEL} android:text="ĐƠN CẦN HỖ TRỢ" />
        <LinearLayout android:layout_width="match_parent" android:layout_height="wrap_content" android:layout_marginTop="8dp" android:orientation="horizontal" android:gravity="center_vertical">
          <TextView android:id="@+id/tvOrderCode" android:layout_width="0dp" android:layout_height="wrap_content" android:layout_weight="1" android:fontFamily="@font/inter_semibold" android:textSize="16sp" android:includeFontPadding="false" android:text="Chọn đơn" android:textColor="@color/text_primary" />
          <TextView android:layout_width="wrap_content" android:layout_height="wrap_content" android:fontFamily="@font/inter_semibold" android:textSize="12.5sp" android:text="Đổi ›" android:textColor="@color/brand_800" />
        </LinearLayout>
        <TextView android:id="@+id/tvOrderMeta" {SUB} android:layout_marginTop="4dp" android:text="" />
      </LinearLayout>
      <LinearLayout {CARD} android:layout_marginTop="12dp">
        <TextView {H} android:text="Vấn đề gặp phải" />
        <LinearLayout android:id="@+id/issueField" android:layout_width="match_parent" android:layout_height="48dp" android:layout_marginTop="10dp" android:orientation="horizontal" android:gravity="center_vertical" android:paddingStart="12dp" android:paddingEnd="12dp" android:background="@drawable/bg_input_field" android:clickable="true" android:focusable="true">
          <TextView android:id="@+id/tvIssue" android:layout_width="0dp" android:layout_height="wrap_content" android:layout_weight="1" android:fontFamily="@font/inter_medium" android:textSize="14sp" android:text="Đồ bị hư hại" android:textColor="@color/text_primary" />
          <TextView android:layout_width="wrap_content" android:layout_height="wrap_content" android:text="⌄" android:textSize="16sp" android:textColor="@color/text_tertiary" />
        </LinearLayout>
        <TextView android:id="@+id/tvIssueHint" {SUB} android:layout_marginTop="6dp" android:text="Rách, phai màu, co rút sau giặt" />
      </LinearLayout>
      <LinearLayout {CARD} android:layout_marginTop="12dp">
        <TextView {H} android:text="Mô tả chi tiết" />
        <EditText android:id="@+id/etDesc" {EDIT} android:layout_marginTop="10dp" android:minHeight="110dp" android:maxLength="500" android:hint="VD: Áo sơ mi trắng bị rách ở cổ tay sau khi nhận lại." />
        <TextView android:id="@+id/tvDescCount" android:layout_width="match_parent" android:layout_height="wrap_content" android:layout_marginTop="6dp" android:gravity="end" android:fontFamily="@font/inter_medium" android:textSize="11sp" android:text="0/500" android:textColor="@color/text_tertiary" />
        <TextView android:id="@+id/btnAddPhoto" {GHOST} android:layout_marginTop="6dp" android:text="＋  Thêm ảnh minh chứng (0/5)" />
      </LinearLayout>
      <LinearLayout {CARD} android:layout_marginTop="12dp">
        <TextView {LABEL} android:text="THÔNG TIN LIÊN HỆ" />
{row("Số điện thoại", "tvPhone", "—")}{row("Trạng thái", "tvStatus", "Chưa gửi")}      </LinearLayout>
'''
kh10 += note("Gửi trong 24 giờ từ lúc nhận đồ. Admin đối chiếu ảnh lấy đồ, nhận đồ rồi phản hồi bạn.")
kh10 += note("Vui lòng giữ nguyên hiện trạng đồ trong thời gian xác minh.", bg="bg_amber_soft_r15", icon="ic_warning_triangle_amber", color="#FF8A5A00", tint=False, top=10)
kh10 += MID
kh10 += f'''    <TextView android:id="@+id/btnSubmit" {PRIMARY} android:text="Gửi yêu cầu hỗ trợ" />
    <TextView android:id="@+id/tvPolicy" {LINK} android:text="Xem chính sách xử lý khiếu nại" />
'''
kh10 += TAIL


# ---------------- KH25 · Theo dõi khiếu nại ----------------
def step(n, title, sub):
    return f'''        <LinearLayout android:layout_width="match_parent" android:layout_height="wrap_content" android:layout_marginTop="{0 if n == 1 else 14}dp" android:orientation="horizontal">
          <TextView android:id="@+id/stepDot{n}" android:layout_width="26dp" android:layout_height="26dp" android:gravity="center" android:fontFamily="@font/inter_semibold" android:textSize="12sp" android:includeFontPadding="false" android:text="{n}" android:textColor="@color/text_tertiary" android:background="@drawable/bg_segmented_unselected" />
          <LinearLayout android:layout_width="0dp" android:layout_height="wrap_content" android:layout_weight="1" android:layout_marginStart="12dp" android:orientation="vertical">
            <TextView android:id="@+id/stepTitle{n}" android:layout_width="match_parent" android:layout_height="wrap_content" android:fontFamily="@font/inter_semibold" android:textSize="14sp" android:includeFontPadding="false" android:text="{title}" android:textColor="@color/text_primary" />
            <TextView android:id="@+id/stepSub{n}" android:layout_width="match_parent" android:layout_height="wrap_content" android:layout_marginTop="4dp" android:fontFamily="@font/inter_medium" android:textSize="12sp" android:lineSpacingExtra="2dp" android:text="{sub}" android:textColor="@color/text_tertiary" />
          </LinearLayout>
        </LinearLayout>
'''


kh25 = HEAD.format(comment="KH25 · Theo dõi khiếu nại — timeline theo trạng thái thật, phản hồi Admin, gửi bổ sung.", ctx="Kh25Activity", title="Theo dõi khiếu nại")
kh25 += f'''      <LinearLayout android:id="@+id/emptyCard" {CARD} android:gravity="center" android:visibility="gone">
        <TextView android:layout_width="wrap_content" android:layout_height="wrap_content" android:fontFamily="@font/inter_semibold" android:textSize="15sp" android:text="Bạn chưa có khiếu nại nào" android:textColor="@color/text_primary" />
        <TextView android:layout_width="wrap_content" android:layout_height="wrap_content" android:layout_marginTop="4dp" android:gravity="center" android:fontFamily="@font/inter_medium" android:textSize="12.5sp" android:text="Khi gặp vấn đề với đơn giặt, gửi khiếu nại để Admin hỗ trợ." android:textColor="@color/text_tertiary" />
        <TextView android:id="@+id/btnNewComplaint" {GHOST} android:layout_marginTop="12dp" android:text="Gửi khiếu nại mới" />
      </LinearLayout>
      <LinearLayout android:id="@+id/ticketBlock" android:layout_width="match_parent" android:layout_height="wrap_content" android:orientation="vertical">
        <LinearLayout {CARD}>
          <LinearLayout android:layout_width="match_parent" android:layout_height="wrap_content" android:orientation="horizontal" android:gravity="center_vertical">
            <TextView android:id="@+id/tvTicketCode" android:layout_width="0dp" android:layout_height="wrap_content" android:layout_weight="1" android:fontFamily="@font/inter_semibold" android:textSize="12sp" android:includeFontPadding="false" android:text="KN-0000" android:textColor="@color/brand_800" />
            <TextView android:id="@+id/tvStatusBadge" android:layout_width="wrap_content" android:layout_height="26dp" android:gravity="center" android:paddingStart="10dp" android:paddingEnd="10dp" android:fontFamily="@font/inter_semibold" android:textSize="11sp" android:includeFontPadding="false" android:text="MỚI" android:textColor="#FF8A5A00" android:background="@drawable/bg_amber_soft_r15" />
          </LinearLayout>
          <TextView android:id="@+id/tvTicketTitle" {H.replace('15sp', '16sp')} android:layout_marginTop="10dp" android:text="Đồ bị hư hại" />
          <TextView android:id="@+id/tvTicketMeta" {SUB} android:layout_marginTop="6dp" android:text="" />
        </LinearLayout>
        <LinearLayout {CARD} android:layout_marginTop="12dp">
          <TextView {LABEL} android:text="TIẾN TRÌNH XỬ LÝ" android:layout_marginBottom="12dp" />
{step(1, "Đã tiếp nhận yêu cầu", "")}{step(2, "Đang đối chiếu minh chứng", "Kiểm tra ảnh lấy đồ, ảnh nhập tiệm, QC và lịch sử bàn giao.")}{step(3, "Kết luận và phương án xử lý", "Kết quả sẽ hiển thị tại đây.")}        </LinearLayout>
        <LinearLayout android:id="@+id/replyCard" {CARD} android:layout_marginTop="12dp" android:visibility="gone">
          <TextView {LABEL} android:text="PHẢN HỒI TỪ ADMIN" />
          <TextView android:id="@+id/tvReply" android:layout_width="match_parent" android:layout_height="wrap_content" android:layout_marginTop="8dp" android:fontFamily="@font/inter_medium" android:textSize="14sp" android:lineSpacingExtra="3dp" android:text="" android:textColor="@color/text_primary" />
          <TextView android:id="@+id/tvReplyTime" {SUB} android:layout_marginTop="6dp" android:text="" />
        </LinearLayout>
        <LinearLayout {CARD} android:layout_marginTop="12dp">
          <TextView {H} android:text="Bổ sung thông tin" />
          <EditText android:id="@+id/etMore" {EDIT} android:layout_marginTop="10dp" android:minHeight="88dp" android:maxLength="400" android:hint="Mô tả thêm tình trạng hoặc thông tin cần kiểm." />
          <LinearLayout android:layout_width="match_parent" android:layout_height="wrap_content" android:layout_marginTop="10dp" android:orientation="horizontal">
            <TextView android:id="@+id/btnAddDoc" android:layout_width="0dp" android:layout_height="44dp" android:layout_weight="1" android:gravity="center" android:fontFamily="@font/inter_semibold" android:textSize="13sp" android:includeFontPadding="false" android:text="＋ Ảnh (0)" android:textColor="@color/brand_800" android:background="@drawable/bg_chip" android:clickable="true" android:focusable="true" />
            <TextView android:id="@+id/btnSendMore" android:layout_width="0dp" android:layout_height="44dp" android:layout_weight="1" android:layout_marginStart="8dp" android:gravity="center" android:fontFamily="@font/inter_semibold" android:textSize="13sp" android:includeFontPadding="false" android:text="Gửi bổ sung" android:textColor="@color/surface_card" android:background="@drawable/bg_teal_dark_r15" android:clickable="true" android:focusable="true" />
          </LinearLayout>
        </LinearLayout>
'''
kh25 += note("Giữ nguyên hiện trạng đồ cho đến khi có kết luận.").replace("      <", "        <", 1).replace("      </LinearLayout>\n", "        </LinearLayout>\n")
kh25 += '''      </LinearLayout>
'''
kh25 += MID
kh25 += f'''    <TextView android:id="@+id/btnContact" {PRIMARY} android:text="Nhắn bộ phận hỗ trợ" />
    <TextView android:id="@+id/btnNewComplaint2" {LINK} android:text="Gửi khiếu nại khác" />
'''
kh25 += TAIL

for name, xml in (("activity_customer_submit_complaint.xml", kh10), ("activity_customer_complaint_tracking.xml", kh25)):
    with open(os.path.join(OUT_DIR, name), "w", encoding="utf-8") as f:
        f.write(xml)
    print("wrote", name)
