package com.cyber.lazyessentia.endpoint;

/** Attachment decisions for the emitter and receiver, kept free of world access so they can be unit tested. */
public final class EndpointRules {

    public enum EmitterMode {
        /** On top of an alembic: works the whole alembic column below. */
        COLUMN,
        /** Any other block that outputs essentia on the touching face. */
        GENERIC,
        UNSUPPORTED
    }

    public enum ReceiverMode {
        /** In the Thaumatorium's top slot: fills the Thaumatorium directly. */
        THAUMATORIUM,
        /** Any other machine: the receiver holds one essentia that the machine pulls. */
        GENERIC,
        NONE
    }

    /**
     * Machines that accept any aspect and so never name one; a receiver never attaches to them. "Crystalizer" is
     * Thaumcraft's spelling.
     */
    static final String[] TAKES_ANY_ASPECT = { "thaumcraft.common.tiles.TileEssentiaCrystalizer",
        "thaumcraft.common.tiles.TileCentrifuge", "com.kentington.thaumichorizons.common.tiles.TileEssentiaDynamo" };

    /** Real consumers that report {@code canInputFrom == false} on every face, so connecting is enough. */
    private static final String[] INPUT_UNREPORTED = { "thaumic.tinkerer.common.block.tile.TileRepairer" };

    private EndpointRules() {}

    public static EmitterMode emitterMode(boolean alembic, boolean facingDown, boolean denied, boolean outputs) {
        if (alembic && facingDown) {
            return EmitterMode.COLUMN;
        }
        if (denied) {
            return EmitterMode.UNSUPPORTED;
        }

        return outputs ? EmitterMode.GENERIC : EmitterMode.UNSUPPORTED;
    }

    /** Decided from the kind of tile only, not from what the machine wants right now, so it is known on placement. */
    public static ReceiverMode receiverMode(boolean thaumatorium, boolean facingDown, boolean denied, boolean takesAny,
        boolean accepts) {
        if (thaumatorium && facingDown) {
            return ReceiverMode.THAUMATORIUM;
        }
        if (denied || takesAny) {
            return ReceiverMode.NONE;
        }

        return accepts ? ReceiverMode.GENERIC : ReceiverMode.NONE;
    }

    /** Whether a receiver in this mode feeds a machine, and so draws its stem. */
    public static boolean isAttached(ReceiverMode mode) {
        return mode != null && mode != ReceiverMode.NONE;
    }

    public static boolean takesAnyAspect(Class<?> cls) {
        return isListed(cls, TAKES_ANY_ASPECT);
    }

    public static boolean acceptsWithoutReporting(Class<?> cls) {
        return isListed(cls, INPUT_UNREPORTED);
    }

    /** Whether the class or a superclass is named in the list. Entries are trimmed. */
    public static boolean isListed(Class<?> cls, String[] names) {
        if (cls == null || names == null || names.length == 0) {
            return false;
        }

        for (Class<?> c = cls; c != null; c = c.getSuperclass()) {
            var name = c.getName();
            for (var entry : names) {
                if (entry != null && name.equals(entry.trim())) {
                    return true;
                }
            }
        }
        return false;
    }
}
