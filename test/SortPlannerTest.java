import dev.tidysort.SortPlanner;
import dev.tidysort.SortPlanner.Stack;
import java.util.*;

/** Random test: replays the planned clicks with vanilla rules and checks the result. */
public class SortPlannerTest {
	public static void main(String[] args) {
		Random random = new Random(1);
		for (int run = 0; run < 200_000; run++) {
			int size = 1 + random.nextInt(54);
			int kinds = 1 + random.nextInt(8);
			int[] max = new int[kinds];
			for (int k = 0; k < kinds; k++) max[k] = new int[] {1, 16, 64}[random.nextInt(3)];
			Stack[] slots = new Stack[size];
			long[] before = new long[kinds];
			for (int i = 0; i < size; i++) {
				if (random.nextBoolean()) continue;
				int k = random.nextInt(kinds);
				slots[i] = new Stack(k, 1 + random.nextInt(max[k]), max[k]);
				before[k] += slots[i].count();
			}
			Stack carried = null;
			for (int i : SortPlanner.plan(slots)) {
				Stack there = slots[i];
				if (carried == null) { check(there != null, run); carried = there; slots[i] = null; }
				else if (there == null) { slots[i] = carried; carried = null; }
				else if (there.rank() == carried.rank()) {
					int moved = Math.min(carried.count(), there.max() - there.count());
					slots[i] = new Stack(there.rank(), there.count() + moved, there.max());
					carried = moved == carried.count() ? null
							: new Stack(carried.rank(), carried.count() - moved, carried.max());
				} else { slots[i] = carried; carried = there; }
			}
			check(carried == null, run);
			long[] after = new long[kinds];
			int[] partial = new int[kinds];
			boolean empty = false;
			Stack last = null;
			for (Stack s : slots) {
				if (s == null) { empty = true; continue; }
				check(!empty, run);
				check(last == null || last.rank() < s.rank()
						|| (last.rank() == s.rank() && last.count() >= s.count()), run);
				after[s.rank()] += s.count();
				if (s.count() < s.max()) check(++partial[s.rank()] <= 1, run);
				last = s;
			}
			check(Arrays.equals(before, after), run);
		}
		System.out.println("200000 random inventories OK");
	}

	static void check(boolean ok, int run) {
		if (!ok) throw new AssertionError("run " + run);
	}
}
