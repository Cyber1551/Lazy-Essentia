package com.cyber.lazyessentia.client;

import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;

import org.lwjgl.opengl.GL11;

import com.cyber.lazyessentia.jar.IStackJar;
import com.cyber.lazyessentia.jar.StackRun;

import thaumcraft.client.renderers.tile.TileJarRenderer;
import thaumcraft.common.config.ConfigBlocks;

/**
 * Thaumcraft's jar renderer plus a pipe up to the next jar and a socket in the base where the pipe arrives, drawn only
 * between jars of the same run. Done per frame so runs merging and splitting need no chunk re-render.
 */
public class StackJarRenderer extends TileEntitySpecialRenderer {

    private static final double PIPE_MIN = 7.0D / 16.0D;
    private static final double PIPE_MAX = 9.0D / 16.0D;
    private static final double PIPE_BOTTOM = 14.0D / 16.0D;
    private static final double PIPE_TOP = 16.0D / 16.0D;
    /** Keeps the end caps off the faces they touch, to avoid z-fighting. */
    private static final double CAP_INSET = 0.001D;
    /** The middle of the tube texture's arm, which is as wide as the pipe. */
    private static final double TEX_MIN = 7.0D;
    private static final double TEX_MAX = 9.0D;

    /** Inside the glass walls and under the liquid. */
    private static final double SOCKET_MIN = 4.0D / 16.0D;
    private static final double SOCKET_MAX = 12.0D / 16.0D;
    private static final double SOCKET_BOTTOM = 0.0D;
    private static final double SOCKET_TOP = 1.0D / 16.0D;
    private static final double SOCKET_INSET = 0.002D;
    /** The buffer tube icon's dark metal square, which puts its brass ring's hole exactly where the pipe passes. */
    private static final double SOCKET_TEX_MIN = 4.0D;
    private static final double SOCKET_TEX_MAX = 12.0D;
    private static final double SOCKET_EDGE_TEX_TOP = 4.0D;
    private static final double SOCKET_EDGE_TEX_BOTTOM = 5.0D;
    private static final int TUBE_META_BUFFER = 4;

    /** Vanilla's block face shading. */
    private static final float SHADE_TOP = 1.0F;
    private static final float SHADE_BOTTOM = 0.5F;
    private static final float SHADE_Z = 0.8F;
    private static final float SHADE_X = 0.6F;

    /** A packed brightness holds block light in the low 16 bits and sky light in the high 16 bits. */
    private static final int LIGHTMAP_SPLIT = 65536;

    private final TileJarRenderer jarRenderer = new TileJarRenderer();

    @Override
    public void func_147497_a(TileEntityRendererDispatcher dispatcher) {
        super.func_147497_a(dispatcher);
        jarRenderer.func_147497_a(dispatcher);
    }

    @Override
    public void renderTileEntityAt(TileEntity te, double x, double y, double z, float partialTicks) {
        jarRenderer.renderTileEntityAt(te, x, y, z, partialTicks);
        if (!(te instanceof IStackJar jar) || te.getWorldObj() == null) {
            return;
        }

        var above = jar.getJarAbove();
        var below = jar.getJarBelow();
        if (above == null && below == null) {
            return;
        }

        var run = StackRun.of(jar);
        if (above != null && run.contains(above)) {
            renderPipe(te, x, y, z);
        }
        if (below != null && run.contains(below)) {
            renderSocket(te, x, y, z);
        }
    }

    private void renderPipe(TileEntity te, double x, double y, double z) {
        var icon = pipeIcon();
        if (icon == null) {
            return;
        }

        var u0 = icon.getInterpolatedU(TEX_MIN);
        var u1 = icon.getInterpolatedU(TEX_MAX);
        var v0 = icon.getInterpolatedV(TEX_MIN);
        var v1 = icon.getInterpolatedV(TEX_MAX);

        beginDraw(te, x, y, z);
        var t = Tessellator.instance;
        t.startDrawingQuads();
        drawSides(t, PIPE_MIN, PIPE_MAX, PIPE_BOTTOM, PIPE_TOP, u0, u1, v0, v1);
        drawTop(t, PIPE_MIN, PIPE_MAX, PIPE_TOP - CAP_INSET, u0, u1, v0, v1);
        drawBottom(t, PIPE_MIN, PIPE_MAX, PIPE_BOTTOM + CAP_INSET, u0, u1, v0, v1);
        t.draw();
        endDraw();
    }

    private void renderSocket(TileEntity te, double x, double y, double z) {
        var icon = socketIcon();
        if (icon == null) {
            return;
        }

        var u0 = icon.getInterpolatedU(SOCKET_TEX_MIN);
        var u1 = icon.getInterpolatedU(SOCKET_TEX_MAX);
        var v0 = icon.getInterpolatedV(SOCKET_TEX_MIN);
        var v1 = icon.getInterpolatedV(SOCKET_TEX_MAX);
        var edgeV0 = icon.getInterpolatedV(SOCKET_EDGE_TEX_TOP);
        var edgeV1 = icon.getInterpolatedV(SOCKET_EDGE_TEX_BOTTOM);
        var bottom = SOCKET_BOTTOM + SOCKET_INSET;
        var top = SOCKET_TOP - SOCKET_INSET;

        beginDraw(te, x, y, z);
        var t = Tessellator.instance;
        t.startDrawingQuads();
        drawTop(t, SOCKET_MIN, SOCKET_MAX, top, u0, u1, v0, v1);
        drawBottom(t, SOCKET_MIN, SOCKET_MAX, bottom, u0, u1, v0, v1);
        drawSides(t, SOCKET_MIN, SOCKET_MAX, bottom, top, u0, u1, edgeV0, edgeV1);
        t.draw();
        endDraw();
    }

    /** The four sides of the square column from {@code lo} to {@code hi}; {@code v0} is at the top. */
    private static void drawSides(Tessellator t, double lo, double hi, double bottom, double top, double u0, double u1,
        double v0, double v1) {
        t.setColorOpaque_F(SHADE_Z, SHADE_Z, SHADE_Z);
        t.addVertexWithUV(lo, bottom, lo, u0, v1);
        t.addVertexWithUV(lo, top, lo, u0, v0);
        t.addVertexWithUV(hi, top, lo, u1, v0);
        t.addVertexWithUV(hi, bottom, lo, u1, v1);

        t.addVertexWithUV(hi, bottom, hi, u0, v1);
        t.addVertexWithUV(hi, top, hi, u0, v0);
        t.addVertexWithUV(lo, top, hi, u1, v0);
        t.addVertexWithUV(lo, bottom, hi, u1, v1);

        t.setColorOpaque_F(SHADE_X, SHADE_X, SHADE_X);
        t.addVertexWithUV(lo, bottom, hi, u0, v1);
        t.addVertexWithUV(lo, top, hi, u0, v0);
        t.addVertexWithUV(lo, top, lo, u1, v0);
        t.addVertexWithUV(lo, bottom, lo, u1, v1);

        t.addVertexWithUV(hi, bottom, lo, u0, v1);
        t.addVertexWithUV(hi, top, lo, u0, v0);
        t.addVertexWithUV(hi, top, hi, u1, v0);
        t.addVertexWithUV(hi, bottom, hi, u1, v1);
    }

    private static void drawTop(Tessellator t, double lo, double hi, double y, double u0, double u1, double v0,
        double v1) {
        t.setColorOpaque_F(SHADE_TOP, SHADE_TOP, SHADE_TOP);
        t.addVertexWithUV(lo, y, lo, u0, v0);
        t.addVertexWithUV(lo, y, hi, u0, v1);
        t.addVertexWithUV(hi, y, hi, u1, v1);
        t.addVertexWithUV(hi, y, lo, u1, v0);
    }

    private static void drawBottom(Tessellator t, double lo, double hi, double y, double u0, double u1, double v0,
        double v1) {
        t.setColorOpaque_F(SHADE_BOTTOM, SHADE_BOTTOM, SHADE_BOTTOM);
        t.addVertexWithUV(lo, y, lo, u0, v0);
        t.addVertexWithUV(hi, y, lo, u1, v0);
        t.addVertexWithUV(hi, y, hi, u1, v1);
        t.addVertexWithUV(lo, y, hi, u0, v1);
    }

    /** Opaque, lit by the block's light level, in block-local coordinates. Pair with {@link #endDraw()}. */
    private void beginDraw(TileEntity te, double x, double y, double z) {
        var brightness = te.getWorldObj().getLightBrightnessForSkyBlocks(te.xCoord, te.yCoord, te.zCoord, 0);

        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT);
        GL11.glPushMatrix();
        GL11.glTranslated(x, y, z);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, brightness % LIGHTMAP_SPLIT,
            brightness / LIGHTMAP_SPLIT);
        bindTexture(TextureMap.locationBlocksTexture);
    }

    private static void endDraw() {
        GL11.glPopMatrix();
        GL11.glPopAttrib();
    }

    /** Fetched each time so resource reloads are seen. */
    private static IIcon pipeIcon() {
        var icon = ConfigBlocks.blockTube != null ? ConfigBlocks.blockTube.getIcon(0, 0) : null;
        if (icon == null && ConfigBlocks.blockJar != null) {
            icon = ConfigBlocks.blockJar.getIcon(1, 0);
        }
        return icon;
    }

    private static IIcon socketIcon() {
        return ConfigBlocks.blockTube != null ? ConfigBlocks.blockTube.getIcon(0, TUBE_META_BUFFER) : null;
    }
}
