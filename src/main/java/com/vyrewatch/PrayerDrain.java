package com.vyrewatch;

import com.google.common.collect.ImmutableMap;

import net.runelite.api.Client;
import net.runelite.api.Prayer;

import java.util.BitSet;
import java.util.Map;

final class PrayerDrain {
	private static final Map<Prayer, Integer> DRAIN = ImmutableMap.<Prayer, Integer>builder()
		.put(Prayer.THICK_SKIN, 1).put(Prayer.BURST_OF_STRENGTH, 1).put(Prayer.CLARITY_OF_THOUGHT, 1)
		.put(Prayer.SHARP_EYE, 1).put(Prayer.MYSTIC_WILL, 1).put(Prayer.ROCK_SKIN, 6)
		.put(Prayer.SUPERHUMAN_STRENGTH, 6).put(Prayer.IMPROVED_REFLEXES, 6).put(Prayer.RAPID_RESTORE, 1)
		.put(Prayer.RAPID_HEAL, 2).put(Prayer.PROTECT_ITEM, 2).put(Prayer.HAWK_EYE, 6)
		.put(Prayer.MYSTIC_LORE, 6).put(Prayer.STEEL_SKIN, 12).put(Prayer.ULTIMATE_STRENGTH, 12)
		.put(Prayer.INCREDIBLE_REFLEXES, 12).put(Prayer.PROTECT_FROM_MAGIC, 12).put(Prayer.PROTECT_FROM_MISSILES, 12)
		.put(Prayer.PROTECT_FROM_MELEE, 12).put(Prayer.RETRIBUTION, 3).put(Prayer.REDEMPTION, 6)
		.put(Prayer.SMITE, 18).put(Prayer.PRESERVE, 2).put(Prayer.CHIVALRY, 12)
		.put(Prayer.PIETY, 24).put(Prayer.RIGOUR, 24).put(Prayer.AUGURY, 24)
		.put(Prayer.RP_REJUVENATION, 4).put(Prayer.RP_ANCIENT_STRENGTH, 18).put(Prayer.RP_ANCIENT_SIGHT, 18)
		.put(Prayer.RP_ANCIENT_WILL, 18).put(Prayer.RP_PROTECT_ITEM, 18).put(Prayer.RP_RUINOUS_GRACE, 1)
		.put(Prayer.RP_DAMPEN_MAGIC, 14).put(Prayer.RP_DAMPEN_RANGED, 14).put(Prayer.RP_DAMPEN_MELEE, 14)
		.put(Prayer.RP_TRINITAS, 22).put(Prayer.RP_BERSERKER, 2).put(Prayer.RP_PURGE, 18)
		.put(Prayer.RP_METABOLISE, 12).put(Prayer.RP_REBUKE, 12).put(Prayer.RP_VINDICATION, 9)
		.put(Prayer.RP_DECIMATE, 28).put(Prayer.RP_ANNIHILATE, 28).put(Prayer.RP_VAPORISE, 28)
		.put(Prayer.RP_FUMUS_VOW, 14).put(Prayer.RP_UMBRA_VOW, 14).put(Prayer.RP_CRUORS_VOW, 14)
		.put(Prayer.RP_GLACIES_VOW, 14).put(Prayer.RP_WRATH, 3).put(Prayer.RP_INTENSIFY, 28)
		.build();
	static final int REGEN_TICKS = 12;
	static final int REGEN_DOSE_RESTORES = 66;
	private static final BitSet PRAYER_VARBITS = new BitSet();

	static {
		for (Prayer prayer : Prayer.values()) PRAYER_VARBITS.set(prayer.getVarbit());
	}

	private PrayerDrain() {
	}

	static boolean isPrayerVarbit(int varbitId) {
		return varbitId >= 0 && PRAYER_VARBITS.get(varbitId);
	}

	static int drainEffect(Client client) {
		int total = 0;
		for (Map.Entry<Prayer, Integer> entry : DRAIN.entrySet()) {
			if (isActive(client, entry.getKey())) total += entry.getValue();
		}
		if (isActive(client, Prayer.EAGLE_EYE) || isActive(client, Prayer.DEADEYE)) total += 12;
		if (isActive(client, Prayer.MYSTIC_MIGHT) || isActive(client, Prayer.MYSTIC_VIGOUR)) total += 12;
		return total;
	}

	static boolean isActive(Client client, Prayer prayer) {
		return client.getVarbitValue(prayer.getVarbit()) != 0;
	}

	static double secondsLeft(int points, int drainEffect, int prayerBonus) {
		return secondsLeft(points, drainEffect, prayerBonus, 0, points);
	}

	static double secondsLeft(int points, int drainEffect, int prayerBonus, int regenRestores, int maxPoints) {
		if (drainEffect <= 0) return -1;
		double drain = (double) drainEffect / (2 * prayerBonus + 60);
		double ticks;
		if (regenRestores <= 0) {
			ticks = points / drain;
		} else {
			double regenTicks = regenRestores * REGEN_TICKS;
			double net = drain - 1d / REGEN_TICKS;
			if (net > 0 && points <= net * regenTicks) {
				ticks = points / net;
			} else {
				double after = net > 0 ? points - net * regenTicks : Math.min(Math.max(points, maxPoints), points - net * regenTicks);
				ticks = regenTicks + after / drain;
			}
		}
		return ticks * 0.6;
	}
}
