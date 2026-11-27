package com.example.myapplication;

import com.example.myapplication.core.database.OrderFlow;
import org.junit.Test;
import static org.junit.Assert.*;

public class OrderFlowTest {
    @Test public void happyPathRequiresEachStageAndItsActor() {
        String[] actors = {"SHOP","SHIPPER","SHIPPER","SHOP","SHOP","SHOP","SHIPPER","SHIPPER"};
        for (int i = 0; i < actors.length; i++)
            assertTrue(OrderFlow.canMove(OrderFlow.STEPS[i], OrderFlow.STEPS[i + 1], actors[i]));
    }
    @Test public void cannotSkipPickupOrWashing() {
        assertFalse(OrderFlow.canMove(OrderFlow.NEW, OrderFlow.PICKED_UP, "SHIPPER"));
        assertFalse(OrderFlow.canMove(OrderFlow.NEW, OrderFlow.AT_SHOP, "SHOP"));
        assertFalse(OrderFlow.canMove(OrderFlow.PICKED_UP, OrderFlow.READY, "SHOP"));
        assertFalse(OrderFlow.canMove(OrderFlow.NEW, OrderFlow.DONE, "ADMIN"));
    }
    @Test public void cannotReopenClosedOrderOrMoveBackward() {
        assertFalse(OrderFlow.canMove(OrderFlow.DONE, OrderFlow.NEW, "ADMIN"));
        assertFalse(OrderFlow.canMove(OrderFlow.REJECTED, OrderFlow.ACCEPTED, "SHOP"));
        assertFalse(OrderFlow.canMove(OrderFlow.WASHING, OrderFlow.AT_SHOP, "SHOP"));
    }
    @Test public void cancellationAndRoleRestrictions() {
        assertTrue(OrderFlow.canMove(OrderFlow.NEW, OrderFlow.CANCELLED, "CUSTOMER"));
        assertFalse(OrderFlow.canMove(OrderFlow.WASHING, OrderFlow.CANCELLED, "CUSTOMER"));
        assertFalse(OrderFlow.canMove(OrderFlow.AT_SHOP, OrderFlow.WASHING, "SHIPPER"));
        assertFalse(OrderFlow.canMove(OrderFlow.NEW, OrderFlow.ACCEPTED, "CUSTOMER"));
    }
}
