package com.cyber.lazyessentia.endpoint;

/** Tier tints of the emitter and receiver, in the world and in the inventory. */
public final class Tints {

    /** Spread wide because the reused texture is dark. */
    private static final int[] EMITTER = { 0xFFF2C8, 0xFFC21A, 0xF07800, 0xA83200 };
    private static final int[] RECEIVER = { 0xD2B4F0, 0xAE82E2, 0x8C55D0, 0x6A2CB4 };

    private Tints() {}

    public static int emitter(int meta) {
        return EMITTER[BlockEssentiaEndpoint.tierOf(meta)];
    }

    public static int receiver(int meta) {
        return RECEIVER[BlockEssentiaEndpoint.tierOf(meta)];
    }
}
