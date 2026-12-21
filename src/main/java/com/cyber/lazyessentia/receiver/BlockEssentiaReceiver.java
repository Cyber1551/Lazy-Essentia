package com.cyber.lazyessentia.receiver;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.cyber.lazyessentia.ModBlocks;
import com.cyber.lazyessentia.endpoint.BlockEssentiaEndpoint;
import com.cyber.lazyessentia.endpoint.Tints;

/** Feeds a machine from containers in range. */
public class BlockEssentiaReceiver extends BlockEssentiaEndpoint {

    public BlockEssentiaReceiver() {
        super(ModBlocks.RECEIVER);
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
