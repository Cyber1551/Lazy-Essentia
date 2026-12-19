package com.cyber.lazyessentia.receiver;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import com.cyber.lazyessentia.receiver.ReceiverBuffer.Action;

import thaumcraft.api.aspects.Aspect;

class ReceiverBufferTest {

    private static final Aspect HERBA = Aspect.PLANT;
    private static final Aspect IGNIS = Aspect.FIRE;

    @Test
    void emptyBufferStocksWhatTheMachineNames() {
        assertEquals(Action.STOCK, ReceiverBuffer.next(null, HERBA, 128, false));
    }

    @Test
    void machineNamingNothingGetsNothing() {
        assertEquals(Action.IDLE, ReceiverBuffer.next(null, null, 128, false));
        assertEquals(Action.IDLE, ReceiverBuffer.next(HERBA, null, 128, false));
    }

    @Test
    void zeroSuctionGetsNothing() {
        assertEquals(Action.IDLE, ReceiverBuffer.next(null, HERBA, 0, false));
        assertEquals(Action.IDLE, ReceiverBuffer.next(IGNIS, HERBA, 0, false));
    }

    @Test
    void fullBufferOfTheWantedAspectWaits() {
        assertEquals(Action.IDLE, ReceiverBuffer.next(HERBA, HERBA, 128, false));
    }

    @Test
    void mismatchReturnsTheBuffer() {
        assertEquals(Action.RETURN, ReceiverBuffer.next(IGNIS, HERBA, 128, false));
    }

    @Test
    void redstoneStopsStockingOnly() {
        assertEquals(Action.IDLE, ReceiverBuffer.next(null, HERBA, 128, true));
        assertEquals(Action.RETURN, ReceiverBuffer.next(IGNIS, HERBA, 128, true));
        assertEquals(Action.IDLE, ReceiverBuffer.next(HERBA, HERBA, 128, true));
    }

    @Test
    void recipeChangeCycle() {
        Aspect held = null;

        // Stock for the first recipe.
        assertEquals(Action.STOCK, ReceiverBuffer.next(held, HERBA, 64, false));
        held = HERBA;

        // The recipe changes before the machine took it: return, then stock the new aspect.
        assertEquals(Action.RETURN, ReceiverBuffer.next(held, IGNIS, 64, false));
        held = null;
        assertEquals(Action.STOCK, ReceiverBuffer.next(held, IGNIS, 64, false));
    }
}
