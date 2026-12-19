package com.cyber.lazyessentia;

import net.minecraft.block.Block;

import com.cyber.lazyessentia.emitter.BlockEssentiaEmitter;
import com.cyber.lazyessentia.emitter.TileEssentiaEmitter;
import com.cyber.lazyessentia.endpoint.ItemBlockEndpoint;
import com.cyber.lazyessentia.jar.BlockStackJar;
import com.cyber.lazyessentia.jar.ItemBlockStackJar;
import com.cyber.lazyessentia.jar.TileStackJar;
import com.cyber.lazyessentia.jar.TileStackJarVoid;
import com.cyber.lazyessentia.receiver.BlockEssentiaReceiver;
import com.cyber.lazyessentia.receiver.TileEssentiaReceiver;

import cpw.mods.fml.common.registry.GameRegistry;

/** Block, item and tile registration. */
public final class ModBlocks {

    /** Registry names: changing them breaks existing worlds. */
    public static final String STACK_JAR = "stack_jar";
    public static final String EMITTER = "essentia_emitter";
    public static final String RECEIVER = "essentia_receiver";

    public static Block stackJar;
    public static Block emitter;
    public static Block receiver;

    /** Assigned on the client. */
    public static int endpointRenderId = -1;

    private ModBlocks() {}

    public static void register() {
        stackJar = new BlockStackJar();
        emitter = new BlockEssentiaEmitter();
        receiver = new BlockEssentiaReceiver();

        GameRegistry.registerBlock(stackJar, ItemBlockStackJar.class, STACK_JAR);
        GameRegistry.registerBlock(emitter, ItemBlockEndpoint.class, EMITTER);
        GameRegistry.registerBlock(receiver, ItemBlockEndpoint.class, RECEIVER);

        GameRegistry.registerTileEntity(TileStackJar.class, tileId(STACK_JAR));
        GameRegistry.registerTileEntity(TileStackJarVoid.class, tileId(STACK_JAR + "_void"));
        GameRegistry.registerTileEntity(TileEssentiaEmitter.class, tileId(EMITTER));
        GameRegistry.registerTileEntity(TileEssentiaReceiver.class, tileId(RECEIVER));
    }

    private static String tileId(String name) {
        return LazyEssentia.MODID + ":" + name;
    }
}
