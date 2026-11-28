package com.vyrewatch;

class PrayerCountdown {
	private long endNanos = -1;
	private int lastPoints = -1;
	private int lastDrain = -1;
	private int lastBonus = Integer.MIN_VALUE;
	private int lastRegen = -1;
	private int lastMax = -1;

	void reset() {
		endNanos = -1;
		lastPoints = -1;
		lastDrain = -1;
		lastBonus = Integer.MIN_VALUE;
		lastRegen = -1;
		lastMax = -1;
	}

	void update(int points, int drainEffect, int prayerBonus, long nowNanos) {
		update(points, drainEffect, prayerBonus, 0, points, nowNanos);
	}

	void update(int points, int drainEffect, int prayerBonus, int regenRestores, int maxPoints, long nowNanos) {
		if (drainEffect <= 0) {
			//Prayers off: stop, and start fresh when they come back on
			reset();
			return;
		}
		boolean changed = points != lastPoints || drainEffect != lastDrain || prayerBonus != lastBonus
			|| regenRestores != lastRegen || maxPoints != lastMax;
		if (changed || endNanos < 0) {
			double seconds = PrayerDrain.secondsLeft(points, drainEffect, prayerBonus, regenRestores, maxPoints);
			endNanos = nowNanos + (long) (seconds * 1_000_000_000L);
		}
		lastPoints = points;
		lastDrain = drainEffect;
		lastBonus = prayerBonus;
		lastRegen = regenRestores;
		lastMax = maxPoints;
	}

	boolean isActive() {
		return endNanos >= 0;
	}

	double secondsLeft(long nowNanos) {
		if (endNanos < 0) return -1;
		return Math.max(0, (endNanos - nowNanos) / 1_000_000_000d);
	}
}
