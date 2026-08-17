package net.bpo_remake.config;

import java.util.List;

public class MainCash {

	public final List<String> dimensionBlacklist;
	public final int downCheckLimit, maxQueueLen, maxFallingBlocks, maxCrammedSearchRadius, maxCeilingProof;
	public final double damageMultiplier, explosionMultiplier;
	public final boolean dropDestroyedBlocks, triggerOnStep, explosionFire, debug;

	public MainCash(Main cfg) {
		this.downCheckLimit = cfg.downCheckLimit.get();
		this.maxQueueLen = cfg.maxQueueLen.get();
		this.maxFallingBlocks = cfg.maxFallingBlocks.get();
		this.maxCrammedSearchRadius = cfg.maxCrammedSearchRadius.get();
		this.maxCeilingProof = cfg.maxCeilingProof.get();
		this.damageMultiplier = cfg.damageMultiplier.get();
		this.explosionMultiplier = cfg.explosionMultiplier.get();
		this.explosionFire = cfg.explosionFire.get();
		this.triggerOnStep = cfg.triggerOnStep.get();
		this.dropDestroyedBlocks = cfg.dropDestroyedBlocks.get();
		this.debug = cfg.debug.get();

		this.dimensionBlacklist = cfg.dimensionBlacklist.get();
	}
}