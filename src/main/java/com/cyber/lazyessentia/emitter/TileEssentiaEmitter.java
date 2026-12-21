package com.cyber.lazyessentia.emitter;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.cyber.lazyessentia.Config;
import com.cyber.lazyessentia.endpoint.EndpointRules;
import com.cyber.lazyessentia.endpoint.TileEssentiaEndpoint;
import com.cyber.lazyessentia.target.EssentiaTarget;
import com.cyber.lazyessentia.target.TargetScanner;

import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.IAspectContainer;
import thaumcraft.api.aspects.IEssentiaTransport;
import thaumcraft.common.tiles.TileAlchemyFurnace;
import thaumcraft.common.tiles.TileAlembic;

/**
 * On an alembic stack it inserts first and then takes exactly what was accepted, so it holds nothing. From other
 * machines it takes one essentia at a time; anything a target refuses waits in a saved buffer and goes out first.
 */
public class TileEssentiaEmitter extends TileEssentiaEndpoint {

    private static final int MAX_ALEMBICS = 5;

    private static final String TAG_BUFFER_ASPECT = "bufferAspect";
    private static final String TAG_BUFFER_AMOUNT = "bufferAmount";

    private final TargetScanner scanner = new TargetScanner(this);

    /** World time at which the furnace last held each aspect. */
    private final Map<Aspect, Long> furnaceLastHeld = new HashMap<>();

    /** Essentia taken from a machine that a target didn't accept; normally empty. */
    private Aspect bufferAspect;
    private int bufferAmount;

    public static EndpointRules.EmitterMode modeFor(World world, int x, int y, int z, ForgeDirection direction) {
        var te = tileFacing(world, x, y, z, direction);
        if (te == null) {
            return EndpointRules.EmitterMode.UNSUPPORTED;
        }

        var touch = direction.getOpposite();
        var denied = isDenied(te, Config.emitterDenyList);
        var outputs = !denied && te instanceof IEssentiaTransport transport
            && askMachine(te, () -> transport.canOutputTo(touch));

        return EndpointRules.emitterMode(te instanceof TileAlembic, direction == ForgeDirection.DOWN, denied, outputs);
    }

    @Override
    protected boolean isValidFacing(ForgeDirection direction) {
        return modeFor(worldObj, xCoord, yCoord, zCoord, direction) != EndpointRules.EmitterMode.UNSUPPORTED;
    }

    @Override
    protected void serverTick() {
        if (ticks % Config.emitterInterval == 0 && !isPowered()) {
            pass();
        }
    }

    private void pass() {
        if (!deliverBuffer()) {
            return;
        }

        switch (modeFor(worldObj, xCoord, yCoord, zCoord, facing)) {
            case COLUMN:
                columnPass();
                break;
            case GENERIC:
                genericPass(facingTile(), facing.getOpposite());
                break;
            default:
                break;
        }
    }

    private void columnPass() {
        var alembics = alembicsBelow();
        if (alembics.isEmpty()) {
            return;
        }

        var furnace = furnaceAt(yCoord - 1 - alembics.size());
        var now = worldObj.getTotalWorldTime();
        noteFurnaceContents(furnace, now);

        for (var alembic : alembics) {
            sendFromAlembic(alembic, furnace, now);
        }
    }

    /** Top to bottom, starting right under the emitter. */
    private List<TileAlembic> alembicsBelow() {
        List<TileAlembic> alembics = new ArrayList<>();
        for (int y = yCoord - 1; y >= 0 && alembics.size() < MAX_ALEMBICS; y--) {
            if (!(worldObj.getTileEntity(xCoord, y, zCoord) instanceof TileAlembic alembic)) {
                break;
            }
            alembics.add(alembic);
        }
        return alembics;
    }

    private TileAlchemyFurnace furnaceAt(int y) {
        if (y >= 0 && worldObj.getTileEntity(xCoord, y, zCoord) instanceof TileAlchemyFurnace furnace) {
            return furnace;
        }
        return null;
    }

    private void noteFurnaceContents(TileAlchemyFurnace furnace, long now) {
        if (furnace == null || furnace.aspects == null) {
            return;
        }

        for (var aspect : furnace.aspects.getAspects()) {
            if (aspect != null && furnace.aspects.getAmount(aspect) > 0) {
                furnaceLastHeld.put(aspect, now);
            }
        }
    }

    private void sendFromAlembic(TileAlembic alembic, TileAlchemyFurnace furnace, long now) {
        var aspect = alembic.aspect;
        if (aspect == null || alembic.amount <= 0) {
            return;
        }

        var sendable = alembic.amount - reserveFor(aspect, furnace, now);
        if (sendable <= 0) {
            return;
        }

        var target = scanner.pick(aspect, getRange());
        if (target == null) {
            return;
        }

        var offered = Math.min(Config.emitterTransferAmount, sendable);
        var accepted = offered - Math.max(0, target.insert(aspect, offered));
        if (accepted <= 0) {
            return;
        }

        alembic.takeFromContainer(aspect, accepted);
        sendTrail(target.tile(), alembic.xCoord, alembic.yCoord, alembic.zCoord, aspect);
    }

    /** Kept back in an alembic while more of its aspect is coming, so the furnace keeps feeding that alembic. */
    private int reserveFor(Aspect aspect, TileAlchemyFurnace furnace, long now) {
        var coming = furnace != null && furnace.aspects != null && furnace.aspects.getAmount(aspect) > 0;
        if (!coming) {
            var last = furnaceLastHeld.get(aspect);
            coming = last != null && now - last <= Config.emitterReserveReleaseTicks;
        }
        return coming ? Config.emitterReserve : 0;
    }

    private void genericPass(TileEntity machine, ForgeDirection touch) {
        if (!(machine instanceof IEssentiaTransport transport)) {
            return;
        }

        for (var aspect : heldAspects(machine, transport, touch)) {
            if (!sendAspect(machine, transport, touch, aspect)) {
                return;
            }
        }
    }

    /**
     * Moves up to the transfer amount of one aspect from a machine. Returns false when the pass must stop. The buffer
     * is empty on entry, because a pass only gets here after {@code deliverBuffer} emptied it.
     */
    private boolean sendAspect(TileEntity machine, IEssentiaTransport transport, ForgeDirection touch, Aspect aspect) {
        EssentiaTarget trailTo = null;

        for (int i = 0; i < Config.emitterTransferAmount && bufferAspect == null; i++) {
            var target = scanner.pick(aspect, getRange());
            if (target == null) {
                break;
            }

            var got = takeOne(machine, transport, touch, aspect);
            if (got < 0) {
                return false;
            }
            if (got == 0) {
                break;
            }

            if (insertTaken(target, aspect, got)) {
                trailTo = target;
            }
        }

        if (trailTo != null) {
            sendTrail(trailTo.tile(), xCoord, yCoord, zCoord, aspect);
        }
        return bufferAspect == null;
    }

    /**
     * Takes one essentia of the aspect, or returns -1 after reporting a machine error. Always asks for 1: some machines
     * return what was asked but remove only 1.
     */
    private static int takeOne(TileEntity machine, IEssentiaTransport transport, ForgeDirection touch, Aspect aspect) {
        try {
            return Math.max(0, transport.takeEssentia(aspect, 1, touch));
        } catch (RuntimeException e) {
            reportMachineError(machine, e);
            return -1;
        }
    }

    /** Buffers whatever the target refuses. Returns true when the target accepted any of it. */
    private boolean insertTaken(EssentiaTarget target, Aspect aspect, int amount) {
        var leftover = Math.max(0, target.insert(aspect, amount));
        if (leftover > 0) {
            bufferAspect = aspect;
            bufferAmount = leftover;
            markDirty();
        }

        return leftover < amount;
    }

    /** Prefers the aspect container's full list: several machines report only one aspect via getEssentiaType. */
    private static List<Aspect> heldAspects(TileEntity machine, IEssentiaTransport transport, ForgeDirection touch) {
        List<Aspect> held = new ArrayList<>();
        try {
            var list = machine instanceof IAspectContainer container ? container.getAspects() : null;
            if (list != null) {
                for (var aspect : list.getAspects()) {
                    if (aspect != null && list.getAmount(aspect) > 0 && !held.contains(aspect)) {
                        held.add(aspect);
                    }
                }
                return held;
            }

            var aspect = transport.getEssentiaType(touch);
            if (aspect != null && transport.getEssentiaAmount(touch) > 0) {
                held.add(aspect);
            }
        } catch (RuntimeException e) {
            reportMachineError(machine, e);
            held.clear();
        }
        return held;
    }

    /** Returns true when the buffer is empty afterwards. */
    private boolean deliverBuffer() {
        if (bufferAspect == null || bufferAmount <= 0) {
            if (bufferAspect != null || bufferAmount != 0) {
                bufferAspect = null;
                bufferAmount = 0;
                markDirty();
            }
            return true;
        }

        var target = scanner.pick(bufferAspect, getRange());
        if (target == null) {
            return false;
        }

        var aspect = bufferAspect;
        var leftover = Math.max(0, target.insert(aspect, bufferAmount));
        if (leftover < bufferAmount) {
            sendTrail(target.tile(), xCoord, yCoord, zCoord, aspect);
        }

        bufferAmount = leftover;
        if (bufferAmount == 0) {
            bufferAspect = null;
        }
        markDirty();
        return bufferAspect == null;
    }

    @Override
    public void onBroken() {
        if (bufferAspect != null && bufferAmount > 0) {
            scanner.invalidate();
            deliverBuffer();
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound nbt) {
        super.writeToNBT(nbt);
        if (bufferAspect != null && bufferAmount > 0) {
            nbt.setString(TAG_BUFFER_ASPECT, bufferAspect.getTag());
            nbt.setInteger(TAG_BUFFER_AMOUNT, bufferAmount);
        }
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        super.readFromNBT(nbt);
        bufferAspect = nbt.hasKey(TAG_BUFFER_ASPECT) ? Aspect.getAspect(nbt.getString(TAG_BUFFER_ASPECT)) : null;
        bufferAmount = bufferAspect != null ? Math.max(0, nbt.getInteger(TAG_BUFFER_AMOUNT)) : 0;
    }
}
