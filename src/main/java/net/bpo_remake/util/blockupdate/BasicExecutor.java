package net.bpo_remake.util.blockupdate;

import java.util.HashSet;
import java.util.Set;

import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.bpo_remake.api.IWWS;
import net.bpo_remake.multithreading.TurboLevelEditor;
import net.bpo_remake.multithreading.TurboLevelReader;

public abstract class BasicExecutor implements Runnable {

	protected final TurboLevelReader reader;
	protected final TurboLevelEditor editor;

	protected final BlockState nullreturnstate = Blocks.BARRIER.defaultBlockState();
	protected final Level w;
	protected final IWWS owner;
	protected Set<BlockPos> banPoses = new HashSet<>();
	protected boolean cancel = false;

	protected BasicExecutor(Level w, IWWS owner) {
		this.reader = new TurboLevelReader(w);
		this.editor = new TurboLevelEditor(reader, this::applyAction);
		this.owner = owner;
		this.w = w;
	}

	protected abstract void applyAction(BlockPos pos, BlockState newState, BlockState oldState, Level w);

	protected BlockState setState(BlockPos pos, BlockState newState) {

		BlockState oldState = setFinBlockState(pos, newState);
		if (oldState != null) {
			applyAction(pos, newState, oldState, w);

		}
		return oldState;
	}

	protected ChunkAccess getIChunk(int blockX, int blockZ) {
		return reader.getIChunk(blockX, blockZ);
	}

	protected ChunkAccess getIChunk(BlockPos pos) {
		return reader.getIChunk(pos.getX(), pos.getZ());
	}

	protected LevelChunk getChunk(BlockPos pos) {
		return reader.getChunk(pos);
	}

	protected BlockState getBlockState(BlockPos pos) {
		return reader.getBlockState(pos);
	}

	@Deprecated
	protected BlockState setFinBlockState(BlockPos pos, BlockState state) {
		return editor.setMaskedBlockState(pos, state);
	}

	protected boolean isAir(BlockState statex) {
		return statex.isAir();
	}

	// ============== ENTITY ================= //

	protected BlockEntity getBlockEntity(BlockPos pos) {
		if (reader == null) return null;
		return reader.getBlockEntity(pos);
	}

	protected void addEntity(Entity e) {
		BlockUpdataer.addEntity(e);
	}

	// ==============================
	public static Direction dirFromVec(BlockPos pos1, BlockPos pos2) {
		return Direction.getNearest(pos2.getX() - pos1.getX(), pos2.getY() - pos1.getY(),
				pos2.getZ() - pos1.getZ());
	}
}