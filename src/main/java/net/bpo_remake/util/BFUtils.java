package net.bpo_remake.util;

import static net.bpo_remake.BPO_Remake.LOGGER;
import java.util.HashSet;
import java.util.Set;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.phys.AABB;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkSource;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.tags.ITag;
import net.bpo_remake.BPO_Remake_Config;
import net.bpo_remake.blockphysics.BlockPhysicsData;
import net.bpo_remake.blockphysics.FeatureContainer;
import net.bpo_remake.blockphysics.WWS;
import net.bpo_remake.util.data.ChunkData;
import net.bpo_remake.api.IBlockExtended;
import net.bpo_remake.api.IServerChunkProvider;
import net.bpo_remake.util.data.ChunkSectionAdditionalData;

public class BFUtils {

	public static boolean occupyPos(WWS wws, BlockPos pos) {
		if (!wws.collisionMap.getBoxesExeptE(null, new AABB(pos).deflate(1E-7D).inflate(0, 1, 0)).isEmpty()) {
			//System.out.println("kjklj");
			//WWS.pushDelaydedTask(new BFTask(wws, pos, Type.NEIGHBOR), 20);
			return false;
		}
		return wws.collisionMap.addBox(pos, 2);
		// return false;
	}

	public static VoxelShape VoxelShapeFilter(VoxelShape shape) {
		if (shape.isEmpty()) {
			return shape;
		}
		Vec3 vpos = shape.bounds().getCenter();
		VoxelShape shape2 = Shapes.block().move(Math.floor(vpos.x), Math.floor(vpos.y),
				Math.floor(vpos.z));
		return shape2;
	}

	public static FeatureContainer getFeatures(Block b) {
		CustomBlockPars cbp = ((IBlockExtended) b).getCustomBlockPars();
		FeatureContainer fe = cbp.get(FeatureContainer.class);
		return fe == null ? FeatureContainer.EMPTY : fe;
	}

	public static BlockPhysicsData getParam(Block b, BlockPos pos, Level world) {
		if (b.defaultBlockState().isAir()) {
			return BlockPhysicsData.DEFAULT_AIR;
		}
		CustomBlockPars cbp = ((IBlockExtended) b).getCustomBlockPars();
		BlockPhysicsData par = cbp.get(BlockPhysicsData.class);
		if (par == null) {
			boolean empty = b.defaultBlockState().getCollisionShape(world, pos).isEmpty();
			@SuppressWarnings("deprecation")
			float res = b.getExplosionResistance();
			par = new BlockPhysicsData(b, empty, res);
			cbp.put(par);
		} else if (par.getNatural() != null && !world.isClientSide) {
			long lpos = ChunkPos.asLong(pos.getX() >> 4, pos.getZ() >> 4);
			ChunkSource prov = world.getChunkSource();
			ChunkAccess iChunk = ((IServerChunkProvider) prov).getCustomChunk(lpos);
			if (iChunk instanceof LevelChunk) {
				LevelChunk chunk = (LevelChunk) iChunk;
				if (chunk != null && !chunk.isEmpty()) {
					ChunkData data = ChunkSectionAdditionalData.getTyped(chunk, pos.getY() >> 4, ChunkData.class);
					if (data != null) {
						if (data.isNatural(pos.getX(), pos.getY(), pos.getZ())) {
							//System.out.println("x");
							return par.getNatural();
						}
					}
				}
			}
		} else if (par.getDimOver() != null) {
			String worldName = world.dimension().location().toString();
			BlockPhysicsData worldPar = par.getDimOver().get(worldName);
			if (worldPar != null) {
				//System.out.println(worldPar);
				return worldPar;
			}
		}
		return par;
	}

	public static boolean isAir(Block b) {
		return b.defaultBlockState().isAir();
	}

	public static boolean isAir(BlockState bs) {
		return bs.isAir();
	}

	//public static ConversionPars getConvParam(Block b) {
	//	if (b instanceof AirBlock) {
	//		return ConversionPars.EMPTY;
	//	}
	//	CustomBlockPars cbp = ((IBlockExtended) b).getCustomBlockPars();
	//	ConversionPars par = cbp.get(ConversionPars.class);
	//	if (par == null) {
	//		par = ConversionPars.EMPTY;
	//	}
	//	return par;
	//}

	public static Set<BlockPos> getBlockPoses(AABB aabb) {
		int x0 = (int) Math.floor(aabb.minX + 1E-4);
		int y0 = (int) Math.floor(aabb.minY + 1E-4);
		int z0 = (int) Math.floor(aabb.minZ + 1E-4);

		int x2 = (int) Math.floor(aabb.maxX - 1E-4);
		int y2 = (int) Math.floor(aabb.maxY - 1E-4);
		int z2 = (int) Math.floor(aabb.maxZ - 1E-4);

		Set<BlockPos> set = new HashSet<>();
		for (int x = x0; x <= x2; x++) {
			for (int y = y0; y <= y2; y++) {
				for (int z = z0; z <= z2; z++) {
					set.add(new BlockPos(x, y, z));
				}
			}
		}
		return set;
	}

	public static Set<Block> getBlocksFromString(Set<String> list) {
		Set<Block> blocks = new HashSet<>();
		for (String id : list) {
			if (id.charAt(0) == '#') {
				id = id.substring(1);
				ResourceLocation tagLoc = ResourceLocation.tryParse(id);
				if (tagLoc == null) {
					if (BPO_Remake_Config.MAIN.debug) {
						LOGGER.error("Invalid tag identifier format: \"" + id + "\"");
					}
					continue;
				}
				TagKey<Block> tagKey = BlockTags.create(tagLoc);
				ITag<Block> tag = ForgeRegistries.BLOCKS.tags().getTag(tagKey);
				if (tag.isEmpty()) {
					if (BPO_Remake_Config.MAIN.debug) {
						LOGGER.error("Block tag \"" + id + "\" does not exist or is empty!");
					}
					continue;
				}
				tag.stream().forEach(blocks::add);
				continue;
			}
			ResourceLocation blockLoc = ResourceLocation.tryParse(id);
			if (blockLoc != null) {
				Block block = ForgeRegistries.BLOCKS.getValue(blockLoc);
				if (block != null && block != Blocks.AIR) {
					blocks.add(block);
					continue;
				}
			}
			if (BPO_Remake_Config.MAIN.debug) {
				LOGGER.error("Block \"" + id + "\" does not exist!");
			}
		}
		return blocks;
	}

	public static Set<Block> getBlocksFromJA(JsonArray arr) {
		Set<Block> blocks = new HashSet<>();
		for (JsonElement je : arr) {
			String id = je.getAsString();
			if (id.charAt(0) == '#') {
				id = id.substring(1);
				ResourceLocation tagLoc = ResourceLocation.tryParse(id);
				if (tagLoc == null) {
					if (BPO_Remake_Config.MAIN.debug) {
						LOGGER.error("Invalid tag identifier format: \"" + id + "\"");
					}
					continue;
				}
				TagKey<Block> tagKey = BlockTags.create(tagLoc);
				ITag<Block> tag = ForgeRegistries.BLOCKS.tags().getTag(tagKey);
				if (tag.isEmpty()) {
					LOGGER.error("Block tag \"" + id + "\" does not exist or is empty!");
					continue;
				}
				tag.stream().forEach(blocks::add);
				continue;
			}
			ResourceLocation blockLoc = ResourceLocation.tryParse(id);
			if (blockLoc != null) {
				Block block = ForgeRegistries.BLOCKS.getValue(blockLoc);
				if (block != null && block != Blocks.AIR) {
					blocks.add(block);
					continue;
				}
			}
			if (BPO_Remake_Config.MAIN.debug) {
				LOGGER.error("Block \"" + id + "\" does not exist!");
			}
		}
		return blocks;
	}

	public static class ParsGroup<A> {
		public final Set<Block> blocks;
		public final A param;

		public ParsGroup(A p, Set<Block> blockList) {
			param = p;
			blocks = blockList;
		}
	}
}