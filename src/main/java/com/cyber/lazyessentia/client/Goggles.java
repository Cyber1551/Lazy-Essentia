package com.cyber.lazyessentia.client;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MovingObjectPosition;
import net.minecraftforge.client.event.DrawBlockHighlightEvent;

import thaumcraft.api.IGoggles;

/** The goggles check shared by the overlays that show while sneaking. */
final class Goggles {

    private static final int HELMET_SLOT = 3;

    private Goggles() {}

    /** Whether the player is sneaking with goggles on and looking at a block. */
    static boolean inspecting(DrawBlockHighlightEvent event) {
        var target = event.target;
        var player = event.player;
        return target != null && player != null && player.worldObj != null
            && target.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK && player.isSneaking() && worn(player);
    }

    private static boolean worn(EntityPlayer player) {
        var helmet = player.inventory.armorItemInSlot(HELMET_SLOT);
        return helmet != null && helmet.getItem() instanceof IGoggles goggles
            && goggles.showIngamePopups(helmet, player);
    }
}
