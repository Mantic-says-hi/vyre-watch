package com.vyrewatch;

final class ShardPulse {
	static final long PERIOD_MILLIS = 1200;
	static final int MIN_ALPHA = 64;
	static final int MAX_ALPHA = 255;

	private ShardPulse() {
	}

	//0 at the dimmest point of the beat, 1 at the brightest
	static double level(long millis) {
		double phase = Math.floorMod(millis, PERIOD_MILLIS) / (double) PERIOD_MILLIS;
		return 0.5 - 0.5 * Math.cos(2 * Math.PI * phase);
	}

	static int alpha(long millis) {
		return MIN_ALPHA + (int) Math.round((MAX_ALPHA - MIN_ALPHA) * level(millis));
	}
}
