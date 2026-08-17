package net.bpo_remake.util.data;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.LongArrayTag;
import net.bpo_remake.api.IChunkSectionData;
import net.bpo_remake.util.SKDSUtils.Side;


public class ChunkData implements IChunkSectionData {

	public final ChunkSectionAdditionalData sectionData;
	private final Side side;
	private long[] naturalData = new long[0];

	public ChunkData(ChunkSectionAdditionalData sectionData, Side side) {
		this.side = side;
		this.sectionData = sectionData;
	}

	@Override
	public void deserialize(CompoundTag nbt) {
		long[] array = nbt.getLongArray("NaturalGen");
		if (array.length == 64 || array.length == 0) {
			naturalData = array;
		}
	}

	private boolean isEmpty() {
		return naturalData.length == 0;
	}

	@Override
	public void serialize(CompoundTag nbt) {
		LongArrayTag array = new LongArrayTag(naturalData);
		nbt.put("NaturalGen", array);
	}

	//@Override
	//public void onBlockAdded(int x, int y, int z, BlockState newState, BlockState oldState) {
	//	if (sectionData.isFinished() && newState != oldState) {
	//		setNatural(x, y, z, false);
	//	}
	//}

	private int getIndex(int x, int y, int z) {
		int n = (x & 15) + ((y & 15) << 4) + ((z & 15) << 8);
		return n;
	}

	public boolean isNatural(int x, int y, int z) {
		if (isEmpty()) {
			return true;
		}
		int n = getIndex(x, y, z);
		long l = naturalData[n / 64];
		long a = 1L << (n & 63);
		boolean b = (l & a) == 0;		
		//System.out.println(y + " " + b);	
		return b;
	}

	public void setNatural(int x, int y, int z, boolean value) {
		int n = getIndex(x, y, z);
		long a = 1L << (n & 63);
		if (value) {
			if (!isEmpty()) {
				naturalData[n / 64] &= ~a;
			}
		} else {
			if (isEmpty()) {
				naturalData = new long[64];
			}
			naturalData[n / 64] |= a;		
		}
	}

	@Override
	public Side getSide() {
		return side;
	}

	@Override
	public int getSize() {
		return 0;
	}
	
}
