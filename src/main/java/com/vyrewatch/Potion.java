package com.vyrewatch;

import net.runelite.api.gameval.ItemID;

enum Potion {
	SUPER_COMBAT("Super combat", "combat", 15, 15, 5,
		ItemID._1DOSE2COMBAT, ItemID._2DOSE2COMBAT, ItemID._3DOSE2COMBAT, ItemID._4DOSE2COMBAT,
		ItemID._1DOSEDIVINECOMBAT, ItemID._2DOSEDIVINECOMBAT, ItemID._3DOSEDIVINECOMBAT, ItemID._4DOSEDIVINECOMBAT),
	SUPER_ATTACK("Super attack", "attack", 15, 0, 5,
		ItemID._1DOSE2ATTACK, ItemID._2DOSE2ATTACK, ItemID._3DOSE2ATTACK, ItemID._4DOSE2ATTACK,
		ItemID._1DOSEDIVINEATTACK, ItemID._2DOSEDIVINEATTACK, ItemID._3DOSEDIVINEATTACK, ItemID._4DOSEDIVINEATTACK),
	SUPER_STRENGTH("Super strength", "strength", 0, 15, 5,
		ItemID._1DOSE2STRENGTH, ItemID._2DOSE2STRENGTH, ItemID._3DOSE2STRENGTH, ItemID._4DOSE2STRENGTH,
		ItemID._1DOSEDIVINESTRENGTH, ItemID._2DOSEDIVINESTRENGTH, ItemID._3DOSEDIVINESTRENGTH, ItemID._4DOSEDIVINESTRENGTH),
	ZAMORAK_BREW("Zamorak brew", "zamorak", 20, 12, 2,
		ItemID._1DOSEPOTIONOFZAMORAK, ItemID._2DOSEPOTIONOFZAMORAK, ItemID._3DOSEPOTIONOFZAMORAK, ItemID._4DOSEPOTIONOFZAMORAK);

	//values() copies the array on every call
	static final Potion[] ALL = values();

	final String label;
	final String shortName;
	private final int[] itemIds;
	final int iconId;
	final int attackPercent;
	final int strengthPercent;
	final int flat;
	final boolean attack;
	final boolean strength;

	Potion(String label, String shortName, int attackPercent, int strengthPercent, int flat, int... itemIds) {
		this.label = label;
		this.shortName = shortName;
		this.itemIds = itemIds;
		//The plain 4 dose potion
		this.iconId = itemIds[3];
		this.attackPercent = attackPercent;
		this.strengthPercent = strengthPercent;
		this.flat = flat;
		attack = attackPercent > 0;
		strength = strengthPercent > 0;
	}

	int attackBoost(int level) {
		return attack ? flat + level * attackPercent / 100 : 0;
	}

	int strengthBoost(int level) {
		return strength ? flat + level * strengthPercent / 100 : 0;
	}

	private int dosesIn(int itemId) {
		for (int i = 0; i < itemIds.length; i++) {
			if (itemIds[i] == itemId) return i % 4 + 1;
		}
		return 0;
	}

	static Potion of(int itemId) {
		for (Potion potion : ALL) {
			if (potion.dosesIn(itemId) > 0) return potion;
		}
		return null;
	}

	//Doses in the item, 0 for anything that is not one of these potions
	static int doses(int itemId) {
		Potion potion = of(itemId);
		return potion == null ? 0 : potion.dosesIn(itemId);
	}
}
