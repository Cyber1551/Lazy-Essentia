package com.cyber.lazyessentia.receiver;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.cyber.lazyessentia.Config;
import com.cyber.lazyessentia.endpoint.EndpointRules;
import com.cyber.lazyessentia.endpoint.TileEssentiaEndpoint;
import com.cyber.lazyessentia.target.TargetScanner;

import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectSourceHelper;
import thaumcraft.api.aspects.IEssentiaTransport;
import thaumcraft.common.tiles.TileThaumatorium;
import thaumcraft.common.tiles.TileThaumatoriumTop;

/**
 * On a Thaumatorium it drains the wanted aspect through Thaumcraft's infusion drain, which also draws the trail.
 * Against any other machine it is a passive one-essentia source on the stem side: it stocks the aspect the machine
 * names and the machine pulls it in its own tick.
 */
public class TileEssentiaReceiver extends TileEssentiaEndpoint implements IEssentiaTransport {

    private static final String TAG_BUFFER = "buffer";
    /** Synced only, never saved. */
    private static final String TAG_ATTACHED = "attached";

    private final TargetScanner scanner = new TargetScanner(this);

    private Aspect buffer;

    /** Guards against a machine that asks us back while we ask it whether it connects. */
    private boolean checkingMode;

    /** Whether the stem points at a machine it can feed; the client gets it from the description packet. */
    private boolean attached;

    public static EndpointRules.ReceiverMode modeFor(World world, int x, int y, int z, ForgeDirection direction) {
        if (direction == ForgeDirection.DOWN && isThaumatoriumBelow(world, x, y, z)) {
            return EndpointRules.ReceiverMode.THAUMATORIUM;
        }

        var te = tileFacing(world, x, y, z, direction);
        if (te == null) {
            return EndpointRules.ReceiverMode.NONE;
        }

        var touch = direction.getOpposite();
        var denied = isDenied(te, Config.receiverDenyList);
        var takesAny = !denied && EndpointRules.takesAnyAspect(te.getClass());
        var accepts = !denied && !takesAny && te instanceof IEssentiaTransport transport
            && askMachine(te, () -> acceptsOn(transport, touch));

        return EndpointRules.receiverMode(false, direction == ForgeDirection.DOWN, denied, takesAny, accepts);
    }

    private static boolean isThaumatoriumBelow(World world, int x, int y, int z) {
        return world != null && y > 1 && world.getTileEntity(x, y - 1, z) instanceof TileThaumatoriumTop
            && world.getTileEntity(x, y - 2, z) instanceof TileThaumatorium;
    }

    /** Requiring input as well as a connection keeps producers such as alembics from attaching. */
    private static boolean acceptsOn(IEssentiaTransport transport, ForgeDirection face) {
        return transport.isConnectable(face)
            && (transport.canInputFrom(face) || EndpointRules.acceptsWithoutReporting(transport.getClass()));
    }

    private EndpointRules.ReceiverMode currentMode() {
        return modeFor(worldObj, xCoord, yCoord, zCoord, facing);
    }

    /** False while already inside this check. */
    private boolean isGenericNow() {
        if (checkingMode) {
            return false;
        }

        checkingMode = true;
        try {
            return currentMode() == EndpointRules.ReceiverMode.GENERIC;
        } finally {
            checkingMode = false;
        }
    }

    @Override
    public boolean showsStem() {
        return attached;
    }

    /** Server side; called through the block's {@code refreshFacing}. Syncs to clients when it changes. */
    public void updateAttached() {
        if (worldObj == null || worldObj.isRemote) {
            return;
        }

        var now = computeAttached();
        if (now != attached) {
            attached = now;
            markDirty();
            worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
        }
    }

    /** Keeps the last value while the block the stem points at is unloaded or a check is running. */
    private boolean computeAttached() {
        if (worldObj == null || checkingMode) {
            return attached;
        }
        if (!worldObj.blockExists(xCoord + facing.offsetX, yCoord + facing.offsetY, zCoord + facing.offsetZ)) {
            return attached;
        }

        checkingMode = true;
        try {
            return EndpointRules.isAttached(currentMode());
        } finally {
            checkingMode = false;
        }
    }

    @Override
    protected void serverTick() {
        if (ticks % Config.receiverInterval != 0) {
            return;
        }

        switch (currentMode()) {
            case THAUMATORIUM:
                returnBuffer();
                thaumatoriumPass();
                break;
            case GENERIC:
                genericPass(facingTile(), facing.getOpposite());
                break;
            default:
                returnBuffer();
                break;
        }
    }

    private void thaumatoriumPass() {
        if (isPowered()) {
            return;
        }
        if (!(worldObj.getTileEntity(xCoord, yCoord - 2, zCoord) instanceof TileThaumatorium thaumatorium)) {
            return;
        }

        var wanted = wantedAspect(thaumatorium);
        if (wanted != null && AspectSourceHelper.drainEssentia(this, wanted, ForgeDirection.UNKNOWN, getRange())) {
            thaumatorium.addToContainer(wanted, 1);
        }
    }

    /**
     * Every guard matters: the Thaumatorium's addToContainer dereferences the current recipe before its own null
     * check, and anything pulled but not needed would be lost.
     */
    private static Aspect wantedAspect(TileThaumatorium thaumatorium) {
        var aspect = thaumatorium.currentSuction;
        if (thaumatorium.inputStack == null || aspect == null) {
            return null;
        }

        var recipes = thaumatorium.recipeEssentia;
        var craft = thaumatorium.currentCraft;
        if (recipes == null || craft < 0 || craft >= recipes.size()) {
            return null;
        }

        var recipe = recipes.get(craft);
        if (recipe == null || thaumatorium.essentia == null) {
            return null;
        }
        return thaumatorium.essentia.getAmount(aspect) < recipe.getAmount(aspect) ? aspect : null;
    }

    private void genericPass(TileEntity machine, ForgeDirection touch) {
        if (!(machine instanceof IEssentiaTransport transport)) {
            return;
        }

        Aspect wanted;
        int suction;
        try {
            wanted = transport.getSuctionType(touch);
            suction = transport.getSuctionAmount(touch);
        } catch (RuntimeException e) {
            reportMachineError(machine, e);
            return;
        }

        switch (ReceiverBuffer.next(buffer, wanted, suction, isPowered())) {
            case STOCK:
                if (AspectSourceHelper.drainEssentia(this, wanted, ForgeDirection.UNKNOWN, getRange())) {
                    buffer = wanted;
                    markDirty();
                }
                break;
            case RETURN:
                returnBuffer();
                break;
            default:
                break;
        }
    }

    /** Puts the buffer back into storage in range; keeps it when nothing has room. */
    private void returnBuffer() {
        if (buffer == null || worldObj == null) {
            return;
        }

        var aspect = buffer;
        var target = scanner.pick(aspect, getRange());
        if (target == null) {
            return;
        }

        if (target.insert(aspect, 1) <= 0) {
            buffer = null;
            markDirty();
            sendTrail(target.tile(), xCoord, yCoord, zCoord, aspect);
        }
    }

    @Override
    public void onBroken() {
        if (buffer != null) {
            scanner.invalidate();
            returnBuffer();
        }
    }

    @Override
    public boolean isConnectable(ForgeDirection face) {
        return face != null && face == facing && isGenericNow();
    }

    @Override
    public boolean canInputFrom(ForgeDirection face) {
        return false;
    }

    @Override
    public boolean canOutputTo(ForgeDirection face) {
        return isConnectable(face);
    }

    @Override
    public void setSuction(Aspect aspect, int amount) {}

    /** Some machines read the source's suction type to decide what to take. */
    @Override
    public Aspect getSuctionType(ForgeDirection face) {
        return buffer;
    }

    @Override
    public int getSuctionAmount(ForgeDirection face) {
        return 0;
    }

    @Override
    public int takeEssentia(Aspect aspect, int amount, ForgeDirection face) {
        if (buffer == null || aspect != buffer || amount <= 0 || worldObj == null || worldObj.isRemote) {
            return 0;
        }
        if (!isGenericNow()) {
            return 0;
        }

        buffer = null;
        markDirty();
        return 1;
    }

    @Override
    public int addEssentia(Aspect aspect, int amount, ForgeDirection face) {
        return 0;
    }

    @Override
    public Aspect getEssentiaType(ForgeDirection face) {
        return buffer;
    }

    @Override
    public int getEssentiaAmount(ForgeDirection face) {
        return buffer != null ? 1 : 0;
    }

    @Override
    public int getMinimumSuction() {
        return 0;
    }

    @Override
    public boolean renderExtendedTube() {
        return false;
    }

    @Override
    public void writeToNBT(NBTTagCompound nbt) {
        super.writeToNBT(nbt);
        if (buffer != null) {
            nbt.setString(TAG_BUFFER, buffer.getTag());
        }
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        super.readFromNBT(nbt);
        buffer = nbt.hasKey(TAG_BUFFER) ? Aspect.getAspect(nbt.getString(TAG_BUFFER)) : null;
    }

    /** Recomputed before sending so a freshly loaded receiver is drawn correctly at once. */
    @Override
    protected void writeDescription(NBTTagCompound tag) {
        if (worldObj != null && !worldObj.isRemote) {
            attached = computeAttached();
        }
        tag.setBoolean(TAG_ATTACHED, attached);
    }

    @Override
    protected void readDescription(NBTTagCompound tag) {
        attached = tag.getBoolean(TAG_ATTACHED);
    }
}
