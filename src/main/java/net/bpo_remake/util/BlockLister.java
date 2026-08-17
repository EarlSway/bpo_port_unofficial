package net.bpo_remake.util;

import net.bpo_remake.BPO_Remake;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.Map;

public class BlockLister {

    public static void dumpAllRegisteredBlocks() {
        File dumpFile = new File("all_registered_blocks.txt");
        
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(dumpFile))) {
            for (ResourceLocation id : BuiltInRegistries.BLOCK.keySet()) {
                writer.write(id.toString());
                writer.newLine();
            }
            BPO_Remake.LOGGER.info("Successfully dumped all blocks to " + dumpFile.getAbsolutePath());
        } catch (IOException e) {
            BPO_Remake.LOGGER.error("Failed to dump registered blocks to file", e);
        }
    }

    public static void dumpAllRegisteredTags() {
        File dumpFile = new File("all_registered_tags.txt");

        try (BufferedWriter writer = new BufferedWriter(new FileWriter(dumpFile))) {
            // Get the block tag registry manager
            var tagRegistry = BuiltInRegistries.BLOCK.getTagNames();

            for (TagKey<Block> tagKey : tagRegistry.toList()) {
                // Formatting as "#namespace:tag_name"
                String tagName = "#" + tagKey.location().toString();
                writer.write("=== TAG: " + tagName + " ===");
                writer.newLine();

                // Get all blocks assigned to this tag
                var optionalHolderSet = BuiltInRegistries.BLOCK.getTag(tagKey);
                if (optionalHolderSet.isPresent()) {
                    for (Holder<Block> blockHolder : optionalHolderSet.get()) {
                        ResourceLocation blockId = BuiltInRegistries.BLOCK.getKey(blockHolder.value());
                        writer.write("  - " + blockId.toString());
                        writer.newLine();
                    }
                }
                writer.newLine();
            }
            BPO_Remake.LOGGER.info("Successfully dumped all block tags to " + dumpFile.getAbsolutePath());
        } catch (IOException e) {
            BPO_Remake.LOGGER.error("Failed to dump registered tags to file", e);
        }
    }
}