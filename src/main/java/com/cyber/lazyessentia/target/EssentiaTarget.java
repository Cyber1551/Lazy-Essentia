package com.cyber.lazyessentia.target;

import net.minecraft.tileentity.TileEntity;

import thaumcraft.api.aspects.Aspect;

/**
 * A container the emitter can fill. Priority tiers follow Thaumcraft's alchemy golems:
 * <ol>
 * <li>labelled, partly filled with the aspect</li>
 * <li>labelled, empty, label accepts the aspect</li>
 * <li>labelled void, full of the aspect</li>
 * <li>unlabelled, partly filled with the aspect</li>
 * <li>unlabelled, empty, not void</li>
 * <li>unlabelled void holding the aspect</li>
 * <li>unlabelled, empty void</li>
 * </ol>
 */
public interface EssentiaTarget {

    TileEntity tile();

    /** Priority tier 1 to 7 for this aspect, or {@link TargetTiers#NONE} when the container can't take it now. */
    int tier(Aspect aspect);

    /** How much of the aspect fits now. A void container that would swallow it reports {@link Integer#MAX_VALUE}. */
    int freeSpace(Aspect aspect);

    /** Void containers lose to nearer non-void ones within a tier. */
    boolean isVoid();

    /** Returns the leftover. */
    int insert(Aspect aspect, int amount);
}
