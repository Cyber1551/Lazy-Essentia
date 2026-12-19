package com.cyber.lazyessentia.emitter;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.cyber.lazyessentia.ModBlocks;
import com.cyber.lazyessentia.endpoint.BlockEssentiaEndpoint;
import com.cyber.lazyessentia.endpoint.EndpointRules;
import com.cyber.lazyessentia.endpoint.Tints;

import thaumcraft.common.tiles.TileAlembic;

/** Sends essentia from an alembic stack or another essentia output to containers in range. */
public class BlockEssentiaEmitter extends BlockEssentiaEndpoint {

    /** The alembic model ends at y = 0.9, leaving this gap under the stem. */
    private static final float ALEMBIC_TOP_GAP = 0.1F;

    public BlockEssentiaEmitter() {
        super(ModBlocks.EMITTER);
    }

    @Override
    public boolean hasSupport(World world, int x, int y, int z) {
        return canStandFacing(world, x, y, z, facingAt(world, x, y, z));
    }

    @Override
    public boolean canStandFacing(World world, int x, int y, int z, ForgeDirection facing) {
        return TileEssentiaEmitter.modeFor(world, x, y, z, facing) != EndpointRules.EmitterMode.UNSUPPORTED;
    }

    @Override
    public int tint(int meta) {
        return Tints.emitter(meta);
    }

    @Override
    public float stemOverhang(IBlockAccess world, int x, int y, int z, ForgeDirection facing) {
        var onAlembic = facing == ForgeDirection.DOWN && y > 0
            && world.getTileEntity(x, y - 1, z) instanceof TileAlembic;
        return onAlembic ? ALEMBIC_TOP_GAP : 0.0F;
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return new TileEssentiaEmitter();
    }
}
