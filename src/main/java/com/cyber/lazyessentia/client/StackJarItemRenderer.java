package com.cyber.lazyessentia.client;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.IItemRenderer;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import com.cyber.lazyessentia.jar.BlockStackJar;
import com.cyber.lazyessentia.jar.ItemBlockStackJar;

import thaumcraft.common.tiles.TileJarFillable;
import thaumcraft.common.tiles.TileJarFillableVoid;

/** Draws a filled or labelled stack jar item; Thaumcraft's filled-jar renderer only handles its own item. */
public class StackJarItemRenderer implements IItemRenderer {

    /** Thaumcraft's jar facing that shows the label to the viewer. */
    private static final int LABEL_FACING = 5;

    private final RenderBlocks blocks = new RenderBlocks();

    @Override
    public boolean handleRenderType(ItemStack item, ItemRenderType type) {
        return item != null && item.getItem() instanceof ItemBlockStackJar && item.hasTagCompound();
    }

    @Override
    public boolean shouldUseRenderHelper(ItemRenderType type, ItemStack item, ItemRendererHelper helper) {
        return helper != ItemRendererHelper.EQUIPPED_BLOCK;
    }

    @Override
    public void renderItem(ItemRenderType type, ItemStack item, Object... data) {
        var itemJar = (ItemBlockStackJar) item.getItem();
        var block = itemJar.field_150939_a;

        if (type == ItemRenderType.ENTITY) {
            GL11.glTranslatef(-0.5F, -0.25F, -0.5F);
        } else if (type == ItemRenderType.EQUIPPED && data.length > 1 && data[1] instanceof EntityPlayer) {
            GL11.glTranslatef(0.0F, 0.0F, -0.5F);
        }

        var display = displayTile(itemJar, item, block);
        TileEntityRendererDispatcher.instance.renderTileEntityAt(display, 0.0D, 0.0D, 0.0D, 0.0F);
        renderGlass(block, display.blockMetadata);
    }

    /** A stand-in tile with no world, for Thaumcraft's jar tile renderer. */
    private static TileJarFillable displayTile(ItemBlockStackJar itemJar, ItemStack item, Block block) {
        var isVoid = item.getItemDamage() == BlockStackJar.META_VOID;
        var display = isVoid ? new TileJarFillableVoid() : new TileJarFillable();

        var aspects = itemJar.getAspects(item);
        if (aspects != null && aspects.size() == 1) {
            var aspect = aspects.getAspects()[0];
            display.aspect = aspect;
            display.amount = Math.min(aspects.getAmount(aspect), display.maxAmount);
        }

        display.aspectFilter = ItemBlockStackJar.getFilter(item);
        display.facing = LABEL_FACING;
        display.blockType = block;
        display.blockMetadata = isVoid ? BlockStackJar.META_VOID : BlockStackJar.META_WARDED;
        return display;
    }

    private void renderGlass(Block block, int meta) {
        GL11.glPushMatrix();
        GL11.glTranslatef(0.5F, 0.5F, 0.5F);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        Minecraft.getMinecraft().renderEngine.bindTexture(TextureMap.locationBlocksTexture);
        blocks.useInventoryTint = true;
        blocks.renderBlockAsItem(block, meta, 1.0F);
        GL11.glPopMatrix();
        GL11.glEnable(GL12.GL_RESCALE_NORMAL);
    }
}
