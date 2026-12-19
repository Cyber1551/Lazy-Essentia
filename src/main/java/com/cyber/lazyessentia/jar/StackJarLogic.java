package com.cyber.lazyessentia.jar;

import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import thaumcraft.api.ThaumcraftApiHelper;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.aspects.IEssentiaTransport;
import thaumcraft.common.tiles.TileJarFillable;

/** Shared behaviour of the two stack jar tiles, which can't share a base class: their Thaumcraft parents differ. */
public final class StackJarLogic {

    private static final int PULL_INTERVAL = 5;
    /** Also the interval of the golem unload check. */
    private static final int SETTLE_INTERVAL = 10;

    private StackJarLogic() {}

    public static Aspect contentAspect(TileJarFillable jar) {
        return jar.amount > 0 ? jar.aspect : null;
    }

    public static void setContents(TileJarFillable jar, Aspect aspect, int amount) {
        var newAmount = aspect == null ? 0 : Math.max(0, amount);
        var newAspect = newAmount > 0 ? aspect : null;
        if (jar.aspect == newAspect && jar.amount == newAmount) {
            return;
        }

        jar.aspect = newAspect;
        jar.amount = newAmount;
        var world = jar.getWorldObj();
        if (world != null) {
            jar.markDirty();
            world.markBlockForUpdate(jar.xCoord, jar.yCoord, jar.zCoord);
        }
    }

    /** The stack jar {@code dy} blocks above (or below, when negative), or null. */
    public static IStackJar neighbour(TileJarFillable jar, int dy) {
        var world = jar.getWorldObj();
        if (world == null) {
            return null;
        }

        var y = jar.yCoord + dy;
        if (y < 0 || y >= world.getHeight()) {
            return null;
        }

        var te = world.getTileEntity(jar.xCoord, y, jar.zCoord);
        if (te instanceof IStackJar stackJar && !te.isInvalid()) {
            return stackJar;
        }
        return null;
    }

    public static int add(IStackJar jar, Aspect aspect, int amount) {
        return StackRun.of(jar).add(aspect, amount);
    }

    public static boolean take(IStackJar jar, Aspect aspect, int amount) {
        return StackRun.of(jar).take(aspect, amount);
    }

    public static int containerContains(IStackJar jar, Aspect aspect) {
        var run = StackRun.of(jar);
        return aspect != null && aspect == run.contentAspect() ? run.total() : 0;
    }

    public static boolean doesContainerContainAmount(IStackJar jar, Aspect aspect, int amount) {
        var run = StackRun.of(jar);
        return aspect != null && aspect == run.contentAspect() && run.total() >= amount;
    }

    public static boolean doesContainerContain(IStackJar jar, AspectList aspects) {
        var content = StackRun.of(jar).contentAspect();
        if (aspects == null || content == null) {
            return false;
        }

        for (var aspect : aspects.getAspects()) {
            if (aspect == content) {
                return true;
            }
        }
        return false;
    }

    public static boolean doesContainerAccept(IStackJar jar, Aspect aspect) {
        return StackRun.of(jar).accepts(aspect);
    }

    /**
     * The whole run's total on the client, so goggles show the stack as one jar; the jar's own contents on the server,
     * so drops, golems and other mods see stock behaviour.
     */
    public static AspectList aspects(TileJarFillable tile, IStackJar jar) {
        var aspects = new AspectList();
        var world = tile.getWorldObj();

        if (world != null && world.isRemote) {
            var run = StackRun.of(jar);
            var content = run.contentAspect();
            if (content != null && run.total() > 0) {
                aspects.add(content, run.total());
            }
        } else if (tile.aspect != null && tile.amount > 0) {
            aspects.add(tile.aspect, tile.amount);
        }
        return aspects;
    }

    /** Server side; {@code ticks} is the tile's own counter, already incremented. */
    public static void tick(TileJarFillable tile, IStackJar jar, int ticks) {
        var world = tile.getWorldObj();
        if (world == null || world.isRemote) {
            return;
        }

        if (ticks % PULL_INTERVAL == 0) {
            pullFromAbove(tile, jar);
        }
        if (ticks % SETTLE_INTERVAL == 0) {
            settleFromBottom(world, jar);
        }
    }

    /** Only the bottom jar of a run does this, so each run is settled once. */
    private static void settleFromBottom(World world, IStackJar jar) {
        var run = StackRun.of(jar);
        if (run.isBottom(jar)) {
            run.settle();
            GolemUnloadHelper.unloadNearby(world, jar, run);
        }
    }

    /** Thaumcraft's own jar pull, using the run's values, with room checked before taking so nothing is lost. */
    private static void pullFromAbove(TileJarFillable tile, IStackJar jar) {
        var te = ThaumcraftApiHelper.getConnectableTile(tile.getWorldObj(), tile.xCoord, tile.yCoord, tile.zCoord,
            ForgeDirection.UP);
        if (!(te instanceof IEssentiaTransport source) || !source.canOutputTo(ForgeDirection.DOWN)) {
            return;
        }

        var run = StackRun.of(jar);
        var suction = run.suctionAmount();
        var wanted = aspectToPull(run, source, suction);
        if (wanted == null || source.getSuctionAmount(ForgeDirection.DOWN) >= suction || !run.canFit(wanted, 1)) {
            return;
        }

        var taken = source.takeEssentia(wanted, 1, ForgeDirection.DOWN);
        if (taken > 0) {
            run.add(wanted, taken);
        }
    }

    /** The run's label, else its contents, else whatever the source holds when the run outbids it. */
    private static Aspect aspectToPull(StackRun run, IEssentiaTransport source, int suction) {
        if (run.label() != null) {
            return run.label();
        }
        if (run.contentAspect() != null) {
            return run.contentAspect();
        }

        var outbids = source.getEssentiaAmount(ForgeDirection.DOWN) > 0
            && source.getSuctionAmount(ForgeDirection.DOWN) < suction && suction >= source.getMinimumSuction();
        return outbids ? source.getEssentiaType(ForgeDirection.DOWN) : null;
    }
}
