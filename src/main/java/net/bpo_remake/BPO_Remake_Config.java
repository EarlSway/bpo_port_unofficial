package net.bpo_remake;

import java.io.File;
import org.apache.commons.lang3.tuple.Pair;

import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig.Type;
import net.bpo_remake.config.Main;
import net.bpo_remake.config.MainCash;

public class BPO_Remake_Config {

    public static MainCash MAIN;

    public static final Main COMMON;
    private static final ForgeConfigSpec SPEC;


    public static final int SLIDESTEPS = 5;
    public static final int MAX_FLUID_LEVEL = 8;

    static {
        Pair<Main, ForgeConfigSpec> cm = new ForgeConfigSpec.Builder().configure(Main::new);
        COMMON = cm.getLeft();
        SPEC = cm.getRight();
        
    }

    public static Main getCommon() {
        return COMMON;
    }

    public static void cash() {
        MAIN = new MainCash(COMMON);
    }

    public static void init() {    
        // All configuration now drops into a single clean folder
        File dir = new File("config/" + BPO_Remake.MOD_ID);     
        if (!dir.exists()) {
            dir.mkdir();
        }
        ModLoadingContext.get().registerConfig(Type.COMMON, SPEC, BPO_Remake.MOD_ID + "/main.toml");
    }
}