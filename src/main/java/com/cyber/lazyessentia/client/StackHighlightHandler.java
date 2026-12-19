package com.cyber.lazyessentia.client;

import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MovingObjectPosition;
import net.minecraftforge.client.event.DrawBlockHighlightEvent;

import org.lwjgl.opengl.GL11;

import com.cyber.lazyessentia.jar.IStackJar;
import com.cyber.lazyessentia.jar.StackRun;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/** Outlines the other jars of a looked-at run; vanilla still draws the targeted jar's outline. */
public class StackHighlightHandler {

    /** The jar's selection box. */
    private static final double BOX_MIN = 3.0D / 16.0D;
    private static final double BOX_MAX = 13.0D / 16.0D;
    private static final double BOX_TOP = 12.0D / 16.0D;
    private static final double EXPAND = 0.002D;

    /** Vanilla's selection outline: translucent black, 2 pixels wide. */
    private static final float OUTLINE_ALPHA = 0.4F;
    private static final float OUTLINE_WIDTH = 2.0F;
    /** {@link RenderGlobal#drawOutlinedBoundingBox} colour meaning "keep the current colour". */
    private static final int CURRENT_COLOR = -1;
    private static final int SAVED_STATE = GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_CURRENT_BIT
        | GL11.GL_LINE_BIT | GL11.GL_DEPTH_BUFFER_BIT;

    @SubscribeEvent
    public void onDrawBlockHighlight(DrawBlockHighlightEvent event) {
        var target = event.target;
        var player = event.player;
        if (target == null || player == null || player.worldObj == null
            || target.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK) {
            return;
        }

        var te = player.worldObj.getTileEntity(target.blockX, target.blockY, target.blockZ);
        if (!(te instanceof IStackJar looked)) {
            return;
        }

        var run = StackRun.of(looked);
        if (run.jars().size() < 2) {
            return;
        }

        var partialTicks = event.partialTicks;
        var px = player.lastTickPosX + (player.posX - player.lastTickPosX) * partialTicks;
        var py = player.lastTickPosY + (player.posY - player.lastTickPosY) * partialTicks;
        var pz = player.lastTickPosZ + (player.posZ - player.lastTickPosZ) * partialTicks;

        GL11.glPushAttrib(SAVED_STATE);
        try {
            applyOutlineState();
            for (var jar : run.jars()) {
                if (jar != looked && jar instanceof TileEntity tile) {
                    var box = outline(tile).getOffsetBoundingBox(-px, -py, -pz);
                    RenderGlobal.drawOutlinedBoundingBox(box, CURRENT_COLOR);
                }
            }
        } finally {
            GL11.glPopAttrib();
        }
    }

    private static AxisAlignedBB outline(TileEntity jar) {
        var box = AxisAlignedBB.getBoundingBox(jar.xCoord + BOX_MIN, jar.yCoord, jar.zCoord + BOX_MIN,
            jar.xCoord + BOX_MAX, jar.yCoord + BOX_TOP, jar.zCoord + BOX_MAX);
        return box.expand(EXPAND, EXPAND, EXPAND);
    }

    private static void applyOutlineState() {
        GL11.glEnable(GL11.GL_BLEND);
        OpenGlHelper.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
        GL11.glColor4f(0.0F, 0.0F, 0.0F, OUTLINE_ALPHA);
        GL11.glLineWidth(OUTLINE_WIDTH);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDepthMask(false);
    }
}
