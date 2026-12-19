package com.cyber.lazyessentia.client;

import java.util.ConcurrentModificationException;
import java.util.HashMap;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.World;

import com.cyber.lazyessentia.endpoint.TileEssentiaEndpoint;
import com.cyber.lazyessentia.jar.IStackJar;
import com.cyber.lazyessentia.jar.StackRun;
import com.cyber.lazyessentia.receiver.TileEssentiaReceiver;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import thaumcraft.client.fx.ParticleEngine;
import thaumcraft.common.lib.events.EssentiaHandler;
import thaumcraft.common.tiles.TileAlembic;
import thaumcraft.common.tiles.TileJarFillable;

/**
 * Takes our transfers' trails out of Thaumcraft's list before it draws them and draws them with
 * {@link FXEssentiaStream} instead. Ours go to a receiver or come from an alembic or an endpoint, none of which stock
 * Thaumcraft uses as a trail source; every other trail stays stock.
 */
public class EssentiaStreamHandler {

    /** Matches Thaumcraft's trail duration after each transfer packet. */
    private static final int STREAM_TICKS = 15;
    private static final double JAR_AIM_Y = 0.4D;
    private static final double CENTRE_AIM_Y = 0.5D;
    private static final double BLOCK_CENTRE = 0.5D;

    private static final class Stream {

        final ChunkCoordinates dest;
        final ChunkCoordinates source;
        final int color;
        int ticks;

        Stream(ChunkCoordinates dest, ChunkCoordinates source, int color) {
            this.dest = dest;
            this.source = source;
            this.color = color;
        }
    }

    private final Map<String, Stream> streams = new HashMap<>();
    private World lastWorld;
    private int tickCount;

    /** Must run before Thaumcraft's client tick, which draws whatever is left in its list. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.START) {
            return;
        }

        var mc = Minecraft.getMinecraft();
        var world = mc.theWorld;
        if (world == null || world != lastWorld) {
            streams.clear();
            lastWorld = world;
        }
        if (world == null) {
            return;
        }

        capture(world);
        if (mc.isGamePaused()) {
            return;
        }

        tickCount++;
        spawn(world);
    }

    private void capture(World world) {
        String[] keys;
        try {
            keys = EssentiaHandler.sourceFX.keySet().toArray(new String[0]);
        } catch (ConcurrentModificationException e) {
            // The network thread writes this map; try again next tick.
            return;
        }

        for (var key : keys) {
            var fx = key != null ? EssentiaHandler.sourceFX.get(key) : null;
            if (fx == null || fx.start == null || fx.end == null || !isOurs(world, fx)) {
                continue;
            }

            EssentiaHandler.sourceFX.remove(key);
            streams.computeIfAbsent(key, k -> new Stream(fx.start, fx.end, fx.color)).ticks = STREAM_TICKS;
        }
    }

    /** {@code start} is the destination, {@code end} the source. */
    private static boolean isOurs(World world, EssentiaHandler.EssentiaSourceFX fx) {
        if (tileAt(world, fx.start) instanceof TileEssentiaReceiver) {
            return true;
        }

        var source = tileAt(world, fx.end);
        return source instanceof TileAlembic || source instanceof TileEssentiaEndpoint;
    }

    private void spawn(World world) {
        var it = streams.values().iterator();
        while (it.hasNext()) {
            var stream = it.next();
            if (stream.ticks <= 0) {
                it.remove();
                continue;
            }

            stream.ticks--;
            var from = aim(world, stream.source, false);
            var to = aim(world, stream.dest, true);
            var fx = new FXEssentiaStream(world, from[0], from[1], from[2], to[0], to[1], to[2], tickCount,
                stream.color);
            if (!fx.isDead) {
                ParticleEngine.instance.addEffect(world, fx);
            }
        }
    }

    /** A stack jar aims at the jar of its run that is actually filling or emptying. */
    private static double[] aim(World world, ChunkCoordinates c, boolean destination) {
        var te = tileAt(world, c);
        if (te instanceof IStackJar stackJar) {
            var run = StackRun.of(stackJar);
            var jar = destination ? run.fillingJar() : run.drainingJar();
            if (jar instanceof TileEntity tile) {
                return point(tile.xCoord, tile.yCoord, tile.zCoord, JAR_AIM_Y);
            }
            return point(c.posX, c.posY, c.posZ, JAR_AIM_Y);
        }

        var aimY = te instanceof TileJarFillable ? JAR_AIM_Y : CENTRE_AIM_Y;
        return point(c.posX, c.posY, c.posZ, aimY);
    }

    private static double[] point(int x, int y, int z, double aimY) {
        return new double[] { x + BLOCK_CENTRE, y + aimY, z + BLOCK_CENTRE };
    }

    private static TileEntity tileAt(World world, ChunkCoordinates c) {
        if (c.posY < 0 || c.posY >= world.getHeight()) {
            return null;
        }
        return world.getTileEntity(c.posX, c.posY, c.posZ);
    }
}
