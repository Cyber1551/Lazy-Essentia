package com.cyber.lazyessentia.target;

import net.minecraft.tileentity.TileEntity;

import thaumcraft.api.aspects.Aspect;
import thaumcraft.common.tiles.TileEssentiaReservoir;

/** Thaumcraft's Essentia Reservoir, ranked as an unlabelled container. */
final class ReservoirTarget implements EssentiaTarget {

    private final TileEssentiaReservoir reservoir;

    ReservoirTarget(TileEssentiaReservoir reservoir) {
        this.reservoir = reservoir;
    }

    @Override
    public TileEntity tile() {
        return reservoir;
    }

    @Override
    public boolean isVoid() {
        return false;
    }

    @Override
    public int tier(Aspect aspect) {
        if (aspect == null || freeSpace(aspect) <= 0 || !reservoir.doesContainerAccept(aspect)) {
            return TargetTiers.NONE;
        }

        var holds = reservoir.essentia.getAmount(aspect) > 0;
        return holds ? TargetTiers.UNLABELLED_HOLDING : TargetTiers.UNLABELLED_EMPTY;
    }

    @Override
    public int freeSpace(Aspect aspect) {
        return Math.max(0, reservoir.maxAmount - reservoir.essentia.visSize());
    }

    @Override
    public int insert(Aspect aspect, int amount) {
        return reservoir.addToContainer(aspect, amount);
    }
}
