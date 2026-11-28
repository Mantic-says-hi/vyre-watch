package com.vyrewatch;

import java.util.ArrayDeque;
import java.util.Deque;

class KillTracker {
	private final Deque<Long> killTimes = new ArrayDeque<>();
	private long firstKill;
	private long lastKill;
	private long activeMillis;
	private int kills;

	synchronized void reset() {
		killTimes.clear();
		firstKill = 0;
		lastKill = 0;
		activeMillis = 0;
		kills = 0;
	}

	synchronized void recordKill(long now, long breakMillis, long retainMillis) {
		if (kills == 0) {
			firstKill = now;
		} else {
			long gap = now - lastKill;
			if (gap <= breakMillis) activeMillis += gap;
		}
		lastKill = now;
		kills++;
		killTimes.addLast(now);
		long cutoff = now - retainMillis;
		while (!killTimes.isEmpty() && killTimes.peekFirst() < cutoff) {
			killTimes.pollFirst();
		}
	}

	synchronized int getKills() {
		return kills;
	}

	synchronized long getSessionMillis(long now) {
		return kills == 0 ? 0 : now - firstKill;
	}

	synchronized long getActiveMillis(long now, long breakMillis) {
		if (kills == 0) return 0;
		return activeMillis + Math.min(now - lastKill, breakMillis);
	}

	synchronized double sessionRate(long now) {
		return rate(kills, getSessionMillis(now));
	}

	synchronized double activeRate(long now, long breakMillis) {
		return rate(kills, getActiveMillis(now, breakMillis));
	}

	synchronized double rollingRate(long now, long windowMillis) {
		if (kills == 0) return 0;
		long cutoff = now - windowMillis;
		int count = 0;
		for (long time : killTimes) {
			if (time >= cutoff) count++;
		}
		//Don't inflate the rate before a full window has elapsed
		long span = Math.min(windowMillis, now - firstKill);
		return rate(count, span);
	}

	private static double rate(int count, long millis) {
		if (millis < 60_000 || count == 0) return 0;
		return count / (millis / 3_600_000d);
	}
}
