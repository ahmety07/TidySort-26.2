package dev.tidysort;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Turns a list of stacks into the left clicks that merge and sort them.
 * Has no Minecraft imports, so it can be tested on its own.
 */
public final class SortPlanner {
	/** rank: items with equal rank are identical; lower rank goes first. */
	public record Stack(int rank, int count, int max) {}

	private final Stack[] slots;
	private Stack carried;
	private final List<Integer> clicks = new ArrayList<>();

	private SortPlanner(Stack[] input) {
		slots = input.clone();
	}

	/** Empty slots are null. Returns slot positions to left-click, in order. */
	public static List<Integer> plan(Stack[] input) {
		SortPlanner p = new SortPlanner(input);
		p.merge();
		p.arrange();
		return p.clicks;
	}

	private void merge() {
		for (int i = 0; i < slots.length; i++) {
			for (int j = slots.length - 1; j > i; j--) {
				if (slots[i] == null || slots[i].count() >= slots[i].max()) break;
				if (slots[j] == null || slots[j].rank() != slots[i].rank()) continue;
				click(j);
				click(i);
				if (carried != null) click(j);
			}
		}
	}

	private void arrange() {
		Stack[] target = Arrays.stream(slots)
				.filter(s -> s != null)
				.sorted((a, b) -> a.rank() != b.rank()
						? Integer.compare(a.rank(), b.rank())
						: Integer.compare(b.count(), a.count()))
				.toArray(Stack[]::new);
		for (int i = 0; i < target.length; i++) {
			if (target[i].equals(slots[i])) continue;
			int j = i + 1;
			while (!target[i].equals(slots[j])) j++;
			click(j);
			click(i);
			if (carried != null) click(j);
		}
	}

	/** Mirrors the vanilla left click. */
	private void click(int i) {
		clicks.add(i);
		Stack there = slots[i];
		if (carried == null) {
			carried = there;
			slots[i] = null;
		} else if (there == null) {
			slots[i] = carried;
			carried = null;
		} else if (there.rank() == carried.rank()) {
			int moved = Math.min(carried.count(), there.max() - there.count());
			slots[i] = new Stack(there.rank(), there.count() + moved, there.max());
			carried = moved == carried.count() ? null
					: new Stack(carried.rank(), carried.count() - moved, carried.max());
		} else {
			slots[i] = carried;
			carried = there;
		}
	}
}
