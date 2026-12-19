package com.cyber.lazyessentia.endpoint;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.function.BooleanSupplier;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.cyber.lazyessentia.Config;
import com.cyber.lazyessentia.LazyEssentia;

import cpw.mods.fml.common.network.NetworkRegistry;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.common.lib.network.PacketHandler;
import thaumcraft.common.lib.network.fx.PacketFXEssentiaSource;
import thaumcraft.common.tiles.TileEssentiaReservoir;
import thaumcraft.common.tiles.TileJarFillable;
import thaumcraft.common.tiles.TileMirrorEssentia;
import thaumcraft.common.tiles.TileTube;

/** Base tile of the emitter and receiver: tier, stem direction, support check and the transfer trail. */
public abstract class TileEssentiaEndpoint extends TileEntity {

    private static final int SUPPORT_CHECK_INTERVAL = 20;
    private static final int TRAIL_RADIUS = 32;
    private static final String TAG_FACING = "facing";

    private static final Set<String> REPORTED = Collections.synchronizedSet(new HashSet<>());

    protected int ticks;
    protected ForgeDirection facing = ForgeDirection.DOWN;

    public int getTier() {
        return BlockEssentiaEndpoint.tierOf(getBlockMetadata());
    }

    public int getRange() {
        return Config.rangeForTier(getTier());
    }

    public ForgeDirection getFacing() {
        return facing;
    }

    /** Syncs to clients; invalid directions are ignored. */
    public void setFacing(ForgeDirection direction) {
        if (direction == null || direction == ForgeDirection.UNKNOWN || direction == facing) {
            return;
        }

        facing = direction;
        markDirty();
        if (worldObj != null) {
            worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
        }
    }

    /** Whether the stem is drawn and part of the boxes. */
    public boolean showsStem() {
        return true;
    }

    /** The tile the stem points at, or null. */
    protected TileEntity facingTile() {
        return worldObj.getTileEntity(xCoord + facing.offsetX, yCoord + facing.offsetY, zCoord + facing.offsetZ);
    }

    /** A redstone signal on this block pauses it; the machine's own power is never consulted. */
    protected boolean isPowered() {
        return worldObj.isBlockIndirectlyGettingPowered(xCoord, yCoord, zCoord);
    }

    @Override
    public final void updateEntity() {
        if (worldObj == null || worldObj.isRemote) {
            return;
        }

        ticks++;
        boolean supportCheck = ticks % SUPPORT_CHECK_INTERVAL == 0;
        if (supportCheck && BlockEssentiaEndpoint.dropIfUnsupported(worldObj, xCoord, yCoord, zCoord)) {
            return;
        }

        serverTick();
    }

    /** Called every server tick while the block is supported. */
    protected abstract void serverTick();

    /** Server side, just before the block is removed, while the tile is still in the world. */
    public void onBroken() {}

    /** Shows Thaumcraft's essentia trail from a source position to a destination tile. */
    protected void sendTrail(TileEntity dest, int sourceX, int sourceY, int sourceZ, Aspect aspect) {
        var dx = (byte) (dest.xCoord - sourceX);
        var dy = (byte) (dest.yCoord - sourceY);
        var dz = (byte) (dest.zCoord - sourceZ);
        var packet = new PacketFXEssentiaSource(dest.xCoord, dest.yCoord, dest.zCoord, dx, dy, dz, aspect.getColor());
        var around = new NetworkRegistry.TargetPoint(worldObj.provider.dimensionId, dest.xCoord, dest.yCoord,
            dest.zCoord, TRAIL_RADIUS);

        PacketHandler.INSTANCE.sendToAllAround(packet, around);
    }

    /** The tile a stem in this direction would point at, or null when there is none or the direction is invalid. */
    protected static TileEntity tileFacing(World world, int x, int y, int z, ForgeDirection direction) {
        if (world == null || direction == null || direction == ForgeDirection.UNKNOWN) {
            return null;
        }
        return world.getTileEntity(x + direction.offsetX, y + direction.offsetY, z + direction.offsetZ);
    }

    /**
     * Tubes, storage, mirrors, our own blocks and anything on the deny list are never machines. Every jar subclass
     * counts as storage, including machines built on it (Gadomancy's Block Protector), since the receiver would drain
     * them straight back out.
     */
    protected static boolean isDenied(TileEntity te, String[] denyList) {
        return te instanceof TileTube || te instanceof TileJarFillable || te instanceof TileEssentiaReservoir
            || te instanceof TileMirrorEssentia || te instanceof TileEssentiaEndpoint
            || EndpointRules.isListed(te.getClass(), denyList);
    }

    /** Asks another mod's machine a yes/no question; an exception counts as no and is logged once per class. */
    protected static boolean askMachine(TileEntity machine, BooleanSupplier question) {
        try {
            return question.getAsBoolean();
        } catch (RuntimeException e) {
            reportMachineError(machine, e);
            return false;
        }
    }

    /** Logs an error thrown by another mod's machine once per class, so a broken machine can't crash the server. */
    protected static void reportMachineError(TileEntity machine, RuntimeException e) {
        var name = machine == null ? "null" : machine.getClass().getName();
        if (REPORTED.add(name)) {
            LazyEssentia.LOG.warn("Ignoring an error from essentia machine {} (logged once per class)", name, e);
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound nbt) {
        super.writeToNBT(nbt);
        nbt.setByte(TAG_FACING, (byte) facing.ordinal());
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        super.readFromNBT(nbt);
        facing = readFacing(nbt);
    }

    private static ForgeDirection readFacing(NBTTagCompound nbt) {
        if (nbt == null || !nbt.hasKey(TAG_FACING)) {
            return ForgeDirection.DOWN;
        }

        var direction = ForgeDirection.getOrientation(nbt.getByte(TAG_FACING));
        return direction == ForgeDirection.UNKNOWN ? ForgeDirection.DOWN : direction;
    }

    @Override
    public Packet getDescriptionPacket() {
        var tag = new NBTTagCompound();
        tag.setByte(TAG_FACING, (byte) facing.ordinal());
        writeDescription(tag);
        return new S35PacketUpdateTileEntity(xCoord, yCoord, zCoord, 0, tag);
    }

    @Override
    public void onDataPacket(NetworkManager net, S35PacketUpdateTileEntity pkt) {
        var tag = pkt.func_148857_g();
        facing = readFacing(tag);
        if (tag != null) {
            readDescription(tag);
        }

        if (worldObj != null) {
            worldObj.markBlockRangeForRenderUpdate(xCoord, yCoord, zCoord, xCoord, yCoord, zCoord);
        }
    }

    /** Extra state synced to the client beside the facing. */
    protected void writeDescription(NBTTagCompound tag) {}

    /** Reads what {@link #writeDescription} wrote. */
    protected void readDescription(NBTTagCompound tag) {}
}
