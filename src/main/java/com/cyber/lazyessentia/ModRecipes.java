package com.cyber.lazyessentia;

import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;

import com.cyber.lazyessentia.endpoint.BlockEssentiaEndpoint;
import com.cyber.lazyessentia.jar.BlockStackJar;

import thaumcraft.api.ThaumcraftApi;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.crafting.IArcaneRecipe;
import thaumcraft.api.crafting.InfusionRecipe;
import thaumcraft.common.config.ConfigBlocks;
import thaumcraft.common.config.ConfigItems;

/** Arcane and infusion recipes, using only Thaumcraft and vanilla items. */
public final class ModRecipes {

    public static final String RESEARCH_STACKJAR = "LE_STACKJAR";
    public static final String[] RESEARCH_RELAY = { "LE_RELAY1", "LE_RELAY2", "LE_RELAY3", "LE_RELAY4" };

    /** Thaumcraft item metadata ({@code ConfigItems.itemResource}). */
    private static final int THAUMIUM = 2;
    private static final int QUICKSILVER = 3;
    private static final int SALIS_MUNDUS = 14;
    private static final int PRIMAL_CHARM = 15;
    private static final int VOID_METAL = 16;
    private static final int VOID_SEED = 17;

    /** Thaumcraft block metadata ({@code ConfigBlocks}). */
    private static final int TUBE = 0;
    private static final int FILTERED_TUBE = 3;
    private static final int BELLOWS = 0;
    private static final int MNEMONIC_MATRIX = 12;
    private static final int ESSENTIA_MIRROR = 6;
    private static final int WARDED_JAR = 0;
    private static final int VOID_JAR = 3;

    /** Thaumcraft item metadata ({@code ConfigItems.itemEldritchObject}). */
    private static final int ELDRITCH_EYE = 0;
    private static final int PRIMORDIAL_PEARL = 3;

    /** Warded, then void. */
    public static final IArcaneRecipe[] stackJars = new IArcaneRecipe[2];

    /** By tier. The receiver has no recipe: a wand converts a placed emitter. */
    public static final InfusionRecipe[] emitterInfusions = new InfusionRecipe[BlockEssentiaEndpoint.TIERS];

    private ModRecipes() {}

    public static void register() {
        var wardedVis = new AspectList().add(Aspect.WATER, 10).add(Aspect.ORDER, 10);
        var voidVis = new AspectList().add(Aspect.WATER, 10).add(Aspect.ORDER, 10).add(Aspect.ENTROPY, 10);
        stackJars[0] = stackJarRecipe(BlockStackJar.META_WARDED, WARDED_JAR, wardedVis);
        stackJars[1] = stackJarRecipe(BlockStackJar.META_VOID, VOID_JAR, voidVis);

        emitterInfusions[0] = emitterTier1();
        emitterInfusions[1] = emitterTier2();
        emitterInfusions[2] = emitterTier3();
        emitterInfusions[3] = emitterTier4();
    }

    /** Tube above and below the jar, Thaumium ingot left and right. */
    private static IArcaneRecipe stackJarRecipe(int resultMeta, int jarMeta, AspectList vis) {
        var result = new ItemStack(ModBlocks.stackJar, 1, resultMeta);
        var tube = new ItemStack(ConfigBlocks.blockTube, 1, TUBE);
        var jar = new ItemStack(ConfigBlocks.blockJar, 1, jarMeta);

        return ThaumcraftApi.addArcaneCraftingRecipe(RESEARCH_STACKJAR, result, vis, " T ", "IJI", " T ", 'T', tube,
            'I', resource(THAUMIUM), 'J', jar);
    }

    private static InfusionRecipe emitterTier1() {
        var centre = new ItemStack(ConfigBlocks.blockMetalDevice, 1, MNEMONIC_MATRIX);
        var essentia = new AspectList().add(Aspect.WATER, 16)
            .add(Aspect.EXCHANGE, 16)
            .add(Aspect.TRAVEL, 16)
            .add(Aspect.MECHANISM, 8)
            .add(Aspect.MOTION, 8);
        var instability = 3;

        return emitterInfusion(0, instability, essentia, centre, mirror(), filteredTube(), filteredTube(),
            resource(THAUMIUM), resource(THAUMIUM), new ItemStack(ConfigBlocks.blockWoodenDevice, 1, BELLOWS));
    }

    private static InfusionRecipe emitterTier2() {
        var centre = emitter(0);
        var essentia = new AspectList().add(Aspect.WATER, 32)
            .add(Aspect.EXCHANGE, 32)
            .add(Aspect.TRAVEL, 32)
            .add(Aspect.MECHANISM, 16)
            .add(Aspect.MAGIC, 16)
            .add(Aspect.MOTION, 16);
        var instability = 5;

        return emitterInfusion(1, instability, essentia, centre, mirror(), new ItemStack(Items.ender_pearl),
            new ItemStack(Items.ender_pearl), resource(QUICKSILVER), resource(QUICKSILVER), resource(SALIS_MUNDUS),
            resource(SALIS_MUNDUS));
    }

    private static InfusionRecipe emitterTier3() {
        var centre = emitter(1);
        var essentia = new AspectList().add(Aspect.WATER, 48)
            .add(Aspect.EXCHANGE, 48)
            .add(Aspect.TRAVEL, 48)
            .add(Aspect.MAGIC, 32)
            .add(Aspect.SENSES, 32)
            .add(Aspect.MOTION, 24);
        var instability = 7;

        return emitterInfusion(2, instability, essentia, centre, mirror(), mirror(), resource(VOID_SEED),
            resource(VOID_SEED), new ItemStack(Items.ender_eye), new ItemStack(Items.ender_eye), resource(SALIS_MUNDUS),
            resource(SALIS_MUNDUS), resource(PRIMAL_CHARM));
    }

    private static InfusionRecipe emitterTier4() {
        var centre = emitter(2);
        var essentia = new AspectList().add(Aspect.WATER, 64)
            .add(Aspect.EXCHANGE, 64)
            .add(Aspect.TRAVEL, 64)
            .add(Aspect.MAGIC, 64)
            .add(Aspect.SENSES, 64)
            .add(Aspect.ELDRITCH, 64)
            .add(Aspect.MOTION, 32);
        var instability = 10;

        return emitterInfusion(3, instability, essentia, centre, new ItemStack(Items.nether_star),
            new ItemStack(ConfigItems.itemEldritchObject, 1, ELDRITCH_EYE),
            new ItemStack(ConfigItems.itemEldritchObject, 1, PRIMORDIAL_PEARL), resource(PRIMAL_CHARM),
            resource(PRIMAL_CHARM), mirror(), mirror(), resource(VOID_METAL), resource(VOID_METAL),
            resource(VOID_METAL), resource(VOID_METAL));
    }

    private static InfusionRecipe emitterInfusion(int tier, int instability, AspectList essentia, ItemStack centre,
        ItemStack... pedestals) {
        return ThaumcraftApi.addInfusionCraftingRecipe(RESEARCH_RELAY[tier], emitter(tier), instability, essentia,
            centre, pedestals);
    }

    private static ItemStack emitter(int tier) {
        return new ItemStack(ModBlocks.emitter, 1, tier);
    }

    private static ItemStack resource(int meta) {
        return new ItemStack(ConfigItems.itemResource, 1, meta);
    }

    private static ItemStack mirror() {
        return new ItemStack(ConfigBlocks.blockMirror, 1, ESSENTIA_MIRROR);
    }

    private static ItemStack filteredTube() {
        return new ItemStack(ConfigBlocks.blockTube, 1, FILTERED_TUBE);
    }
}
