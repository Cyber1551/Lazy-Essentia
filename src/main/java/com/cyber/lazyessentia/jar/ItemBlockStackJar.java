package com.cyber.lazyessentia.jar;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import com.cyber.lazyessentia.Tooltips;

import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.aspects.IEssentiaContainerItem;
import thaumcraft.common.Thaumcraft;
import thaumcraft.common.tiles.TileJarFillable;

/** Stack jar item, using the same NBT layout as Thaumcraft's filled jar item. */
public class ItemBlockStackJar extends ItemBlock implements IEssentiaContainerItem {

    public static final String TAG_FILTER = "AspectFilter";
    private static final String TAG_ASPECTS = "Aspects";

    private static final int EMPTY_STACK_LIMIT = 64;
    private static final String UNKNOWN_ASPECT = "tc.aspect.unknown";

    public ItemBlockStackJar(Block block) {
        super(block);
        setHasSubtypes(true);
        setMaxDamage(0);
    }

    @Override
    public int getMetadata(int damage) {
        return damage;
    }

    @Override
    public String getUnlocalizedName(ItemStack stack) {
        var name = super.getUnlocalizedName(stack);
        return isVoid(stack) ? name + ".void" : name;
    }

    /** Filled or labelled jars don't stack. */
    @Override
    public int getItemStackLimit(ItemStack stack) {
        return hasData(stack) ? 1 : EMPTY_STACK_LIMIT;
    }

    private static boolean isVoid(ItemStack stack) {
        return stack.getItemDamage() == BlockStackJar.META_VOID;
    }

    private static boolean hasData(ItemStack stack) {
        return stack != null && stack.hasTagCompound() && !stack.getTagCompound().hasNoTags();
    }

    @Override
    public boolean placeBlockAt(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side,
        float hitX, float hitY, float hitZ, int metadata) {
        if (!super.placeBlockAt(stack, player, world, x, y, z, side, hitX, hitY, hitZ, metadata)) {
            return false;
        }

        var te = world.getTileEntity(x, y, z);
        if (te instanceof TileJarFillable jar && te instanceof IStackJar && stack.hasTagCompound()) {
            fillFromItem(jar, stack);
            jar.markDirty();
            world.markBlockForUpdate(x, y, z);
        }
        return true;
    }

    private void fillFromItem(TileJarFillable jar, ItemStack stack) {
        var aspects = getAspects(stack);
        if (aspects != null && aspects.size() == 1) {
            var aspect = aspects.getAspects()[0];
            jar.aspect = aspect;
            jar.amount = Math.min(aspects.getAmount(aspect), jar.maxAmount);
        }

        var filter = getFilter(stack);
        if (filter != null) {
            jar.aspectFilter = filter;
        }
    }

    @Override
    @SuppressWarnings({ "rawtypes", "unchecked" })
    public void addInformation(ItemStack stack, EntityPlayer player, List list, boolean advanced) {
        var tooltip = isVoid(stack) ? "tooltip.lazyessentia.stack_jar.void" : "tooltip.lazyessentia.stack_jar";
        Tooltips.addLines(list, tooltip);

        var aspects = getAspects(stack);
        if (aspects != null) {
            for (var aspect : aspects.getAspectsSorted()) {
                var known = isDiscovered(player, aspect);
                list.add(known ? aspect.getName() + " x " + aspects.getAmount(aspect) : unknownAspect());
            }
        }

        var filter = getFilter(stack);
        if (filter != null) {
            var name = isDiscovered(player, filter) ? filter.getName() : unknownAspect();
            list.add(EnumChatFormatting.DARK_PURPLE + name);
        }

        super.addInformation(stack, player, list, advanced);
    }

    private static String unknownAspect() {
        return StatCollector.translateToLocal(UNKNOWN_ASPECT);
    }

    private static boolean isDiscovered(EntityPlayer player, Aspect aspect) {
        if (player == null) {
            return false;
        }
        return Thaumcraft.proxy.playerKnowledge.hasDiscoveredAspect(player.getCommandSenderName(), aspect);
    }

    public static Aspect getFilter(ItemStack stack) {
        if (stack == null || !stack.hasTagCompound() || !stack.getTagCompound().hasKey(TAG_FILTER)) {
            return null;
        }
        return Aspect.getAspect(stack.getTagCompound().getString(TAG_FILTER));
    }

    /** An empty or null list removes the contents. */
    public static void writeAspects(ItemStack stack, AspectList aspects) {
        if (aspects == null || aspects.size() == 0) {
            if (stack.hasTagCompound()) {
                var tag = stack.getTagCompound();
                tag.removeTag(TAG_ASPECTS);
                if (tag.hasNoTags()) {
                    stack.setTagCompound(null);
                }
            }
            return;
        }

        if (!stack.hasTagCompound()) {
            stack.setTagCompound(new NBTTagCompound());
        }
        aspects.writeToNBT(stack.getTagCompound());
    }

    @Override
    public AspectList getAspects(ItemStack stack) {
        if (stack == null || !stack.hasTagCompound()) {
            return null;
        }
        var aspects = new AspectList();
        aspects.readFromNBT(stack.getTagCompound());
        return aspects.size() > 0 ? aspects : null;
    }

    @Override
    public void setAspects(ItemStack stack, AspectList aspects) {
        writeAspects(stack, aspects);
    }
}
