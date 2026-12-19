package com.cyber.lazyessentia.jar;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.cyber.lazyessentia.LazyEssentia;
import com.cyber.lazyessentia.ModBlocks;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.common.blocks.BlockJar;
import thaumcraft.common.config.ConfigItems;
import thaumcraft.common.items.ItemEssence;
import thaumcraft.common.tiles.TileJarFillable;

/** Stack jar block; metadata 0 is warded and 3 is void, as in Thaumcraft, and it renders as a stock jar. */
public class BlockStackJar extends BlockJar {

    public static final int META_WARDED = 0;
    public static final int META_VOID = 3;

    /** Played when essentia is poured in or out. */
    static final String SLOSH_SOUND = "game.neutral.swim";

    /** Thaumcraft's phial ({@code ConfigItems.itemEssence}): its metadata and how much it holds. */
    private static final int PHIAL_EMPTY = 0;
    private static final int PHIAL_FILLED = 1;
    private static final int PHIAL_AMOUNT = 8;

    public BlockStackJar() {
        setBlockName(LazyEssentia.MODID + "." + ModBlocks.STACK_JAR);
        setCreativeTab(LazyEssentia.TAB);
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "rawtypes", "unchecked" })
    public void getSubBlocks(Item item, CreativeTabs tab, List list) {
        list.add(new ItemStack(item, 1, META_WARDED));
        list.add(new ItemStack(item, 1, META_VOID));
    }

    @Override
    public TileEntity createTileEntity(World world, int metadata) {
        return metadata == META_VOID ? new TileStackJarVoid() : new TileStackJar();
    }

    @Override
    public int damageDropped(int meta) {
        return meta == META_VOID ? META_VOID : META_WARDED;
    }

    /**
     * Drops this jar with its own contents and label. Must return nothing once the tile is gone: BlockJar already
     * dropped the jar in onBlockHarvested, and this runs again after the tile is removed.
     */
    @Override
    public ArrayList<ItemStack> getDrops(World world, int x, int y, int z, int metadata, int fortune) {
        var drops = new ArrayList<ItemStack>();
        var te = world.getTileEntity(x, y, z);
        if (!(te instanceof TileJarFillable jar) || !(te instanceof IStackJar)) {
            return drops;
        }

        var drop = new ItemStack(this, 1, te instanceof TileStackJarVoid ? META_VOID : META_WARDED);
        if (jar.amount > 0 && jar.aspect != null) {
            ItemBlockStackJar.writeAspects(drop, new AspectList().add(jar.aspect, jar.amount));
        }
        if (jar.aspectFilter != null) {
            if (!drop.hasTagCompound()) {
                drop.setTagCompound(new NBTTagCompound());
            }
            drop.getTagCompound().setString(ItemBlockStackJar.TAG_FILTER, jar.aspectFilter.getTag());
        }

        drops.add(drop);
        return drops;
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hitX,
        float hitY, float hitZ) {
        var te = world.getTileEntity(x, y, z);
        var held = player.getHeldItem();
        if (held != null && held.getItem() == ConfigItems.itemEssence && te instanceof IStackJar jar) {
            if (!world.isRemote) {
                usePhial(world, x, y, z, player, held, jar);
            }
            return true;
        }

        var result = super.onBlockActivated(world, x, y, z, player, side, hitX, hitY, hitZ);
        if (!world.isRemote && te != null && !te.isInvalid()) {
            // The stock handler sometimes changes fields on both sides without syncing.
            te.markDirty();
            world.markBlockForUpdate(x, y, z);
        }
        return result;
    }

    /** Server side. */
    private static void usePhial(World world, int x, int y, int z, EntityPlayer player, ItemStack held, IStackJar jar) {
        var phial = (ItemEssence) held.getItem();
        var result = switchPhial(StackRun.of(jar), held, phial);
        if (result == null) {
            return;
        }

        held.stackSize--;
        if (held.stackSize <= 0) {
            player.inventory.setInventorySlotContents(player.inventory.currentItem, null);
        }
        if (!player.inventory.addItemStackToInventory(result)) {
            world.spawnEntityInWorld(new EntityItem(world, x + 0.5D, y + 0.5D, z + 0.5D, result));
        }

        world.playSoundAtEntity(player, SLOSH_SOUND, 0.25F, 1.0F);
        player.inventoryContainer.detectAndSendChanges();
    }

    /** Fills an empty phial from the run or empties a filled one into it; returns the new phial, or null. */
    private static ItemStack switchPhial(StackRun run, ItemStack held, ItemEssence phial) {
        if (held.getItemDamage() == PHIAL_EMPTY) {
            var content = run.contentAspect();
            if (content == null || run.total() < PHIAL_AMOUNT || !run.take(content, PHIAL_AMOUNT)) {
                return null;
            }

            var filled = new ItemStack(phial, 1, PHIAL_FILLED);
            phial.setAspects(filled, new AspectList().add(content, PHIAL_AMOUNT));
            return filled;
        }

        if (held.getItemDamage() == PHIAL_FILLED) {
            var aspects = phial.getAspects(held);
            if (aspects == null || aspects.size() != 1) {
                return null;
            }

            var aspect = aspects.getAspects()[0];
            if (run.canFit(aspect, PHIAL_AMOUNT) && run.add(aspect, PHIAL_AMOUNT) == 0) {
                return new ItemStack(phial, 1, PHIAL_EMPTY);
            }
        }
        return null;
    }
}
