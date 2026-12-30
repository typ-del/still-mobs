package com.totemnik.client;

/** Added to entity render states. A seed of 0 means "draw normally". */
public interface GlitchState {
	int stillMobs$getSeed();

	void stillMobs$setSeed(int seed);
}
