package com.cyber.lazyessentia;

import net.minecraft.item.Item;
import net.minecraftforge.client.MinecraftForgeClient;
import net.minecraftforge.common.MinecraftForge;

import com.cyber.lazyessentia.client.EndpointBlockRenderer;
import com.cyber.lazyessentia.client.EssentiaStreamHandler;
import com.cyber.lazyessentia.client.RangeOutlineHandler;
import com.cyber.lazyessentia.client.StackGogglesHandler;
import com.cyber.lazyessentia.client.StackHighlightHandler;
import com.cyber.lazyessentia.client.StackJarItemRenderer;
import com.cyber.lazyessentia.client.StackJarRenderer;
import com.cyber.lazyessentia.jar.TileStackJar;
import com.cyber.lazyessentia.jar.TileStackJarVoid;

import cpw.mods.fml.client.registry.ClientRegistry;
import cpw.mods.fml.client.registry.RenderingRegistry;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.event.FMLInitializationEvent;

/** Renderers and client event handlers. */
public class ClientProxy extends CommonProxy {

    @Override
    public void init(FMLInitializationEvent event) {
        super.init(event);
        registerRenderers();
        registerEventHandlers();
    }

    private static void registerRenderers() {
        ModBlocks.endpointRenderId = RenderingRegistry.getNextAvailableRenderId();
        RenderingRegistry.registerBlockHandler(new EndpointBlockRenderer(ModBlocks.endpointRenderId));

        var stackJarItem = Item.getItemFromBlock(ModBlocks.stackJar);
        MinecraftForgeClient.registerItemRenderer(stackJarItem, new StackJarItemRenderer());

        var stackJarRenderer = new StackJarRenderer();
        ClientRegistry.bindTileEntitySpecialRenderer(TileStackJar.class, stackJarRenderer);
        ClientRegistry.bindTileEntitySpecialRenderer(TileStackJarVoid.class, stackJarRenderer);
    }

    private static void registerEventHandlers() {
        FMLCommonHandler.instance().bus().register(new EssentiaStreamHandler());
        MinecraftForge.EVENT_BUS.register(new StackHighlightHandler());
        MinecraftForge.EVENT_BUS.register(new StackGogglesHandler());
        MinecraftForge.EVENT_BUS.register(new RangeOutlineHandler());
    }
}
