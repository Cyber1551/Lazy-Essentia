package com.cyber.lazyessentia.client;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.common.util.ForgeDirection;

import org.lwjgl.opengl.GL11;

import com.cyber.lazyessentia.endpoint.BlockEssentiaEndpoint;
import com.cyber.lazyessentia.endpoint.EndpointShape;

import cpw.mods.fml.client.registry.ISimpleBlockRenderingHandler;

/**
 * Draws the emitter and receiver as a cube plus a stem toward the tile's facing. Bounds are set on the
 * {@link RenderBlocks} only, never on the block, so it is safe with threaded chunk building.
 */
public class EndpointBlockRenderer implements ISimpleBlockRenderingHandler {

    private static final double[] FULL_BLOCK = { 0.0D, 0.0D, 0.0D, 1.0D, 1.0D, 1.0D };

    private final int renderId;

    public EndpointBlockRenderer(int renderId) {
        this.renderId = renderId;
    }

    @Override
    public void renderInventoryBlock(Block block, int metadata, int modelId, RenderBlocks renderer) {
        var rgb = unpackRgb(block.getRenderColor(metadata));

        GL11.glPushMatrix();
        GL11.glTranslatef(-0.5F, -0.5F, -0.5F);
        GL11.glColor4f(rgb[0], rgb[1], rgb[2], 1.0F);

        setBounds(renderer, EndpointShape.cube());
        drawInventoryBox(block, metadata, renderer);
        setBounds(renderer, EndpointShape.stem(ForgeDirection.DOWN));
        drawInventoryBox(block, metadata, renderer);

        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        GL11.glPopMatrix();
        setBounds(renderer, FULL_BLOCK);
    }

    /** Each face in its own draw call with its own normal, in the order of the side numbers 0 to 5. */
    private static void drawInventoryBox(Block block, int meta, RenderBlocks renderer) {
        var tessellator = Tessellator.instance;
        for (var side : ForgeDirection.VALID_DIRECTIONS) {
            var icon = renderer.getBlockIconFromSideAndMetadata(block, side.ordinal(), meta);
            tessellator.startDrawingQuads();
            tessellator.setNormal(side.offsetX, side.offsetY, side.offsetZ);
            switch (side) {
                case DOWN:
                    renderer.renderFaceYNeg(block, 0.0D, 0.0D, 0.0D, icon);
                    break;
                case UP:
                    renderer.renderFaceYPos(block, 0.0D, 0.0D, 0.0D, icon);
                    break;
                case NORTH:
                    renderer.renderFaceZNeg(block, 0.0D, 0.0D, 0.0D, icon);
                    break;
                case SOUTH:
                    renderer.renderFaceZPos(block, 0.0D, 0.0D, 0.0D, icon);
                    break;
                case WEST:
                    renderer.renderFaceXNeg(block, 0.0D, 0.0D, 0.0D, icon);
                    break;
                default:
                    renderer.renderFaceXPos(block, 0.0D, 0.0D, 0.0D, icon);
                    break;
            }
            tessellator.draw();
        }
    }

    @Override
    public boolean renderWorldBlock(IBlockAccess world, int x, int y, int z, Block block, int modelId,
        RenderBlocks renderer) {
        var facing = BlockEssentiaEndpoint.facingAt(world, x, y, z);
        setBounds(renderer, EndpointShape.cube());
        renderer.renderStandardBlock(block, x, y, z);

        if (BlockEssentiaEndpoint.stemShownAt(world, x, y, z)) {
            setBounds(renderer, EndpointShape.stem(facing));
            renderer.renderStandardBlock(block, x, y, z);

            if (block instanceof BlockEssentiaEndpoint endpoint && y > 0 && facing == ForgeDirection.DOWN) {
                renderOverhang(world, x, y, z, endpoint, renderer);
            }
        }

        setBounds(renderer, FULL_BLOCK);
        return true;
    }

    /** The part of a downward stem that reaches into the block below, drawn at that block. */
    private static void renderOverhang(IBlockAccess world, int x, int y, int z, BlockEssentiaEndpoint endpoint,
        RenderBlocks renderer) {
        double overhang = endpoint.stemOverhang(world, x, y, z, ForgeDirection.DOWN);
        if (overhang <= 0.0D) {
            return;
        }

        // Drawn at the block below, so tint from our own metadata rather than the base block's.
        var rgb = unpackRgb(endpoint.tint(world.getBlockMetadata(x, y, z)));
        var min = EndpointShape.STEM_MIN;
        var max = EndpointShape.STEM_MAX;
        renderer.setRenderBounds(min, 1.0D - overhang, min, max, 1.0D, max);
        renderer.renderStandardBlockWithColorMultiplier(endpoint, x, y - 1, z, rgb[0], rgb[1], rgb[2]);
    }

    private static void setBounds(RenderBlocks renderer, double[] box) {
        renderer.setRenderBounds(box[0], box[1], box[2], box[3], box[4], box[5]);
    }

    /** {@code 0xRRGGBB} as red, green and blue from 0 to 1. */
    private static float[] unpackRgb(int color) {
        return new float[] { (color >> 16 & 255) / 255.0F, (color >> 8 & 255) / 255.0F, (color & 255) / 255.0F };
    }

    @Override
    public boolean shouldRender3DInInventory(int modelId) {
        return true;
    }

    @Override
    public int getRenderId() {
        return renderId;
    }
}
