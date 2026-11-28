package com.vyrewatch;

import java.util.EnumSet;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;

enum Alert {
	SHARD("Shard", BuiltInSound.SHARD, "Your blood shard", Notices.SHARD,
		VyreWatchConfig::soundShard, VyreWatchConfig::flashShard, VyreWatchConfig::popupShard),
	OTHER("Other", BuiltInSound.OTHER, "Someone else's shard", Notices.OTHER,
		VyreWatchConfig::soundOther, VyreWatchConfig::flashOther, VyreWatchConfig::popupOther),
	YOINK("Yoink", BuiltInSound.YOINK, "Yoinked a shard", Notices.YOINK,
		VyreWatchConfig::soundYoink, VyreWatchConfig::flashYoink, VyreWatchConfig::popupYoink),
	LOOT("Loot", BuiltInSound.LOOT, "Valuable drop", Notices.LOOT,
		VyreWatchConfig::soundLoot, VyreWatchConfig::flashLoot, VyreWatchConfig::popupLoot),
	RING("Ring", BuiltInSound.RING, "Put on a new ring", Notices.RING,
		VyreWatchConfig::soundRing, VyreWatchConfig::flashRing, VyreWatchConfig::popupRing),
	BANK("Bank", BuiltInSound.BANK, "Time to bank", Notices.BANK,
		VyreWatchConfig::soundBank, VyreWatchConfig::flashBank, VyreWatchConfig::popupBank),
	SIP("Sip", BuiltInSound.SIP, "Sip", Notices.SIP,
		VyreWatchConfig::soundSip, VyreWatchConfig::flashSip, VyreWatchConfig::popupSip),
	PRAY("Pray", BuiltInSound.PRAY, "Pray", Notices.PRAY,
		VyreWatchConfig::soundPray, VyreWatchConfig::flashPray, VyreWatchConfig::popupPray),
	MELEE("Melee", BuiltInSound.MELEE, "Melee prayer off", Notices.MELEE,
		VyreWatchConfig::soundMelee, VyreWatchConfig::flashMelee, VyreWatchConfig::popupMelee),
	HP("Hp", BuiltInSound.HP, "Low hitpoints", Notices.HP,
		VyreWatchConfig::soundHp, VyreWatchConfig::flashHp, VyreWatchConfig::popupHp),
	IDLE("Idle", BuiltInSound.IDLE, "AFK idle", Notices.IDLE,
		VyreWatchConfig::soundIdle, VyreWatchConfig::flashIdle, VyreWatchConfig::popupIdle);

	//Sound key values that are not a file path
	static final String DEFAULT = "default";
	static final String NONE = "none";

	final String soundKey;
	final String flashKey;
	final String popupKey;
	//The alert's own built-in sound
	final BuiltInSound defaultSound;
	final String displayName;
	//Message sent when the alert is tested from the side panel
	final String sample;
	private final Function<VyreWatchConfig, String> sound;
	private final Predicate<VyreWatchConfig> flash;
	private final Predicate<VyreWatchConfig> popup;

	Alert(String suffix, BuiltInSound defaultSound, String displayName, String sample,
		Function<VyreWatchConfig, String> sound, Predicate<VyreWatchConfig> flash, Predicate<VyreWatchConfig> popup) {
		this.soundKey = "sound" + suffix;
		this.flashKey = "flash" + suffix;
		this.popupKey = "popup" + suffix;
		this.defaultSound = defaultSound;
		this.displayName = displayName;
		this.sample = sample;
		this.sound = sound;
		this.flash = flash;
		this.popup = popup;
	}

	//True for the keys the side panel's alert rows show
	static boolean isKey(String key) {
		for (Alert alert : values()) {
			if (alert.soundKey.equals(key) || alert.flashKey.equals(key) || alert.popupKey.equals(key)) return true;
		}
		return VyreWatchConfig.SOUND_VOLUME.equals(key) || VyreWatchConfig.FLASH_STYLE.equals(key) || VyreWatchConfig.FLASH_OPACITY.equals(key)
			|| VyreWatchConfig.EDGE_FLASH.equals(key);
	}

	String soundOf(VyreWatchConfig config) {
		return sound(sound.apply(config));
	}

	String sound(String path) {
		if (path == null || path.isEmpty()) return quietByDefault() ? null : DEFAULT;
		if (NONE.equals(path)) return null;
		if (!BuiltInSound.isKey(path)) return path;
		BuiltInSound builtIn = BuiltInSound.of(path);
		return builtIn == null || builtIn == defaultSound ? DEFAULT : builtIn.key;
	}

	BuiltInSound builtIn(String sound) {
		if (DEFAULT.equals(sound)) return defaultSound;
		if (!BuiltInSound.isKey(sound)) return null;
		BuiltInSound builtIn = BuiltInSound.of(sound);
		return builtIn == null ? defaultSound : builtIn;
	}

	boolean repeats() {
		switch (this) {
			case SHARD: case OTHER: case MELEE: case HP: case IDLE: return true;
			default: return false;
		}
	}

	boolean quietByDefault() {
		return this == BANK;
	}

	boolean edgesByDefault() {
		switch (this) {
			case SHARD: case OTHER: case YOINK: case BANK: case HP: return false;
			default: return true;
		}
	}

	static Set<Alert> edges(String stored) {
		Set<Alert> edges = EnumSet.noneOf(Alert.class);
		boolean unset = stored == null || stored.isEmpty();
		if (!unset && NONE.equals(stored)) return edges;
		for (Alert alert : values()) {
			if (unset ? alert.edgesByDefault() : ("," + stored + ",").contains("," + alert.name() + ",")) edges.add(alert);
		}
		return edges;
	}

	static String edgesKey(Set<Alert> edges) {
		if (edges.isEmpty()) return NONE;
		return edges.stream().map(Alert::name).collect(Collectors.joining(","));
	}

	boolean flashOf(VyreWatchConfig config) {
		return flash.test(config);
	}

	boolean popupOf(VyreWatchConfig config) {
		return popup.test(config);
	}
}
