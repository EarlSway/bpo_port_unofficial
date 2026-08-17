package net.bpo_remake.config;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;


import net.minecraftforge.common.ForgeConfigSpec;
import net.bpo_remake.BPO_Remake;

public class Main {

    public final ForgeConfigSpec.ConfigValue<List<String>> dimensionBlacklist;
    public final ForgeConfigSpec.IntValue downCheckLimit, maxQueueLen, maxFallingBlocks, maxCrammedSearchRadius, maxCeilingProof;
    public final ForgeConfigSpec.DoubleValue damageMultiplier, explosionMultiplier;
    public final ForgeConfigSpec.BooleanValue dropDestroyedBlocks, triggerOnStep, explosionFire, debug;
    public final ForgeConfigSpec.IntValue minBlockUpdates, timeoutCutoff;
    
    private static final List<String> DL = new ArrayList<>();


    public Main(ForgeConfigSpec.Builder innerBuilder) {
        Function<String, ForgeConfigSpec.Builder> builder = name -> innerBuilder.translation(BPO_Remake.MOD_ID + ".config." + name);

        innerBuilder.push("General");

        maxFallingBlocks = builder.apply("maxFallingBlocks").comment("Limit for falling entities").defineInRange("maxFallingBlocks", 10000, 100, 10_000);
        maxQueueLen = builder.apply("maxQueueLen").comment("Limit for physics update queue").defineInRange("maxQueueLen", 100_000, 100, 500_000);
        downCheckLimit = builder.apply("downCheckLimit").comment("Limit for support check task chain").defineInRange("downCheckLimit", 1024, -1, 1024);
        maxCrammedSearchRadius = builder.apply("maxCrammedSearchRadius").comment("How far to search for an empty space to turn a Falling Block Entity into a Block during an Explosion").defineInRange("maxCrammedSearchRadius", 16, 1, 24);
        maxCeilingProof = builder.apply("maxCeilingProof").comment("helps with big caves not collapsing").defineInRange("maxCeilingProof", 42, 1, 64);

        damageMultiplier = builder.apply("damageMultiplier").defineInRange("damageMultiplier", 1.0, 0.0, 999999.0);
        explosionMultiplier = builder.apply("explosionMultiplier").defineInRange("explosionMultiplier", 2.0, 0.0, 100.0);

        timeoutCutoff = builder.apply("timeout").comment("Time befor tick's end to stop synchronized tasks (ms)").defineInRange("timeout", 4, 0, 50);
        minBlockUpdates = builder.apply("minBlockUpdates").comment("Minimal block updates per tick").defineInRange("minBlockUpdates", 500, 0, 1_000_000);

        dropDestroyedBlocks = builder.apply("dropDestroyedBlocks").comment("Should smashed blocks drop").define("dropDestroyedBlocks", false);
        triggerOnStep = builder.apply("triggerOnStep").comment("Should player trigger blocks under feet").define("triggerOnStep", true);
        explosionFire = builder.apply("explosionFire").comment("WIP").define("explosionFire", true);

        dimensionBlacklist = builder.apply("dimensionBlacklist").comment("Dimensions without physics").define("dimensionBlacklist", DL);

        debug = builder.apply("debug").comment("UwU").define("debug", false);

        innerBuilder.pop();
    }

    static {
        DL.add("minecraft:the_end");
    }
}