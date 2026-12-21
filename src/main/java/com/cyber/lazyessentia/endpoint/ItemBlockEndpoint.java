package com.cyber.lazyessentia.endpoint;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.cyber.lazyessentia.Config;
import com.cyber.lazyessentia.Tooltips;

/** Item for the emitter and receiver, one subtype per tier. */
public class ItemBlockEndpoint extends ItemBlock {

    public ItemBlockEndpoint(Block block) {
        super(block);
        setHasSubtypes(true);
        setMaxDamage(0);
    }

    @Override
    public int getMetadata(int damage) {
        return BlockEssentiaEndpoint.tierOf(damage);
    }

    /** Tier I to IV as {@code .1} to {@code .4}. */
    @Override
    public String getUnlocalizedName(ItemStack stack) {
        return super.getUnlocalizedName(stack) + "." + (tierOf(stack) + 1);
    }

    /**
     * The stem points at the clicked block when it is valid, otherwise at another valid neighbour, otherwise nowhere
     * and the block is a plain cube.
     */
    @Override
    public boolean placeBlockAt(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side,
        float hitX, float hitY, float hitZ, int metadata) {
        if (!super.placeBlockAt(stack, player, world, x, y, z, side, hitX, hitY, hitZ, metadata)) {
            return false;
        }
        if (!(world.getTileEntity(x, y, z) instanceof TileEssentiaEndpoint endpoint)) {
            return true;
        }

        endpoint.setFacing(ForgeDirection.getOrientation(side).getOpposite());
        endpoint.refreshConnection();
        return true;
    }

    @Override
    @SuppressWarnings({ "rawtypes", "unchecked" })
    public void addInformation(ItemStack stack, EntityPlayer player, List list, boolean advanced) {
        Tooltips.addLines(list, field_150939_a.getUnlocalizedName() + ".tooltip");

        var range = Config.rangeForTier(tierOf(stack));
        list.add(StatCollector.translateToLocalFormatted("tooltip.lazyessentia.range", range));

        super.addInformation(stack, player, list, advanced);
    }

    private static int tierOf(ItemStack stack) {
        return BlockEssentiaEndpoint.tierOf(stack.getItemDamage());
    }
}
