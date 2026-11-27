package com.example.myapplication;

import com.example.myapplication.core.database.SupportTicket;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class SupportTicketTest {

    @Test
    public void roleLabelsMatchEveryAppPlan() {
        assertEquals("Khách hàng", SupportTicket.roleLabelOf("CUSTOMER"));
        assertEquals("Shipper", SupportTicket.roleLabelOf("SHIPPER"));
        assertEquals("Chủ tiệm", SupportTicket.roleLabelOf("SHOP"));
        assertEquals("Nhân viên", SupportTicket.roleLabelOf("STAFF"));
        assertEquals("Tài khoản / Khách", SupportTicket.roleLabelOf("AUTH"));
        assertEquals("Admin", SupportTicket.roleLabelOf("ADMIN"));
    }

    @Test
    public void statusLabelsMatchTicketWorkflow() {
        assertEquals("MỚI", SupportTicket.statusLabelOf(SupportTicket.STATUS_NEW));
        assertEquals("ĐANG XỬ LÝ", SupportTicket.statusLabelOf(SupportTicket.STATUS_IN_PROGRESS));
        assertEquals("ĐÃ ĐÓNG", SupportTicket.statusLabelOf(SupportTicket.STATUS_RESOLVED));
    }
}
