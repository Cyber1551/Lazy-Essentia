package com.cyber.lazyessentia.receiver;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.cyber.lazyessentia.ModBlocks;
import com.cyber.lazyessentia.endpoint.BlockEssentiaEndpoint;
import com.cyber.lazyessentia.endpoint.EndpointRules;
import com.cyber.lazyessentia.endpoint.Tints;

/**
 * Feeds a machine from containers in range. It can be placed against any block so that machines which hang on their
 * source (the Arcane Lamps) can be attached afterwards; the stem then turns to the machine.
 */
public class BlockEssentiaReceiver extends BlockEssentiaEndpoint {

    public BlockEssentiaReceiver() {
        super(ModBlocks.RECEIVER);
    }

    /** Stays while the block it points at is there, or while any machine touches it. */
    @Override
    public boolean hasSupport(World world, int x, int y, int z) {
        if (!isAirFacing(world, x, y, z, facingAt(world, x, y, z))) {
            return true;
        }

        for (var direction : ForgeDirection.VALID_DIRECTIONS) {
            if (isConsumer(world, x, y, z, direction)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean canStandFacing(World world, int x, int y, int z, ForgeDirection facing) {
        return !isAirFacing(world, x, y, z, facing) || isConsumer(world, x, y, z, facing);
    }

    /** Turns the stem to an adjacent machine when it isn't pointing at one. */
    @Override
    public void refreshFacing(World world, int x, int y, int z) {
        if (!(world.getTileEntity(x, y, z) instanceof TileEssentiaReceiver receiver)) {
            return;
        }

        var current = receiver.getFacing();
        if (!isConsumer(world, x, y, z, current)) {
            for (var direction : ForgeDirection.VALID_DIRECTIONS) {
                if (direction != current && isConsumer(world, x, y, z, direction)) {
                    receiver.setFacing(direction);
                    break;
                }
            }
        }

        receiver.updateAttached();
    }

    private static boolean isAirFacing(World world, int x, int y, int z, ForgeDirection direction) {
        return world.isAirBlock(x + direction.offsetX, y + direction.offsetY, z + direction.offsetZ);
    }

    private static boolean isConsumer(World world, int x, int y, int z, ForgeDirection direction) {
        if (!world.blockExists(x + direction.offsetX, y + direction.offsetY, z + direction.offsetZ)) {
            return false;
        }
        return TileEssentiaReceiver.modeFor(world, x, y, z, direction) != EndpointRules.ReceiverMode.NONE;
    }

    @Override
    public int tint(int meta) {
        return Tints.receiver(meta);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return new TileEssentiaReceiver();
    }
}
