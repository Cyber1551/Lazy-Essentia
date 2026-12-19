package com.cyber.lazyessentia.jar;

import java.util.List;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.World;

import thaumcraft.common.entities.golems.EntityGolemBase;
import thaumcraft.common.entities.golems.GolemHelper;

/**
 * Lets essentia golems fill the upper jars of a tall run. Thaumcraft's unload task only fires within 2 blocks of the
 * jar's centre, so a golem on the ground can't reach the third jar and up. The target jar still comes from
 * {@link GolemHelper#findJarWithRoom}, so markers, home range and priorities stay stock. Server side only.
 */
public final class GolemUnloadHelper {

    /** Runs shorter than this are always within stock reach. */
    private static final int MIN_JARS = 3;
    /** Thaumcraft's essentia core. */
    private static final int ESSENTIA_CORE = 6;
    /** Thaumcraft's unload reach: distance squared to a jar's centre. */
    private static final double REACH_SQ = 4.0D;
    /** How far around the run golems are looked for. */
    private static final double GROW_H = 2.0D;
    private static final double GROW_V = 2.0D;

    private static final float SOUND_VOLUME = 0.2F;
    private static final float SOUND_PITCH_SPREAD = 0.3F;

    private GolemUnloadHelper() {}

    public static void unloadNearby(World world, IStackJar bottomJar, StackRun run) {
        if (run.jars().size() < MIN_JARS) {
            return;
        }
        if (!(run.bottom() instanceof TileEntity bottom) || !(run.top() instanceof TileEntity top)) {
            return;
        }

        var column = AxisAlignedBB.getBoundingBox(bottom.xCoord, bottom.yCoord, bottom.zCoord, bottom.xCoord + 1,
            top.yCoord + 1, bottom.zCoord + 1);
        List<?> golems = world.getEntitiesWithinAABB(EntityGolemBase.class, column.expand(GROW_H, GROW_V, GROW_H));

        for (var golem : golems) {
            // An earlier delivery may have changed the run.
            var current = StackRun.of(bottomJar);
            if (!current.isBottom(bottomJar)) {
                return;
            }
            tryUnload(world, (EntityGolemBase) golem, current);
        }
    }

    private static void tryUnload(World world, EntityGolemBase golem, StackRun run) {
        if (!isReadyToUnload(golem) || !run.accepts(golem.essentia) || (run.space() <= 0 && !run.hasVoidCap())) {
            return;
        }

        var wanted = GolemHelper.findJarWithRoom(golem);
        if (wanted == null || !isJarOf(run, wanted)) {
            return;
        }
        if (distSqToCentre(golem, wanted.posX, wanted.posY, wanted.posZ) <= REACH_SQ) {
            // Within stock reach: Thaumcraft's own task handles it.
            return;
        }
        if (!withinReachOfRun(golem, run)) {
            return;
        }

        var before = golem.essentiaAmount;
        var leftover = run.add(golem.essentia, before);
        if (leftover == before) {
            return;
        }

        golem.essentiaAmount = Math.max(0, leftover);
        if (leftover <= 0) {
            golem.essentia = null;
        }
        golem.updateCarried();

        var pitch = 1.0F + (world.rand.nextFloat() - world.rand.nextFloat()) * SOUND_PITCH_SPREAD;
        world.playSoundAtEntity(golem, BlockStackJar.SLOSH_SOUND, SOUND_VOLUME, pitch);
    }

    /** An essentia golem carrying essentia and standing still, as Thaumcraft's unload task requires. */
    private static boolean isReadyToUnload(EntityGolemBase golem) {
        return golem.isEntityAlive() && golem.getCore() == ESSENTIA_CORE && golem.essentia != null
            && golem.essentiaAmount > 0 && golem.getNavigator().noPath();
    }

    private static boolean isJarOf(StackRun run, ChunkCoordinates c) {
        for (var jar : run.jars()) {
            if (jar instanceof TileEntity te && te.xCoord == c.posX && te.yCoord == c.posY && te.zCoord == c.posZ) {
                return true;
            }
        }
        return false;
    }

    private static boolean withinReachOfRun(EntityGolemBase golem, StackRun run) {
        for (var jar : run.jars()) {
            if (jar instanceof TileEntity te && distSqToCentre(golem, te.xCoord, te.yCoord, te.zCoord) <= REACH_SQ) {
                return true;
            }
        }
        return false;
    }

    private static double distSqToCentre(EntityGolemBase golem, int x, int y, int z) {
        return golem.getDistanceSq(x + 0.5D, y + 0.5D, z + 0.5D);
    }
}
