package com.cyber.lazyessentia;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** The mod's creative tab, shown with the stack jar's icon. */
public class LazyEssentiaTab extends CreativeTabs {

    LazyEssentiaTab() {
        super(LazyEssentia.MODID);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public Item getTabIconItem() {
        return Item.getItemFromBlock(ModBlocks.stackJar);
    }
}
