package net.bpo_remake.util.pars;

import static net.bpo_remake.BPO_Remake.LOGGER;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import net.minecraft.world.level.block.Block;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraftforge.registries.ForgeRegistries;
import net.bpo_remake.BPO_Remake;
import net.bpo_remake.blockphysics.BlockPhysicsData;
import net.bpo_remake.util.BFUtils.ParsGroup;
import net.bpo_remake.api.IBlockExtended;
import net.bpo_remake.api.IJsonConfigUnit;
import net.minecraft.server.packs.resources.Resource;
import net.bpo_remake.util.CustomBlockPars;
import net.bpo_remake.util.configs.UniversalJsonReader;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import java.io.InputStream;


public class JCRUPhys implements IJsonConfigUnit {

	// JsonConfigReadingUnit
	public static final JCRUPhys INSTANCE = new JCRUPhys();

	private boolean clear = true;

	public static void applyBlockPhysicsPars(ParsGroup<BlockPhysicsData> BG) {
		for (Block b : BG.blocks) {
			CustomBlockPars pars = ((IBlockExtended) b).getCustomBlockPars();
			pars.put(BG.param);
		}
	}

	@Override
	public String getPath() {
		return "config/" + BPO_Remake.MOD_ID;
	}

	@Override
	public String getName() {
		return "blockphysics";
	}

	@Override
	public String getJarPath() {
		return BPO_Remake.MOD_ID + "/special";
	}

	@Override
	public String getFormat() {
		return "json";
	}

	@Override
	public boolean apply(JsonObject jo) {

		List<ParsGroup<BlockPhysicsData>> list = new ArrayList<>();

		for (Map.Entry<String, JsonElement> e : jo.entrySet()) {
			String key = e.getKey();
			ParsGroup<BlockPhysicsData> group = null;
			try {
				group = BlockPhysicsData.readFromJson(e.getValue(), key);
			} catch (Exception ex) {
				LOGGER.error(ex);
			}
			if (group != null) {
				list.add(group);
			}
		}
		if (list.isEmpty()) {
			return false;
		}

		long t0 = System.currentTimeMillis();
		if (clear) {
			LOGGER.info("Cleaning old blockphysics config data...");
			ForgeRegistries.BLOCKS.getValues().forEach(block -> {
				((IBlockExtended) block).getCustomBlockPars().clear(BlockPhysicsData.class);
			});
		}
		LOGGER.info("Reading blockphysics configs...");
		for (ParsGroup<BlockPhysicsData> pg : list) {			
			applyBlockPhysicsPars(pg);
			//System.out.println(pg.param.name);
		}
		LOGGER.info("Configs reloaded in " + (System.currentTimeMillis() - t0) + "ms");

		return true;
	}

	public static void loadFromConfig() {
		INSTANCE.clear = true;
		UniversalJsonReader.read(INSTANCE);
	}



	public static void loadFromData() {
		if (Minecraft.getInstance() != null) {
			loadFromData(Minecraft.getInstance().getResourceManager());
		}
	}

	public static void loadFromData(ResourceManager resourceManager) {
		INSTANCE.clear = false;
		if (resourceManager == null) return;

		Map<ResourceLocation, Resource> resources = resourceManager.listResources(
			"bpodata", 
			location -> location.getPath().endsWith("blockphysics.json")
		);

		resources.forEach((rl, resource) -> {
			try (InputStream stream = resource.open()) {
				if (!UniversalJsonReader.readResource(INSTANCE, stream)) {
					LOGGER.error("Error reading BPO data at " + rl);
				}
			} catch (IOException e) {
				LOGGER.error("Error loading BPO resource at " + rl, e);
			}
		});
	}

}