package com.vyrewatch;

class SipPacer {
	private int lastDoses = -1;
	private int lastSpareRings = -1;
	private int sipAtCharges = -1;
	//Hits the current dose was budgeted for
	private int doseSpan = -1;

	void reset() {
		lastDoses = -1;
		lastSpareRings = -1;
		sipAtCharges = -1;
		doseSpan = -1;
	}

	void update(int totalCharges, int doses, int spareRings) {
		boolean sipped = lastDoses >= 0 && doses < lastDoses;
		boolean restocked = (lastDoses >= 0 && doses > lastDoses) || (lastSpareRings >= 0 && spareRings > lastSpareRings);
		if (sipped || restocked || sipAtCharges < 0) recalculate(totalCharges, doses);
		lastDoses = doses;
		lastSpareRings = spareRings;
	}

	private void recalculate(int totalCharges, int doses) {
		if (doses <= 0 || totalCharges <= 0) {
			sipAtCharges = -1;
			doseSpan = -1;
			return;
		}
		sipAtCharges = (int) ((long) totalCharges * doses / (doses + 1));
		doseSpan = totalCharges - sipAtCharges;
	}

	boolean isActive() {
		return sipAtCharges >= 0;
	}

	int hitsUntilSip(int totalCharges) {
		if (sipAtCharges < 0) return -1;
		return Math.max(0, totalCharges - sipAtCharges);
	}

	int doseSpan() {
		return doseSpan;
	}

	int lowestPacedBoost(int fullBoost, int ticksPerHit, int drainPeriod) {
		if (doseSpan < 0) return -1;
		return fullBoost - (doseSpan * ticksPerHit + drainPeriod - 1) / drainPeriod;
	}
}
