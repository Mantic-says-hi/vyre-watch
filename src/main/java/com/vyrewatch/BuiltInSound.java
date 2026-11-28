package com.vyrewatch;

enum BuiltInSound {
	SHARD("Shard", "shard.wav"),
	OTHER("Other", "other.wav"),
	YOINK("Yoink", "yoink.wav"),
	LOOT("Loot", "loot.wav"),
	RING("Ring", "ring.wav"),
	AGGRO("Aggro", "aggro.wav"),
	BANK("Bank", "bank.wav"),
	SIP("Sip", "sip.wav"),
	PRAY("Pray", "pray.wav"),
	HP("Hp", "hp.wav"),
	IDLE("Idle", "idle.wav"),
	MELEE("Melee", "melee.wav"),
	FRUTIGER("Frutiger", "frutiger.wav");

	static final String PREFIX = "builtin:";

	final String label;
	//A resource in the sounds folder of this package
	final String file;
	final String key;

	BuiltInSound(String label, String file) {
		this.label = label;
		this.file = file;
		this.key = PREFIX + file.substring(0, file.length() - ".wav".length());
	}

	static boolean isKey(String value) {
		return value != null && value.startsWith(PREFIX);
	}

	static BuiltInSound of(String value) {
		if (!isKey(value)) return null;
		for (BuiltInSound sound : values()) {
			if (sound.key.equals(value)) return sound;
		}
		return null;
	}
}
