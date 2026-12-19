package com.cyber.lazyessentia.target;

import net.minecraft.tileentity.TileEntity;

import thaumcraft.api.aspects.Aspect;
import thaumcraft.common.tiles.TileJarFillable;
import thaumcraft.common.tiles.TileJarFillableVoid;

/**
 * Any Thaumcraft jar, including other mods' subclasses. Checks {@code doesContainerAccept} because stock jars ignore
 * their label in {@code addToContainer}; reads {@code maxAmount} rather than assuming 64.
 */
final class JarTarget implements EssentiaTarget {

    private final TileJarFillable jar;

    JarTarget(TileJarFillable jar) {
        this.jar = jar;
    }

    @Override
    public TileEntity tile() {
        return jar;
    }

    @Override
    public boolean isVoid() {
        return jar instanceof TileJarFillableVoid;
    }

    @Override
    public int tier(Aspect aspect) {
        if (aspect == null || !jar.doesContainerAccept(aspect)) {
            return TargetTiers.NONE;
        }

        var labelled = jar.aspectFilter != null;
        var holds = jar.amount > 0 && jar.aspect == aspect;
        var full = jar.amount >= jar.maxAmount;
        return TargetTiers.tier(labelled, isVoid(), holds, isEmpty(), full);
    }

    @Override
    public int freeSpace(Aspect aspect) {
        if (!isEmpty() && jar.aspect != aspect) {
            return 0;
        }
        if (isVoid()) {
            return Integer.MAX_VALUE;
        }
        return Math.max(0, jar.maxAmount - Math.max(0, jar.amount));
    }

    @Override
    public int insert(Aspect aspect, int amount) {
        return jar.addToContainer(aspect, amount);
    }

    private boolean isEmpty() {
        return jar.aspect == null || jar.amount <= 0;
    }
}
