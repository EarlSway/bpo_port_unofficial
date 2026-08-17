package net.bpo_remake.mixins.multithreading;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.chunk.EmptyLevelChunk;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ChunkHolder;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.bpo_remake.api.IServerChunkProvider;
import net.bpo_remake.api.multithreading.ISKDSThread;
import net.minecraft.core.Holder;


@Mixin(value = { ServerChunkCache.class })
public abstract class ServerChunkProviderMixin implements IServerChunkProvider {

	@Final
	@Shadow
	public ServerLevel level;

	@Shadow
	protected abstract ChunkHolder getVisibleChunkIfPresent(long chunkPos); // Replaced func_217213_a

	public ChunkAccess getCustomChunk(long pos) {
		ChunkHolder chunkHolder = this.getVisibleChunkIfPresent(pos);
		if (chunkHolder == null) {
			return null;
		}
		return chunkHolder.getLastAvailable();
	}

	@Inject(method = "getChunk", at = @At(value = "HEAD"), cancellable = true)
	public void getChunk(int chunkX, int chunkZ, ChunkStatus requiredStatus, boolean load,
			CallbackInfoReturnable<ChunkAccess> ci) {
		if (Thread.currentThread() instanceof ISKDSThread) {
			long p = ChunkPos.asLong(chunkX, chunkZ);
			ChunkAccess iChunk = getCustomChunk(p);
			
			if (load && (iChunk == null || !(iChunk instanceof LevelChunk))) {
				var biomeRegistry = level.registryAccess().registryOrThrow(Registries.BIOME);
				Holder<Biome> plainsHolder = biomeRegistry.getHolderOrThrow(Biomes.PLAINS);
				
				iChunk = new EmptyLevelChunk(level, new ChunkPos(chunkX, chunkZ), plainsHolder);
			}
			ci.setReturnValue(iChunk);
		}
	}
}