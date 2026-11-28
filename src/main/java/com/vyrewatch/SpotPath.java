package com.vyrewatch;

import java.util.Arrays;

final class SpotPath {
	static final int UNREACHED = Integer.MAX_VALUE;
	private static final int BLOCKED = 0x1240100;
	private static final int WALL_NORTH_WEST = 0x1;
	private static final int WALL_NORTH = 0x2;
	private static final int WALL_NORTH_EAST = 0x4;
	private static final int WALL_EAST = 0x8;
	private static final int WALL_SOUTH_EAST = 0x10;
	private static final int WALL_SOUTH = 0x20;
	private static final int WALL_SOUTH_WEST = 0x40;
	private static final int WALL_WEST = 0x80;
	private static final int[] STEP_X = {-1, 1, 0, 0, -1, 1, -1, 1};
	private static final int[] STEP_Y = {0, 0, -1, 1, -1, -1, 1, 1};

	private SpotPath() {
	}

	static int[] distances(int[][] flags, int toX, int toY) {
		int size = flags.length;
		int[] steps = new int[size * size];
		Arrays.fill(steps, UNREACHED);
		if (toX < 0 || toY < 0 || toX >= size || toY >= size) return steps;
		int[] queue = new int[size * size];
		int head = 0;
		int tail = 0;
		steps[toX * size + toY] = 0;
		queue[tail++] = toX * size + toY;
		while (head < tail) {
			int at = queue[head++];
			int x = at / size;
			int y = at % size;
			for (int i = 0; i < STEP_X.length; i++) {
				int fromX = x - STEP_X[i];
				int fromY = y - STEP_Y[i];
				if (fromX < 0 || fromY < 0 || fromX >= size || fromY >= size) continue;
				int from = fromX * size + fromY;
				if (steps[from] != UNREACHED || !canStep(flags, fromX, fromY, STEP_X[i], STEP_Y[i])) continue;
				steps[from] = steps[at] + 1;
				queue[tail++] = from;
			}
		}
		return steps;
	}

	static boolean canStep(int[][] flags, int x, int y, int dx, int dy) {
		int size = flags.length;
		int toX = x + dx;
		int toY = y + dy;
		if (toX < 0 || toY < 0 || toX >= size || toY >= size) return false;
		int walls = dx < 0 ? WALL_EAST : dx > 0 ? WALL_WEST : 0;
		walls |= dy < 0 ? WALL_NORTH : dy > 0 ? WALL_SOUTH : 0;
		if (dx != 0 && dy != 0) {
			walls |= dx < 0 ? (dy < 0 ? WALL_NORTH_EAST : WALL_SOUTH_EAST) : (dy < 0 ? WALL_NORTH_WEST : WALL_SOUTH_WEST);
			if (!canStep(flags, x, y, dx, 0) || !canStep(flags, x, y, 0, dy)) return false;
		}
		return (flags[toX][toY] & (BLOCKED | walls)) == 0;
	}

	static int[] path(int[][] flags, int[] steps, int x, int y) {
		int size = flags.length;
		if (x < 0 || y < 0 || x >= size || y >= size) return null;
		int left = steps[x * size + y];
		if (left == UNREACHED) return null;
		int[] path = new int[left + 1];
		path[0] = x << 16 | y;
		for (int i = 1; i <= left; i++) {
			int next = -1;
			for (int s = 0; s < STEP_X.length && next < 0; s++) {
				int toX = x + STEP_X[s];
				int toY = y + STEP_Y[s];
				if (canStep(flags, x, y, STEP_X[s], STEP_Y[s]) && steps[toX * size + toY] == left - i) next = s;
			}
			//Cannot happen for steps flooded from the same flags
			if (next < 0) return null;
			x += STEP_X[next];
			y += STEP_Y[next];
			path[i] = x << 16 | y;
		}
		return path;
	}

	static int x(int packed) {
		return packed >> 16;
	}

	static int y(int packed) {
		return packed & 0xFFFF;
	}
}
