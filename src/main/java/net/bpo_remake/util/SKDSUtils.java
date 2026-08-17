package net.bpo_remake.util;

import java.util.Optional;

import com.google.common.collect.ImmutableMap;

import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.StateHolder;
import net.minecraftforge.registries.ForgeRegistries;
import net.bpo_remake.BPO_Remake;

public class SKDSUtils {

	private static final long[] BITS = new long[64];

	public static byte getByteBit(int i) {
		return (byte) BITS[i];
	}

	public static int getIntBit(int i) {
		return (int) BITS[i];
	}

	public static long getLingBit(int i) {
		return BITS[i];
	}

	public static FluidState readFluidState(CompoundTag tag) {
		if (!tag.contains("Name", 8)) {
			return Fluids.EMPTY.defaultFluidState();//	defaultBlockState();
		} else {
			Fluid fluid = ForgeRegistries.FLUIDS.getValue(new ResourceLocation(tag.getString("Name")));
			FluidState fluidState = fluid.defaultFluidState();
			if (tag.contains("Properties", 10)) {
				CompoundTag compoundnbt = tag.getCompound("Properties");
				StateDefinition<Fluid, FluidState> statecontainer = fluid.getStateDefinition();

				for (String s : compoundnbt.getAllKeys()) {
					Property<?> property = statecontainer.getProperty(s);
					if (property != null) {
						fluidState = setValueHelper(fluidState, property, s, compoundnbt, tag);
					}
				}
			}

			return fluidState;
		}
	}

	public static CompoundTag writeFluidState(FluidState fs) {
		CompoundTag compoundnbt = new CompoundTag();
		compoundnbt.putString("Name", ForgeRegistries.FLUIDS.getKey(fs.getType()).toString());//  getFluid()).toString());
		ImmutableMap<Property<?>, Comparable<?>> immutablemap = fs.getValues();
		if (!immutablemap.isEmpty()) {
			CompoundTag compoundnbt1 = new CompoundTag();

			for (ImmutableMap.Entry<Property<?>, Comparable<?>> entry : immutablemap.entrySet()) {
				Property<?> property = entry.getKey();
				compoundnbt1.putString(property.getName(), getName(property, entry.getValue()));
			}
			compoundnbt.put("Properties", compoundnbt1);
		}
		return compoundnbt;
	}

	@SuppressWarnings("unchecked")
	private static <T extends Comparable<T>> String getName(Property<T> p, Comparable<?> c) {
		return p.getName((T) c);
	}

	private static <S extends StateHolder<?, S>, T extends Comparable<T>> S setValueHelper(S s, Property<T> p, String name, CompoundTag nbt, CompoundTag nbt2) {
		// Replace p.parseValue(...) with p.getValue(...)
		Optional<T> optional = p.getValue(nbt.getString(name));
		
		if (optional.isPresent()) {
			return s.setValue(p, optional.get());
		} else {
			BPO_Remake.LOGGER.warn("Unable to read property: {} with value: {} for blockstate: {}", name, nbt.getString(name),
					nbt2.toString());
			return s;
		}
	}

	public static enum Side {
		CLIENT, SERVER, BOTH;
	}

	static {
		for (int i = 0; i < 64; i++) {
			BITS[i] = 1L << i;
		}
	}
}
