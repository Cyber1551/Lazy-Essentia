package com.cyber.lazyessentia;

import java.io.File;

import net.minecraftforge.common.config.Configuration;

import com.cyber.lazyessentia.jar.StackRun;

/** The config file. Every value is read once at pre-init. */
public final class Config {

    private static final String CATEGORY_TIERS = "tiers";
    private static final String CATEGORY_EMITTER = "emitter";
    private static final String CATEGORY_RECEIVER = "receiver";
    private static final String CATEGORY_JARS = "jars";

    private static final int TIER_COUNT = 4;
    private static final int MIN_RANGE = 1;
    /** The receiver's search visits every block in its box, and trail packets send offsets as bytes. */
    private static final int MAX_RANGE = 32;
    private static final int[] DEFAULT_RANGES = { 8, 12, 16, 20 };

    private static final int MAX_INTERVAL = 1200;
    private static final int MAX_TRANSFER_AMOUNT = 64;
    private static final int MAX_RESERVE = 32;
    private static final int MAX_RELEASE_TICKS = 72000;
    private static final int MAX_STACK_HEIGHT = 256;

    private static int[] tierRanges = DEFAULT_RANGES.clone();

    public static int emitterInterval = 5;
    public static int emitterTransferAmount = 1;
    public static int emitterReserve = 1;
    public static int emitterReserveReleaseTicks = 100;
    public static boolean emitterFillUnlabelled = true;
    public static String[] emitterDenyList = new String[0];

    public static int receiverInterval = 5;
    public static String[] receiverDenyList = new String[0];

    private Config() {}

    public static void synchronizeConfiguration(File configFile) {
        var configuration = new Configuration(configFile);

        loadTiers(configuration);
        loadEmitter(configuration);
        loadReceiver(configuration);
        loadJars(configuration);

        if (configuration.hasChanged()) {
            configuration.save();
        }
    }

    private static void loadTiers(Configuration configuration) {
        var comment = "Range in blocks for tiers I to IV, used by both the Essentia Emitter and the Essentia Receiver. "
            + "Exactly 4 entries, each " + MIN_RANGE + " to " + MAX_RANGE + ".";
        var ranges = configuration.get(CATEGORY_TIERS, "tierRanges", DEFAULT_RANGES, comment);

        tierRanges = validateRanges(ranges.getIntList());
        ranges.set(tierRanges);
    }

    private static void loadEmitter(Configuration configuration) {
        var emitter = new Category(configuration, CATEGORY_EMITTER);

        var interval = emitter.getInt("emitterInterval", emitterInterval, 1, MAX_INTERVAL,
            "Ticks between emitter passes.");

        var transferAmount = emitter.getInt("emitterTransferAmount", emitterTransferAmount, 1, MAX_TRANSFER_AMOUNT,
            "Essentia moved from each alembic, or of each aspect of another machine, per pass.");

        var reserve = emitter.getInt("emitterReserve", emitterReserve, 0, MAX_RESERVE,
            "Essentia left in each alembic while more of that aspect is coming from the furnace. "
                + "Keeps the furnace feeding every alembic.");

        var holdTicks = emitter.getInt("emitterReserveReleaseTicks", emitterReserveReleaseTicks, 0, MAX_RELEASE_TICKS,
            "Ticks after the furnace last held an aspect before the reserve of that aspect is sent too.");

        var fillUnlabelled = emitter.getBoolean("emitterFillUnlabelled", emitterFillUnlabelled,
            "Whether the emitter fills unlabelled containers (priority tiers 4 to 7) as well as labelled jars.");

        var denyList = emitter.getStringList("emitterDenyList", emitterDenyList,
            "Tile entity class names the emitter never attaches to, in addition to tubes, jars, the Essentia "
                + "Reservoir, essentia mirrors and Lazy Essentia's own blocks. Fully qualified; subclasses match too.");

        emitterInterval = interval;
        emitterTransferAmount = transferAmount;
        emitterReserve = reserve;
        emitterReserveReleaseTicks = holdTicks;
        emitterFillUnlabelled = fillUnlabelled;
        emitterDenyList = denyList;
    }

    private static void loadReceiver(Configuration configuration) {
        var receiver = new Category(configuration, CATEGORY_RECEIVER);

        var interval = receiver.getInt("receiverInterval", receiverInterval, 1, MAX_INTERVAL,
            "Ticks between receiver pulls.");

        var denyList = receiver.getStringList("receiverDenyList", receiverDenyList,
            "Tile entity class names the receiver never feeds, in addition to tubes, jars, the Essentia Reservoir, "
                + "essentia mirrors and Lazy Essentia's own blocks. Fully qualified; subclasses match too.");

        receiverInterval = interval;
        receiverDenyList = denyList;
    }

    private static void loadJars(Configuration configuration) {
        var jars = new Category(configuration, CATEGORY_JARS);

        var maxStackHeight = jars.getInt("maxStackHeight", StackRun.DEFAULT_MAX_HEIGHT, 0, MAX_STACK_HEIGHT,
            "Most stack jars that join into one stack. A jar placed over the cap starts a new stack on top; "
                + "placing is never blocked. 0 means no cap.");

        StackRun.setMaxHeight(maxStackHeight);
    }

    private static int[] validateRanges(int[] values) {
        if (values == null || values.length != TIER_COUNT) {
            LazyEssentia.LOG.warn("tierRanges must have exactly {} entries; using the defaults {}, {}, {}, {}",
                TIER_COUNT, DEFAULT_RANGES[0], DEFAULT_RANGES[1], DEFAULT_RANGES[2], DEFAULT_RANGES[3]);
            return DEFAULT_RANGES.clone();
        }

        var clamped = new int[TIER_COUNT];
        for (int i = 0; i < TIER_COUNT; i++) {
            clamped[i] = Math.max(MIN_RANGE, Math.min(MAX_RANGE, values[i]));
            if (clamped[i] != values[i]) {
                LazyEssentia.LOG.warn("tierRanges entry {} was {}; clamped to {}", i + 1, values[i], clamped[i]);
            }
        }
        return clamped;
    }

    public static int rangeForTier(int tier) {
        return tierRanges[Math.max(0, Math.min(TIER_COUNT - 1, tier))];
    }

    /** One category of the file, so each property reads as key, default, range and comment. */
    private static final class Category {

        private final Configuration configuration;
        private final String name;

        Category(Configuration configuration, String name) {
            this.configuration = configuration;
            this.name = name;
        }

        int getInt(String key, int defaultValue, int min, int max, String comment) {
            return configuration.getInt(key, name, defaultValue, min, max, comment);
        }

        boolean getBoolean(String key, boolean defaultValue, String comment) {
            return configuration.getBoolean(key, name, defaultValue, comment);
        }

        String[] getStringList(String key, String[] defaultValue, String comment) {
            return configuration.getStringList(key, name, defaultValue, comment);
        }
    }
}
