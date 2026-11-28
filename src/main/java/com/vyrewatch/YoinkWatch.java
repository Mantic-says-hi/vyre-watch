package com.vyrewatch;

final class YoinkWatch {
	private int startTick = Integer.MIN_VALUE;
	private int othersGone;
	private int ownGone;
	private int gained;
	private boolean fired;

	void reset() {
		startTick = Integer.MIN_VALUE;
		othersGone = 0;
		ownGone = 0;
		gained = 0;
		fired = false;
	}

	boolean shardGone(int tick, boolean own) {
		window(tick);
		if (own) {
			ownGone++;
		} else {
			othersGone++;
		}
		return check();
	}

	boolean shardsGained(int tick, int count) {
		window(tick);
		gained += count;
		return check();
	}

	//A new pair of ticks once an event comes after the window's two
	private void window(int tick) {
		if (tick >= startTick && tick <= startTick + 1) return;
		reset();
		startTick = tick;
	}

	private boolean check() {
		if (fired || othersGone == 0 || gained <= ownGone) return false;
		fired = true;
		return true;
	}
}
