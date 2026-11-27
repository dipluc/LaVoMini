"""Thêm appendSupportTicketNote + getOrdersByUser vào AppDatabaseHelper (chèn trước dấu } cuối)."""
import sys

p = sys.argv[1]
s = open(p, encoding="utf-8").read()
if "appendSupportTicketNote" in s:
    print("already patched")
    sys.exit(0)

add = '''
    // ===================== BỔ SUNG KHIẾU NẠI =====================

    /**
     * Khách gửi thêm thông tin cho một yêu cầu: nối vào nội dung, đánh dấu đang xử lý
     * (nếu đã đóng thì mở lại) và báo cho Admin.
     */
    public boolean appendSupportTicketNote(int ticketId, String note, int attachCount) {
        SupportTicket t = getSupportTicketById(ticketId);
        if (t == null) return false;
        String clean = note == null ? "" : note.trim();
        if (clean.isEmpty() && attachCount <= 0) return false;
        String now = new SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(new Date());
        StringBuilder add = new StringBuilder();
        add.append("\\n\\n[Bổ sung ").append(now).append("] ");
        if (!clean.isEmpty()) add.append(clean);
        if (attachCount > 0) add.append(clean.isEmpty() ? "" : " ").append("(kèm ").append(attachCount).append(" ảnh/tài liệu)");

        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("content", (t.content == null ? "" : t.content) + add);
        if (SupportTicket.STATUS_RESOLVED.equals(t.status)) cv.put("status", SupportTicket.STATUS_IN_PROGRESS);
        cv.put("updated_at", now);
        int rows = db.update("support_tickets", cv, "id = ?", new String[]{String.valueOf(ticketId)});
        if (rows > 0) {
            int adminId = findFirstUserIdByRole(db, "ADMIN");
            if (adminId > 0) {
                insertNotification(db, adminId, "Khách bổ sung " + t.ticketCode,
                        clean.isEmpty() ? "Đính kèm thêm " + attachCount + " ảnh/tài liệu." : clean,
                        "SUPPORT", 0, "Vừa xong");
            }
        }
        return rows > 0;
    }

    /** Khiếu nại mới nhất của khách (bỏ qua tin nhắn hỗ trợ chung). */
    public SupportTicket getLatestComplaintByUser(int userId) {
        for (SupportTicket t : getSupportTicketsByUser(userId)) {
            if (t.category != null && t.category.toLowerCase(Locale.ROOT).contains("khiếu")) return t;
        }
        return null;
    }

    /** Tất cả đơn của một khách, mới nhất trước. */
    public List<Order> getOrdersByUser(int userId) {
        List<Order> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery("SELECT * FROM orders WHERE user_id = ? ORDER BY id DESC",
                new String[]{String.valueOf(userId)});
        while (c.moveToNext()) list.add(cursorToOrder(c));
        c.close();
        return list;
    }
}
'''
i = s.rstrip().rfind("}")
s = s[:i].rstrip() + "\n" + add
open(p, "w", encoding="utf-8").write(s)
print("patched")
