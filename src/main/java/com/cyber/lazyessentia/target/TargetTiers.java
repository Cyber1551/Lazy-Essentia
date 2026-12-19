package com.cyber.lazyessentia.target;

/** The priority order described on {@link EssentiaTarget}; a lower tier is filled first. */
final class TargetTiers {

    /** The container can't take the aspect now. */
    static final int NONE = 0;

    static final int LABELLED_HOLDING = 1;
    static final int LABELLED_EMPTY = 2;
    static final int LABELLED_VOID_FULL = 3;
    static final int UNLABELLED_HOLDING = 4;
    static final int UNLABELLED_EMPTY = 5;
    static final int UNLABELLED_VOID_HOLDING = 6;
    static final int UNLABELLED_VOID_EMPTY = 7;

    static final int LAST_LABELLED = LABELLED_VOID_FULL;
    static final int LAST = UNLABELLED_VOID_EMPTY;

    private TargetTiers() {}

    static int tier(boolean labelled, boolean isVoid, boolean holds, boolean empty, boolean full) {
        if (labelled) {
            return labelledTier(isVoid, holds, empty, full);
        }

        if (holds && !full) {
            return UNLABELLED_HOLDING;
        }
        if (empty && !isVoid) {
            return UNLABELLED_EMPTY;
        }
        if (isVoid && holds) {
            return UNLABELLED_VOID_HOLDING;
        }
        if (empty && isVoid) {
            return UNLABELLED_VOID_EMPTY;
        }
        return NONE;
    }

    private static int labelledTier(boolean isVoid, boolean holds, boolean empty, boolean full) {
        if (holds && !full) {
            return LABELLED_HOLDING;
        }
        if (empty) {
            return LABELLED_EMPTY;
        }
        if (isVoid && holds) {
            return LABELLED_VOID_FULL;
        }
        return NONE;
    }
}
