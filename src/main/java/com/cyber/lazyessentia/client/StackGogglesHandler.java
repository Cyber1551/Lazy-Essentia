package com.cyber.lazyessentia.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MovingObjectPosition;
import net.minecraftforge.client.event.DrawBlockHighlightEvent;
import net.minecraftforge.common.util.ForgeDirection;

import org.lwjgl.opengl.GL11;

import com.cyber.lazyessentia.jar.IStackJar;
import com.cyber.lazyessentia.jar.StackRun;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import thaumcraft.api.IGoggles;

/** With goggles on and sneaking, shows "total / capacity" of the looked-at run under Thaumcraft's aspect icon. */
public class StackGogglesHandler {

    private static final int HELMET_SLOT = 3;

    /** Matches where Thaumcraft places its icon when the block above is air. */
    private static final double SPACE_ABOVE_LIFT = 0.4D;
    private static final double OUT = 0.6D;
    private static final double BELOW = 0.3D;
    private static final double BLOCK_CENTRE = 0.5D;

    /** In blocks. */
    private static final float TEXT_HEIGHT = 0.12F;
    private static final int TEXT_COLOR = 0xFFFFFF;
    private static final int SHADOW_COLOR = 0x111111;
    /** Full brightness on both lightmap axes, so the text reads in the dark. */
    private static final float FULL_BRIGHT = 240.0F;
    private static final int SAVED_STATE = GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_CURRENT_BIT
        | GL11.GL_DEPTH_BUFFER_BIT;

    @SubscribeEvent
    public void onDrawBlockHighlight(DrawBlockHighlightEvent event) {
        var target = event.target;
        var player = event.player;
        if (target == null || player == null || player.worldObj == null
            || target.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK || !player.isSneaking()
            || !wearsGoggles(player)) {
            return;
        }

        var te = player.worldObj.getTileEntity(target.blockX, target.blockY, target.blockZ);
        if (!(te instanceof IStackJar jar)) {
            return;
        }

        var run = StackRun.of(jar);
        var text = run.total() + " / " + run.capacity() + (run.hasVoidCap() ? "+" : "");

        var spaceAbove = player.worldObj.isAirBlock(target.blockX, target.blockY + 1, target.blockZ);
        var dir = spaceAbove ? ForgeDirection.UP : ForgeDirection.getOrientation(target.sideHit);
        var x = target.blockX + BLOCK_CENTRE + OUT * dir.offsetX;
        var y = target.blockY + (spaceAbove ? SPACE_ABOVE_LIFT : 0.0D) + BLOCK_CENTRE + OUT * dir.offsetY - BELOW;
        var z = target.blockZ + BLOCK_CENTRE + OUT * dir.offsetZ;

        drawText(text, x, y, z, target, event.partialTicks);
    }

    private static boolean wearsGoggles(EntityPlayer player) {
        var helmet = player.inventory.armorItemInSlot(HELMET_SLOT);
        return helmet != null && helmet.getItem() instanceof IGoggles goggles
            && goggles.showIngamePopups(helmet, player);
    }

    private static void drawText(String text, double x, double y, double z, MovingObjectPosition target,
        float partialTicks) {
        var mc = Minecraft.getMinecraft();
        if (!(mc.renderViewEntity instanceof EntityPlayer viewer)) {
            return;
        }

        var px = viewer.prevPosX + (viewer.posX - viewer.prevPosX) * partialTicks;
        var py = viewer.prevPosY + (viewer.posY - viewer.prevPosY) * partialTicks;
        var pz = viewer.prevPosZ + (viewer.posZ - viewer.prevPosZ) * partialTicks;

        // Yaw only, from the block centre, like Thaumcraft's icon.
        var xd = (float) (px - (target.blockX + BLOCK_CENTRE));
        var zd = (float) (pz - (target.blockZ + BLOCK_CENTRE));
        var yaw = (float) Math.toDegrees(Math.atan2(xd, zd));

        var font = mc.fontRenderer;
        var scale = TEXT_HEIGHT / font.FONT_HEIGHT;
        var width = font.getStringWidth(text);

        var lastX = OpenGlHelper.lastBrightnessX;
        var lastY = OpenGlHelper.lastBrightnessY;
        GL11.glPushAttrib(SAVED_STATE);
        GL11.glPushMatrix();
        try {
            GL11.glTranslated(x - px, y - py, z - pz);
            GL11.glRotatef(yaw + 180.0F, 0.0F, 1.0F, 0.0F);
            GL11.glRotatef(180.0F, 0.0F, 0.0F, 1.0F);
            GL11.glScalef(scale, scale, scale);
            applyTextState();

            var left = -width / 2;
            var top = -font.FONT_HEIGHT / 2;
            font.drawString(text, left + 1, top + 1, SHADOW_COLOR);
            font.drawString(text, left, top, TEXT_COLOR);
        } finally {
            GL11.glPopMatrix();
            GL11.glPopAttrib();
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, lastX, lastY);
        }
    }

    /** Drawn on top of everything, unlit and at full brightness. */
    private static void applyTextState() {
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glDepthMask(false);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_BLEND);
        OpenGlHelper.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, FULL_BRIGHT, FULL_BRIGHT);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
    }
}
