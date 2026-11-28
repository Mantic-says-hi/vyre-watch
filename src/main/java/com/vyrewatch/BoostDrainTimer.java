package com.vyrewatch;

class BoostDrainTimer {
	static final int PERIOD = 100;
	static final int PRESERVE_PERIOD = 150;

	private int lastDrainTick = -1;
	private boolean preserveBeenActive;

	//Hop or log out
	void reset() {
		lastDrainTick = -1;
	}

	//Plugin start
	void clear() {
		lastDrainTick = -1;
		preserveBeenActive = false;
	}

	void onDrain(int tick) {
		lastDrainTick = tick;
	}

	boolean isKnown() {
		return lastDrainTick >= 0;
	}

	int update(int tick, boolean preserveActive) {
		if (lastDrainTick < 0) return -1;
		if (tick == lastDrainTick) return 0;
		if (ticksLeft(tick, preserveActive) <= 0) {
			//A drop was due but nothing boosted showed it
			onDrain(tick);
			return 0;
		}
		return ticksLeft(tick, preserveActive);
	}

	private int ticksLeft(int tick, boolean preserveActive) {
		int since = tick - lastDrainTick;
		if ((preserveActive && (since < 75 || preserveBeenActive)) || since > 125) {
			preserveBeenActive = true;
			return PRESERVE_PERIOD - since;
		}
		preserveBeenActive = false;
		return since > PERIOD ? 125 - since : PERIOD - since;
	}
}
