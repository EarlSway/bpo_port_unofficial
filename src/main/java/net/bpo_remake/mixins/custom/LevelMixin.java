package net.bpo_remake.mixins.custom;

import org.spongepowered.asm.mixin.Mixin;

import net.minecraft.world.level.Level;
import net.bpo_remake.api.ILevelExtended;
import net.bpo_remake.util.blockupdate.WWSGlobal;

@Mixin(Level.class)
public class LevelMixin implements ILevelExtended {

	private WWSGlobal wwsg = null;;

	@Override
	public WWSGlobal getWWS() {
		return wwsg;
	}

	@Override
	public void addWWS() {
		wwsg = new WWSGlobal((Level) (Object) this);
	}

}