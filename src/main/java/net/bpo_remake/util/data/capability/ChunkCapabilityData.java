package net.bpo_remake.util.data.capability;

import java.util.Arrays;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.common.util.LazyOptional;
import net.bpo_remake.api.IChunkData;
import net.bpo_remake.util.Class2InstanceMap;
import net.bpo_remake.util.SKDSUtils;
import net.bpo_remake.util.SKDSUtils.Side;
import net.bpo_remake.util.data.ChunkSectionAdditionalData;
import net.bpo_remake.util.interfaces.IChunkSectionExtended;
import net.minecraft.core.Registry;

public class ChunkCapabilityData implements ICapabilitySerializable<CompoundTag> {

	private static RegEntry[] REGISTER = {};

	public final LevelChunk chunk;

	private final ChunkSectionAdditionalData[] data;

	private final Class2InstanceMap<IChunkData> DATA = new Class2InstanceMap<>();

	public ChunkCapabilityData(LevelChunk chunk) {
		this.chunk = chunk;
		this.data = new ChunkSectionAdditionalData[chunk.getSections().length];
		Level w = chunk.getLevel();
		if (!w.isClientSide) {
			createDefault();
		}
		for (RegEntry entry : REGISTER) {
			if (entry.side == Side.BOTH || (entry.side == Side.SERVER && !w.isClientSide) || (entry.side == Side.CLIENT && w.isClientSide)) {
				IChunkData dat = entry.sup.sypply(this, entry.side);
				if (dat != null) {
					DATA.put(dat);
				}
			}
		}
	}

	public void onUnload() {
		for (ChunkSectionAdditionalData c : data) {
			if (c != null) {
				c.onUnload();
			}
		}
		DATA.iterate(d -> d.onUnload());
	}

	private void createDefault() {
		LevelChunkSection[] sections = chunk.getSections();
		for (int i = 0; i < data.length; i++) {
			if (sections[i] != null) {
				data[i] = getCSAD(i, true);
			}
		}
	}

	public void write(FriendlyByteBuf buffer) {
		for (int i = 0; i < data.length; i++) {
			if (data[i] != null) {
				buffer.writeByte(0x11);
				data[i].write(buffer);
			} else {
				buffer.writeByte(0x22);
			}
		}
		DATA.iterate(d -> d.write(buffer));
	}

	public int getSize() {
		int i = data.length;
		for (ChunkSectionAdditionalData d : data) {
			if (d != null) {
				i += d.getSize();
			}
		}
		AtomicInteger ai = new AtomicInteger(i);
		DATA.iterate(d -> ai.addAndGet(d.getSize()));
		return ai.get();
	}

	@OnlyIn(Dist.CLIENT)
	public void read(FriendlyByteBuf buffer) {
		for (int i = 0; i < data.length; i++) {
			if (buffer.readByte() == 0x11) {
				ChunkSectionAdditionalData csad = getCSAD(i, true);
				if (csad != null) {
					csad.read(buffer);
				}
			}
		}		
		DATA.iterate(d -> d.read(buffer));
	}

	@Override
	public CompoundTag serializeNBT() {
		CompoundTag nbt = new CompoundTag();
		for (int i = 0; i < data.length; i++) {
			if (data[i] != null) {
				CompoundTag nbt2 = new CompoundTag();
				data[i].serialize(nbt2);
				nbt.put(Integer.toString(i), nbt2);
			}
		}
		DATA.iterate(d -> d.serialize(nbt));
		return nbt;
	}

	@Override
	public void deserializeNBT(CompoundTag nbt) {
		for (int i = 0; i < data.length; i++) {
			CompoundTag nbt2 = nbt.getCompound(Integer.toString(i));
			if (!nbt2.isEmpty()) {
				ChunkSectionAdditionalData csad = getCSAD(i, true);
				if (csad != null) {
					csad.deserialize(nbt2);
				}
			}
		}
		DATA.iterate(d -> d.deserialize(nbt));
	}

	public ChunkSectionAdditionalData getCSAD(int sectionYOrIndex, boolean create) {
		int index = sectionYOrIndex;

		// If index is out of bounds or negative (e.g. Section Y -4 to -1), convert Section Y to Section Index
		if (index < 0 || index >= chunk.getSections().length) {
			index = chunk.getSectionIndexFromSectionY(sectionYOrIndex);
		}

		// Bounds check to avoid crashing if coordinates fall outside the world limits
		if (index < 0 || index >= chunk.getSections().length) {
			return null;
		}

		LevelChunkSection[] sections = chunk.getSections();
		
		if (sections[index] == null && create) {
			// Fetch the Biome Registry from the chunk's level
			Registry<Biome> biomeRegistry = chunk.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
			
			// Construct new LevelChunkSection for 1.20.1
			sections[index] = new LevelChunkSection(biomeRegistry);
		}
		
		if (data[index] == null && create) {
			data[index] = new ChunkSectionAdditionalData(chunk, index);
			IChunkSectionExtended.setData(data[index], sections[index]);
		}
		
		return data[index];
	}

	public int getCSADSize() {
		return data.length;
	}

	public <T extends IChunkData> IChunkData getCData(Class<T> type) {
		return DATA.get(type);
	}

	@Override
	public <T> LazyOptional<T> getCapability(Capability<T> cap, Direction side) {
		if (cap == ChunkCapability.CAPABILITY) {
			return LazyOptional.of(() -> this).cast();
		}
		return LazyOptional.empty();
	}

	public static Optional<ChunkCapabilityData> getCap(LevelChunk chunk) {
		return chunk.getCapability(ChunkCapability.CAPABILITY).resolve();
	}

	public static boolean apply(LevelChunk chunk, Consumer<ChunkCapabilityData> cons) {
		Optional<ChunkCapabilityData> op = getCap(chunk);
		if (op.isPresent()) {
			cons.accept(op.get());
			return true;
		}
		return false;
	}
	
	public static void register(IChunkDataSupplyer func, SKDSUtils.Side side) {
		RegEntry entry = new RegEntry(func, side);
		REGISTER = Arrays.copyOf(REGISTER, REGISTER.length + 1);
		REGISTER[REGISTER.length - 1] = entry;
	}

	private static class RegEntry {
		public final SKDSUtils.Side side;
		public final IChunkDataSupplyer sup;

		RegEntry(IChunkDataSupplyer func, SKDSUtils.Side side) {
			this.side = side;
			this.sup = func;
		}

	}

	public interface IChunkDataSupplyer {
		public IChunkData sypply(ChunkCapabilityData cap, SKDSUtils.Side side);
	}
}
