package com.vyrewatch;

import com.google.common.collect.ImmutableMap;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;

enum Drop {
	BLOOD_SHARD("Blood shard", Group.UNIQUE, "1/1,500", true, 24777),
	BRIMSTONE_KEY("Brimstone key", Group.UNIQUE, "Konar task only", true, 23083),
	CLUE_SCROLL_HARD("Clue scroll (hard)", Group.UNIQUE, "1/100", true, 2722,
		name -> name.equals("Clue scroll (hard)") || name.equals("Scroll box (hard)")),

	RUNE_DAGGER("Rune dagger", Group.GEAR, "6/93", false, 1213),
	ADAMANT_PLATELEGS("Adamant platelegs", Group.GEAR, "6/93", false, 1073),
	ADAMANT_PLATEBODY("Adamant platebody", Group.GEAR, "4/93", true, 1123),
	RUNE_FULL_HELM("Rune full helm", Group.GEAR, "1/93", true, 1163),
	RUNE_KITESHIELD("Rune kiteshield", Group.GEAR, "1/93", true, 1201),

	DEATH_RUNE("Death rune", Group.RUNES, "10/93", false, 560),
	BLOOD_RUNE("Blood rune", Group.RUNES, "10/93", true, 565),
	NATURE_RUNE("Nature rune", Group.RUNES, "10/93", false, 561),
	RUNE_ARROW("Rune arrow", Group.RUNES, "4/93", false, 892),
	RUNE_JAVELIN("Rune javelin", Group.RUNES, "2/93", false, 830),

	OPAL_BOLT_TIPS("Opal bolt tips", Group.BOLT_TIPS, "9/5,208", false, 45),
	JADE_BOLT_TIPS("Jade bolt tips", Group.BOLT_TIPS, "3/5,208", false, 9187),
	TOPAZ_BOLT_TIPS("Topaz bolt tips", Group.BOLT_TIPS, "3/5,208", false, 9188),
	PEARL_BOLT_TIPS("Pearl bolt tips", Group.BOLT_TIPS, "9/5,208", false, 46),
	SAPPHIRE_BOLT_TIPS("Sapphire bolt tips", Group.BOLT_TIPS, "3/5,208", false, 9189),
	EMERALD_BOLT_TIPS("Emerald bolt tips", Group.BOLT_TIPS, "5/5,208", false, 9190),
	RUBY_BOLT_TIPS("Ruby bolt tips", Group.BOLT_TIPS, "6/5,208", false, 9191),
	DIAMOND_BOLT_TIPS("Diamond bolt tips", Group.BOLT_TIPS, "9/5,208", false, 9192),
	DRAGONSTONE_BOLT_TIPS("Dragonstone bolt tips", Group.BOLT_TIPS, "6/5,208", false, 9193),
	ONYX_BOLT_TIPS("Onyx bolt tips", Group.BOLT_TIPS, "3/5,208", true, 9194),

	BARK("Bark", Group.MATERIALS, "4/93", false, 3239),
	COAL("Coal", Group.MATERIALS, "4/93", false, 453),
	RUNITE_BAR("Runite bar", Group.MATERIALS, "2/93", true, 2363),
	YEW_LOGS("Yew logs", Group.MATERIALS, "2/93", false, 1515),
	RUNITE_ORE("Runite ore", Group.MATERIALS, "2/93", true, 451),

	DRAGON_SPEAR("Dragon spear", Group.RARE, "1/33,511", true, 1249),
	SHIELD_LEFT_HALF("Shield left half", Group.RARE, "1/25,133", true, 2366),
	DRAGON_MED_HELM("Dragon med helm", Group.RARE, "1/11,904", true, 1149),
	RUNE_SPEAR("Rune spear", Group.RARE, "1/12,567", true, 1247),
	RUNE_SQ_SHIELD("Rune sq shield", Group.RARE, "Rare drop table", true, 1185),
	RUNE_2H_SWORD("Rune 2h sword", Group.RARE, "Rare drop table", true, 1319),
	RUNE_BATTLEAXE("Rune battleaxe", Group.RARE, "Rare drop table", true, 1373),
	LOOP_HALF_OF_KEY("Loop half of key", Group.RARE, "Rare drop table", true, 987),
	TOOTH_HALF_OF_KEY("Tooth half of key", Group.RARE, "Rare drop table", true, 985),
	UNCUT_DIAMOND("Uncut diamond", Group.RARE, "Rare drop table", false, 1617),
	UNCUT_DRAGONSTONE("Uncut dragonstone", Group.RARE, "Rare drop table", true, 1631),
	DRAGONSTONE("Dragonstone", Group.RARE, "Rare drop table", true, 1615),
	UNCUT_RUBY("Uncut ruby", Group.RARE, "Rare drop table", false, 1619),
	UNCUT_EMERALD("Uncut emerald", Group.RARE, "Rare drop table", false, 1621),
	UNCUT_SAPPHIRE("Uncut sapphire", Group.RARE, "Rare drop table", false, 1623),
	LAW_RUNE("Law rune", Group.RARE, "Rare drop table", false, 563),
	CHAOS_TALISMAN("Chaos talisman", Group.RARE, "Rare drop table", false, 1452),
	NATURE_TALISMAN("Nature talisman", Group.RARE, "Rare drop table", false, 1462),
	SILVER_ORE("Silver ore", Group.RARE, "Rare drop table", false, 442),

	//Herb drop table (1/93), each herb's own chance shown
	GRIMY_GUAM_LEAF("Grimy guam leaf", Group.HERBS, "1/372", false, 199),
	GRIMY_MARRENTILL("Grimy marrentill", Group.HERBS, "1/496", false, 201),
	GRIMY_TARROMIN("Grimy tarromin", Group.HERBS, "1/661", false, 203),
	GRIMY_HARRALANDER("Grimy harralander", Group.HERBS, "1/850", false, 205),
	GRIMY_RANARR_WEED("Grimy ranarr weed", Group.HERBS, "1/1,082", false, 207),
	GRIMY_IRIT_LEAF("Grimy irit leaf", Group.HERBS, "1/1,488", false, 209),
	GRIMY_AVANTOE("Grimy avantoe", Group.HERBS, "1/1,984", false, 211),
	GRIMY_KWUARM("Grimy kwuarm", Group.HERBS, "1/2,381", false, 213),
	GRIMY_CADANTINE("Grimy cadantine", Group.HERBS, "1/2,976", false, 215),
	GRIMY_LANTADYME("Grimy lantadyme", Group.HERBS, "1/3,968", false, 2485),
	GRIMY_DWARF_WEED("Grimy dwarf weed", Group.HERBS, "1/3,968", false, 217),

	//Uncommon seed drop table (1/93), each seed's own chance shown
	LIMPWURT_SEED("Limpwurt seed", Group.SEEDS, "1/711", false, 5100),
	STRAWBERRY_SEED("Strawberry seed", Group.SEEDS, "1/744", false, 5323),
	MARRENTILL_SEED("Marrentill seed", Group.SEEDS, "1/780", false, 5292),
	JANGERBERRY_SEED("Jangerberry seed", Group.SEEDS, "1/1,059", false, 5104),
	TARROMIN_SEED("Tarromin seed", Group.SEEDS, "1/1,147", false, 5293),
	WILDBLOOD_SEED("Wildblood seed", Group.SEEDS, "1/1,174", false, 5311),
	WATERMELON_SEED("Watermelon seed", Group.SEEDS, "1/1,547", false, 5321),
	HARRALANDER_SEED("Harralander seed", Group.SEEDS, "1/1,740", false, 5294),
	SNAPE_GRASS_SEED("Snape grass seed", Group.SEEDS, "1/2,437", false, 22879),
	RANARR_SEED("Ranarr seed", Group.SEEDS, "1/2,499", true, 5295),
	WHITEBERRY_SEED("Whiteberry seed", Group.SEEDS, "1/2,867", false, 5105),
	MUSHROOM_SPORE("Mushroom spore", Group.SEEDS, "1/3,361", false, 5282),
	TOADFLAX_SEED("Toadflax seed", Group.SEEDS, "1/3,610", false, 5296),
	BELLADONNA_SEED("Belladonna seed", Group.SEEDS, "1/5,415", false, 5281),
	IRIT_SEED("Irit seed", Group.SEEDS, "1/5,415", false, 5297),
	POISON_IVY_SEED("Poison ivy seed", Group.SEEDS, "1/7,497", false, 5106),
	AVANTOE_SEED("Avantoe seed", Group.SEEDS, "1/8,122", false, 5298),
	CACTUS_SEED("Cactus seed", Group.SEEDS, "1/8,122", false, 5280),
	KWUARM_SEED("Kwuarm seed", Group.SEEDS, "1/10,829", false, 5299),
	POTATO_CACTUS_SEED("Potato cactus seed", Group.SEEDS, "1/12,183", false, 22873),
	SNAPDRAGON_SEED("Snapdragon seed", Group.SEEDS, "1/19,493", true, 5300),
	CADANTINE_SEED("Cadantine seed", Group.SEEDS, "1/24,366", false, 5301),
	LANTADYME_SEED("Lantadyme seed", Group.SEEDS, "1/32,488", false, 5302),
	DWARF_WEED_SEED("Dwarf weed seed", Group.SEEDS, "1/48,732", false, 5303),
	TORSTOL_SEED("Torstol seed", Group.SEEDS, "1/97,464", true, 5304),

	VAMPYRE_DUST("Vampyre dust", Group.OTHER, "Always", false, 3325),
	COINS("Coins", Group.OTHER, "21/93", false, 995);

	enum Group {
		UNIQUE("Uniques"),
		GEAR("Weapons and armour"),
		RUNES("Runes and ammo"),
		BOLT_TIPS("Bolt tips"),
		MATERIALS("Materials"),
		RARE("Rare drop table"),
		HERBS("Herbs", true),
		SEEDS("Seeds", true),
		OTHER("Other");

		final String displayName;
		//Long groups start folded away in the side panel
		final boolean collapsedByDefault;

		Group(String displayName) {
			this(displayName, false);
		}

		Group(String displayName, boolean collapsedByDefault) {
			this.displayName = displayName;
			this.collapsedByDefault = collapsedByDefault;
		}
	}

	final String displayName;
	final Group group;
	final String rarity;
	final boolean shownByDefault;
	final int iconId;
	private final Predicate<String> nameRule;

	private static final Map<Integer, Drop> BY_ID;
	private static final Map<String, Drop> BY_NAME;

	static {
		ImmutableMap.Builder<Integer, Drop> byId = ImmutableMap.builder();
		ImmutableMap.Builder<String, Drop> byName = ImmutableMap.builder();
		for (Drop drop : values()) {
			if (drop.nameRule == null) byId.put(drop.iconId, drop);
			byName.put(drop.name(), drop);
		}
		BY_ID = byId.build();
		BY_NAME = byName.build();
	}

	Drop(String displayName, Group group, String rarity, boolean shownByDefault, int iconId) {
		this(displayName, group, rarity, shownByDefault, iconId, null);
	}

	Drop(String displayName, Group group, String rarity, boolean shownByDefault, int iconId, Predicate<String> nameRule) {
		this.displayName = displayName;
		this.group = group;
		this.rarity = rarity;
		this.shownByDefault = shownByDefault;
		this.iconId = iconId;
		this.nameRule = nameRule;
	}

	boolean isAlched() {
		if (group == Group.RUNES) return false;
		return displayName.startsWith("Adamant ") || displayName.startsWith("Rune ") || displayName.startsWith("Dragon ");
	}

	//Blood shards can never be hidden
	boolean isLocked() {
		return this == BLOOD_SHARD;
	}

	static Drop forItem(int unnotedId, String name) {
		Drop drop = BY_ID.get(unnotedId);
		if (drop != null || name == null) return drop;
		for (Drop d : values()) {
			if (d.nameRule != null && d.nameRule.test(name)) return d;
		}
		return null;
	}

	static Set<Drop> defaults() {
		EnumSet<Drop> set = EnumSet.noneOf(Drop.class);
		for (Drop drop : values()) {
			if (drop.shownByDefault) set.add(drop);
		}
		return set;
	}

	static String defaultKeys() {
		return join(defaults());
	}

	static String join(Set<Drop> drops) {
		return drops.stream().map(Enum::name).collect(Collectors.joining(","));
	}

	static Set<Drop> parse(String value) {
		EnumSet<Drop> set = EnumSet.of(BLOOD_SHARD);
		if (value != null) {
			for (String key : value.split(",")) {
				Drop drop = BY_NAME.get(key.trim());
				if (drop != null) set.add(drop);
			}
		}
		return Collections.unmodifiableSet(set);
	}
}
