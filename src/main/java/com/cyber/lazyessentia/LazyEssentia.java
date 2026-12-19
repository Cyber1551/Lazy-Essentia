package com.cyber.lazyessentia;

import net.minecraft.creativetab.CreativeTabs;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.SidedProxy;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;

@Mod(
    modid = LazyEssentia.MODID,
    version = Tags.VERSION,
    name = "Lazy Essentia",
    acceptedMinecraftVersions = "[1.7.10]",
    dependencies = "required-after:Thaumcraft")
public class LazyEssentia {

    public static final String MODID = "lazyessentia";

    public static final Logger LOG = LogManager.getLogger(MODID);
    public static final CreativeTabs TAB = new LazyEssentiaTab();

    @SidedProxy(clientSide = "com.cyber.lazyessentia.ClientProxy", serverSide = "com.cyber.lazyessentia.CommonProxy")
    public static CommonProxy proxy;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        proxy.preInit(event);
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        proxy.init(event);
    }

    @Mod.EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        proxy.postInit(event);
    }
}
