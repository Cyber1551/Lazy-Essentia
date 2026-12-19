package com.cyber.lazyessentia.target;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.cyber.lazyessentia.Config;
import com.cyber.lazyessentia.jar.IStackJar;

import thaumcraft.api.aspects.Aspect;
import thaumcraft.common.tiles.TileEssentiaReservoir;
import thaumcraft.common.tiles.TileJarFillable;

/**
 * Containers in range of an endpoint, and the choice of the best one for an aspect. The list is rebuilt from loaded
 * chunks at most once a second, when a pick needs it.
 */
public final class TargetScanner {

    private static final int RESCAN_INTERVAL = 20;
    private static final int CHUNK_SHIFT = 4;
    private static final double BLOCK_CENTRE = 0.5D;
    private static final long NEVER = Long.MIN_VALUE;

    private final TileEntity owner;
    private final List<EssentiaTarget> candidates = new ArrayList<>();
    private long lastScan = NEVER;

    public TargetScanner(TileEntity owner) {
        this.owner = owner;
    }

    /** Makes the next pick rebuild the list, e.g. just before the owner is removed. */
    public void invalidate() {
        lastScan = NEVER;
    }

    /** Lowest tier wins; within a tier the nearest wins, with void containers pushed back by range squared. */
    public EssentiaTarget pick(Aspect aspect, int range) {
        rescanIfStale(range);

        double voidPenalty = (double) range * range;
        var maxTier = Config.emitterFillUnlabelled ? TargetTiers.LAST : TargetTiers.LAST_LABELLED;
        EssentiaTarget best = null;
        var bestTier = Integer.MAX_VALUE;
        var bestDistance = Double.MAX_VALUE;

        for (int i = candidates.size() - 1; i >= 0; i--) {
            var target = candidates.get(i);
            if (!isStillThere(target.tile())) {
                candidates.remove(i);
                continue;
            }

            var tier = target.tier(aspect);
            if (tier == TargetTiers.NONE || tier > maxTier || tier > bestTier || target.freeSpace(aspect) <= 0) {
                continue;
            }

            var distance = distanceTo(target.tile());
            if (target.isVoid()) {
                distance += voidPenalty;
            }
            if (tier < bestTier || distance < bestDistance) {
                best = target;
                bestTier = tier;
                bestDistance = distance;
            }
        }
        return best;
    }

    private double distanceTo(TileEntity te) {
        return te.getDistanceFrom(owner.xCoord + BLOCK_CENTRE, owner.yCoord + BLOCK_CENTRE,
            owner.zCoord + BLOCK_CENTRE);
    }

    private boolean isStillThere(TileEntity te) {
        var world = owner.getWorldObj();
        if (te.isInvalid() || te.getWorldObj() != world) {
            return false;
        }
        if (!world.getChunkProvider().chunkExists(te.xCoord >> CHUNK_SHIFT, te.zCoord >> CHUNK_SHIFT)) {
            return false;
        }
        return world.getTileEntity(te.xCoord, te.yCoord, te.zCoord) == te;
    }

    private void rescanIfStale(int range) {
        var world = owner.getWorldObj();
        if (world == null) {
            return;
        }

        var now = world.getTotalWorldTime();
        var fresh = lastScan != NEVER && now >= lastScan && now - lastScan < RESCAN_INTERVAL;
        if (fresh) {
            return;
        }

        rescan(world, range);
        lastScan = now;
    }

    /** Rebuilds the list from loaded chunks only; never loads a chunk. */
    private void rescan(World world, int range) {
        candidates.clear();

        var provider = world.getChunkProvider();
        var minChunkX = (owner.xCoord - range) >> CHUNK_SHIFT;
        var maxChunkX = (owner.xCoord + range) >> CHUNK_SHIFT;
        var minChunkZ = (owner.zCoord - range) >> CHUNK_SHIFT;
        var maxChunkZ = (owner.zCoord + range) >> CHUNK_SHIFT;

        for (int chunkX = minChunkX; chunkX <= maxChunkX; chunkX++) {
            for (int chunkZ = minChunkZ; chunkZ <= maxChunkZ; chunkZ++) {
                if (provider.chunkExists(chunkX, chunkZ)) {
                    addTargetsIn(world, chunkX, chunkZ, range);
                }
            }
        }
    }

    private void addTargetsIn(World world, int chunkX, int chunkZ, int range) {
        var chunk = world.getChunkFromChunkCoords(chunkX, chunkZ);
        List<TileEntity> tiles = new ArrayList<>(chunk.chunkTileEntityMap.values());

        for (var te : tiles) {
            if (te == null || te.isInvalid() || !isInRange(te, range)) {
                continue;
            }

            var target = adapt(te);
            if (target != null) {
                candidates.add(target);
            }
        }
    }

    private boolean isInRange(TileEntity te, int range) {
        return Math.abs(te.xCoord - owner.xCoord) <= range && Math.abs(te.yCoord - owner.yCoord) <= range
            && Math.abs(te.zCoord - owner.zCoord) <= range;
    }

    private static EssentiaTarget adapt(TileEntity te) {
        if (te instanceof IStackJar && te instanceof TileJarFillable jar) {
            return new StackJarTarget(jar);
        }
        if (te instanceof TileJarFillable jar) {
            return new JarTarget(jar);
        }
        if (te instanceof TileEssentiaReservoir reservoir) {
            return new ReservoirTarget(reservoir);
        }
        return null;
    }
}
