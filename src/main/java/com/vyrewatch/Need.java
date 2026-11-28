package com.vyrewatch;

enum Need {
	SHARD,
	RING,
	SIP,
	PRAY,
	MELEE,
	AGGRO,
	BANK,
	HP,
	IDLE;

	final int bit = 1 << ordinal();

	static boolean has(int needs, Need need) {
		return (needs & need.bit) != 0;
	}
}
