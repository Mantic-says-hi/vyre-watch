package com.vyrewatch;

final class Alerts {
	private static final int OUT_OF_PRAYER = 1 << 31;
	//A prayer regeneration potion has run out with more doses along
	private static final int REGEN_OUT = 1 << 30;
	private int up;

	//True only on the call where the need comes up
	boolean arm(Need need, boolean now) {
		return arm(need.bit, now);
	}

	boolean armOutOfPrayer(boolean now) {
		return arm(OUT_OF_PRAYER, now);
	}

	boolean armRegenOut(boolean now) {
		return arm(REGEN_OUT, now);
	}

	private boolean arm(int bit, boolean now) {
		boolean was = (up & bit) != 0;
		up = now ? up | bit : up & ~bit;
		return now && !was;
	}

	void clear() {
		up = 0;
	}
}
