package com.cyber.lazyessentia.target;

import net.minecraft.tileentity.TileEntity;

import com.cyber.lazyessentia.jar.IStackJar;
import com.cyber.lazyessentia.jar.StackRun;

import thaumcraft.api.aspects.Aspect;
import thaumcraft.common.tiles.TileJarFillable;

/** A stack jar, ranked by its whole run, so an unlabelled jar on a labelled run ranks as labelled. */
final class StackJarTarget implements EssentiaTarget {

    private final TileJarFillable tile;
    private final IStackJar jar;

    StackJarTarget(TileJarFillable tile) {
        this.tile = tile;
        this.jar = (IStackJar) tile;
    }

    @Override
    public TileEntity tile() {
        return tile;
    }

    @Override
    public boolean isVoid() {
        return StackRun.of(jar).hasVoidCap();
    }

    @Override
    public int tier(Aspect aspect) {
        var run = StackRun.of(jar);
        if (!run.accepts(aspect)) {
            return TargetTiers.NONE;
        }

        var labelled = run.label() != null;
        var holds = run.contentAspect() == aspect;
        var empty = run.total() <= 0;
        return TargetTiers.tier(labelled, run.hasVoidCap(), holds, empty, run.isFull());
    }

    @Override
    public int freeSpace(Aspect aspect) {
        var run = StackRun.of(jar);
        if (!run.accepts(aspect)) {
            return 0;
        }
        return run.hasVoidCap() ? Integer.MAX_VALUE : run.space();
    }

    @Override
    public int insert(Aspect aspect, int amount) {
        return tile.addToContainer(aspect, amount);
    }
}
