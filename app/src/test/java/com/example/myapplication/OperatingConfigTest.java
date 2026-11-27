package com.example.myapplication;

import com.example.myapplication.core.session.OperatingConfig;
import org.junit.Test;
import static org.junit.Assert.*;

public class OperatingConfigTest {
    @Test public void deliveryFeeRoundsOnlyExcessDistanceUp() {
        OperatingConfig c = new OperatingConfig();
        assertEquals(15000, c.fee(0));
        assertEquals(15000, c.fee(3));
        assertEquals(19000, c.fee(3.01));
        assertEquals(23000, c.fee(4.1));
        c.baseFee = 20000; c.baseKm = 2; c.extraKmFee = 5000;
        assertEquals(30000, c.fee(3.5));
    }
    @Test public void zonesIgnoreCaseAndVietnameseAccents() {
        OperatingConfig c = new OperatingConfig();
        assertTrue(c.serves("Tân Bình"));
        c.areas = "Bình Thạnh, Thủ Đức";
        assertTrue(c.serves("12 Nguyễn Gia Trí, binh thanh, TP.HCM"));
        assertTrue(c.serves("THU DUC"));
        assertFalse(c.serves("Tân Bình"));
        assertFalse(c.serves(""));
    }
    @Test public void customSlotsAreParsedAndRendered() {
        OperatingConfig c = new OperatingConfig();
        c.slots = "07-09, 09-11, 13-15, 17-19";
        c.validate();
        assertEquals(7, c.parseSlots()[0][0]);
        assertEquals("17:00–19:00", c.slotLabel(3));
    }
    @Test(expected = IllegalArgumentException.class) public void rejectOverlap() {
        OperatingConfig c = new OperatingConfig(); c.slots = "08-11,10-12,14-16,18-20"; c.validate();
    }
    @Test(expected = IllegalArgumentException.class) public void rejectNegativeFee() {
        OperatingConfig c = new OperatingConfig(); c.baseFee = -1; c.validate();
    }
    @Test(expected = IllegalArgumentException.class) public void rejectInvalidShare() {
        OperatingConfig c = new OperatingConfig(); c.shipperPercent = 101; c.validate();
    }
    @Test(expected = IllegalArgumentException.class) public void unknownDistanceIsNotFree() {
        new OperatingConfig().fee(Double.NaN);
    }
}
