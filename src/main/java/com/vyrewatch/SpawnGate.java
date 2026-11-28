package com.vyrewatch;

final class SpawnGate {
	private boolean quiet = true;
	private boolean loading;

	void reset() {
		loading = false;
		quiet = true;
	}

	//The scene is being dropped: LOADING, HOPPING, LOGIN_SCREEN
	void load() {
		loading = true;
		quiet = true;
	}

	void loaded() {
		loading = false;
	}

	void tick() {
		if (!loading) quiet = false;
	}

	boolean isQuiet() {
		return quiet;
	}
}
