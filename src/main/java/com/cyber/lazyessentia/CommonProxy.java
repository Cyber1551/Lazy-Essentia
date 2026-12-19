package com.cyber.lazyessentia;

import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;

/** Registration that runs on both sides; {@link ClientProxy} adds the client parts. */
public class CommonProxy {

    public void preInit(FMLPreInitializationEvent event) {
        Config.synchronizeConfiguration(event.getSuggestedConfigurationFile());

        ModBlocks.register();
    }

    public void init(FMLInitializationEvent event) {}

    /** Recipes and research go last so every Thaumcraft entry they refer to exists. */
    public void postInit(FMLPostInitializationEvent event) {
        ModRecipes.register();
        ModResearch.register();
    }
}
