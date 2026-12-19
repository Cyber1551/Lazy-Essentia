package com.cyber.lazyessentia;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.item.ItemStack;

import com.cyber.lazyessentia.jar.BlockStackJar;

import thaumcraft.api.ThaumcraftApi;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.research.ResearchCategories;
import thaumcraft.api.research.ResearchItem;
import thaumcraft.api.research.ResearchPage;

/** Thaumonomicon entries in the Alchemy tab. Must run after {@link ModRecipes}. */
public final class ModResearch {

    private static final String CATEGORY = "ALCHEMY";

    private static final int STACKJAR_COLUMN = 6;
    private static final int STACKJAR_ROW = -4;
    private static final int STACKJAR_COMPLEXITY = 1;

    /** The relay tiers share a column, two rows apart. */
    private static final int RELAY_COLUMN = 12;
    private static final int[] RELAY_ROWS = { -2, -4, -6, -8 };
    private static final int[] RELAY_COMPLEXITY = { 2, 2, 3, 3 };
    private static final int RELAY4_WARP = 2;

    private ModResearch() {}

    public static void register() {
        registerStackJar();
        registerRelay1();
        registerRelay2();
        registerRelay3();
        registerRelay4();
    }

    private static void registerStackJar() {
        var key = ModRecipes.RESEARCH_STACKJAR;
        var aspects = new AspectList().add(Aspect.WATER, 3).add(Aspect.CRYSTAL, 3).add(Aspect.ORDER, 3);
        var icon = new ItemStack(ModBlocks.stackJar, 1, BlockStackJar.META_WARDED);

        new ResearchItem(key, CATEGORY, aspects, STACKJAR_COLUMN, STACKJAR_ROW, STACKJAR_COMPLEXITY, icon)
            .setPages(textPage(key, 1), new ResearchPage(ModRecipes.stackJars))
            .setParents("JARLABEL")
            .setParentsHidden(registered("THAUMIUM", "TUBES"))
            .setSecondary()
            .setConcealed()
            .registerResearchItem();
    }

    private static void registerRelay1() {
        var aspects = new AspectList().add(Aspect.WATER, 6)
            .add(Aspect.EXCHANGE, 6)
            .add(Aspect.TRAVEL, 6)
            .add(Aspect.MECHANISM, 3);

        relay(0, aspects).setParents("THAUMATORIUM")
            .setParentsHidden(registered("MIRRORESSENTIA"))
            .setConcealed()
            .registerResearchItem();
    }

    private static void registerRelay2() {
        var aspects = new AspectList().add(Aspect.WATER, 6)
            .add(Aspect.TRAVEL, 6)
            .add(Aspect.MAGIC, 6)
            .add(Aspect.MECHANISM, 3);

        relay(1, aspects).setParents(ModRecipes.RESEARCH_RELAY[0]).setConcealed().setSecondary().registerResearchItem();
    }

    private static void registerRelay3() {
        var aspects = new AspectList().add(Aspect.WATER, 6)
            .add(Aspect.TRAVEL, 9)
            .add(Aspect.SENSES, 6)
            .add(Aspect.MAGIC, 6)
            .add(Aspect.VOID, 3);

        relay(2, aspects).setParents(ModRecipes.RESEARCH_RELAY[1])
            .setParentsHidden(registered("VOIDMETAL"))
            .setConcealed()
            .registerResearchItem();
    }

    private static void registerRelay4() {
        var aspects = new AspectList().add(Aspect.WATER, 6)
            .add(Aspect.TRAVEL, 9)
            .add(Aspect.SENSES, 6)
            .add(Aspect.ELDRITCH, 9)
            .add(Aspect.MAGIC, 6);

        relay(3, aspects).setParents(ModRecipes.RESEARCH_RELAY[2])
            .setParentsHidden(registered("OCULUS"))
            .setConcealed()
            .registerResearchItem();
        ThaumcraftApi.addWarpToResearch(ModRecipes.RESEARCH_RELAY[3], RELAY4_WARP);
    }

    /** A relay tier's entry with its text page and infusion page, not yet registered. */
    private static ResearchItem relay(int tier, AspectList aspects) {
        var key = ModRecipes.RESEARCH_RELAY[tier];
        var icon = new ItemStack(ModBlocks.emitter, 1, tier);

        return new ResearchItem(key, CATEGORY, aspects, RELAY_COLUMN, RELAY_ROWS[tier], RELAY_COMPLEXITY[tier], icon)
            .setPages(textPage(key, 1), new ResearchPage(ModRecipes.emitterInfusions[tier]));
    }

    /**
     * Keeps only research keys that exist. Thaumcraft skips some entries by config (the Essentia Mirror when mirrors
     * are disabled) and refuses a research whose hidden parent was never registered.
     */
    private static String[] registered(String... keys) {
        List<String> found = new ArrayList<>();
        for (var key : keys) {
            if (ResearchCategories.getResearch(key) != null) {
                found.add(key);
            }
        }
        return found.toArray(new String[0]);
    }

    private static ResearchPage textPage(String key, int page) {
        return new ResearchPage(LazyEssentia.MODID + ".research_page." + key + "." + page);
    }
}
