package com.cyber.lazyessentia.client;

import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.AxisAlignedBB;
import net.minecraftforge.client.event.DrawBlockHighlightEvent;

import org.lwjgl.opengl.GL11;

import com.cyber.lazyessentia.endpoint.BlockEssentiaEndpoint;
import com.cyber.lazyessentia.endpoint.TileEssentiaEndpoint;
import com.cyber.lazyessentia.receiver.TileEssentiaReceiver;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/** With goggles on and sneaking, shows the blocks an emitter or receiver reaches as a shaded box in its own tint. */
public class RangeOutlineHandler {

    private static final int EDGE_ALPHA = 204;
    private static final int FACE_ALPHA = 48;
    private static final float LINE_WIDTH = 3.0F;
    /** Pulls the box just inside the block faces along its border, so the shading doesn't flicker against them. */
    private static final double INSET = 0.005D;
    private static final int SAVED_STATE = GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_CURRENT_BIT
        | GL11.GL_DEPTH_BUFFER_BIT | GL11.GL_LINE_BIT;

    @SubscribeEvent
    public void onDrawBlockHighlight(DrawBlockHighlightEvent event) {
        if (!Goggles.inspecting(event)) {
            return;
        }

        var target = event.target;
        var world = event.player.worldObj;
        var te = world.getTileEntity(target.blockX, target.blockY, target.blockZ);
        if (!(te instanceof TileEssentiaEndpoint endpoint)
            || !(world.getBlock(target.blockX, target.blockY, target.blockZ) instanceof BlockEssentiaEndpoint block)) {
            return;
        }

        var range = endpoint.getRange();
        // Thaumcraft's essentia drain, which a receiver pulls through, stops one block short above.
        var top = endpoint instanceof TileEssentiaReceiver ? range : range + 1;
        var minY = Math.max(0, te.yCoord - range);
        var maxY = Math.min(world.getHeight(), te.yCoord + top);
        var box = AxisAlignedBB.getBoundingBox(te.xCoord - range, minY, te.zCoord - range, te.xCoord + 1 + range, maxY,
            te.zCoord + 1 + range);

        var tint = block.tint(world.getBlockMetadata(target.blockX, target.blockY, target.blockZ));
        drawOutline(box, tint, event);
    }

    private static void drawOutline(AxisAlignedBB box, int tint, DrawBlockHighlightEvent event) {
        var player = event.player;
        var partialTicks = event.partialTicks;
        var px = player.prevPosX + (player.posX - player.prevPosX) * partialTicks;
        var py = player.prevPosY + (player.posY - player.prevPosY) * partialTicks;
        var pz = player.prevPosZ + (player.posZ - player.prevPosZ) * partialTicks;

        GL11.glPushAttrib(SAVED_STATE);
        try {
            applyState();

            var shown = box.contract(INSET, INSET, INSET).getOffsetBoundingBox(-px, -py, -pz);
            drawFaces(shown, tint);
            drawEdges(shown, tint);
        } finally {
            GL11.glPopAttrib();
        }
    }

    /**
     * Unlit and untextured; the depth test stays on so terrain hides what is behind it. Culling is off because the
     * player stands inside the box.
     */
    private static void applyState() {
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glDepthMask(false);
        GL11.glEnable(GL11.GL_BLEND);
        OpenGlHelper.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
        GL11.glLineWidth(LINE_WIDTH);
    }

    /** The 6 faces, two across each axis. */
    private static void drawFaces(AxisAlignedBB box, int tint) {
        var xs = new double[] { box.minX, box.maxX };
        var ys = new double[] { box.minY, box.maxY };
        var zs = new double[] { box.minZ, box.maxZ };

        var tessellator = Tessellator.instance;
        tessellator.startDrawingQuads();
        tessellator.setColorRGBA_I(tint, FACE_ALPHA);
        for (int i = 0; i < 2; i++) {
            tessellator.addVertex(xs[i], ys[0], zs[0]);
            tessellator.addVertex(xs[i], ys[1], zs[0]);
            tessellator.addVertex(xs[i], ys[1], zs[1]);
            tessellator.addVertex(xs[i], ys[0], zs[1]);

            tessellator.addVertex(xs[0], ys[i], zs[0]);
            tessellator.addVertex(xs[1], ys[i], zs[0]);
            tessellator.addVertex(xs[1], ys[i], zs[1]);
            tessellator.addVertex(xs[0], ys[i], zs[1]);

            tessellator.addVertex(xs[0], ys[0], zs[i]);
            tessellator.addVertex(xs[1], ys[0], zs[i]);
            tessellator.addVertex(xs[1], ys[1], zs[i]);
            tessellator.addVertex(xs[0], ys[1], zs[i]);
        }
        tessellator.draw();
    }

    /** The 12 edges, one along each axis for every pair of the other two sides. */
    private static void drawEdges(AxisAlignedBB box, int tint) {
        var xs = new double[] { box.minX, box.maxX };
        var ys = new double[] { box.minY, box.maxY };
        var zs = new double[] { box.minZ, box.maxZ };

        var tessellator = Tessellator.instance;
        tessellator.startDrawing(GL11.GL_LINES);
        tessellator.setColorRGBA_I(tint, EDGE_ALPHA);
        for (int a = 0; a < 2; a++) {
            for (int b = 0; b < 2; b++) {
                tessellator.addVertex(xs[0], ys[a], zs[b]);
                tessellator.addVertex(xs[1], ys[a], zs[b]);
                tessellator.addVertex(xs[a], ys[0], zs[b]);
                tessellator.addVertex(xs[a], ys[1], zs[b]);
                tessellator.addVertex(xs[a], ys[b], zs[0]);
                tessellator.addVertex(xs[a], ys[b], zs[1]);
            }
        }
        tessellator.draw();
    }
}
