package com.cyber.lazyessentia.receiver;

/** The generic receiver's one-essentia buffer as a pure decision. Aspects compare by identity, as in Thaumcraft. */
public final class ReceiverBuffer {

    public enum Action {
        IDLE,
        /** Pull one of the wanted aspect into the empty buffer. */
        STOCK,
        /** The machine no longer names the held aspect: put it back into storage. */
        RETURN
    }

    private ReceiverBuffer() {}

    /** Redstone stops stocking only; a held aspect the machine no longer wants is still returned. */
    public static Action next(Object held, Object wanted, int suction, boolean powered) {
        if (wanted == null || suction <= 0) {
            return Action.IDLE;
        }
        if (held == null) {
            return powered ? Action.IDLE : Action.STOCK;
        }

        return held == wanted ? Action.IDLE : Action.RETURN;
    }
}
