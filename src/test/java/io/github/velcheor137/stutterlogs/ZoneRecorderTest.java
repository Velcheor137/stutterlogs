package io.github.velcheor137.stutterlogs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class ZoneRecorderTest {
	private static final long SLOW = ZoneRecorder.THRESHOLD_NANOS;

	private long now;
	private final List<String> zones = new ArrayList<>();
	private final ZoneRecorder recorder = new ZoneRecorder(() -> now, (path, depth, nanos) -> zones.add(path + " " + depth + " " + nanos));

	@Test
	void reportsNestedZonesWithFullPath() {
		recorder.push("tick");
		recorder.push(() -> "level");
		now += SLOW;
		recorder.popPush("entities");
		now += SLOW + 1;
		recorder.pop();
		recorder.pop();
		assertEquals(List.of("tick/level 2 " + SLOW, "tick/entities 2 " + (SLOW + 1), "tick 1 " + (2 * SLOW + 1)), zones);
	}

	@Test
	void skipsFastZonesWithoutResolvingNames() {
		recorder.push(() -> {
			throw new AssertionError("name of a fast zone must not be resolved");
		});
		now += SLOW - 1;
		recorder.pop();
		assertTrue(zones.isEmpty());
	}

	@Test
	void survivesUnbalancedCalls() {
		recorder.pop();
		recorder.push("left open");
		recorder.endTick();
		recorder.startTick();
		recorder.push("next");
		now += SLOW;
		recorder.pop();
		assertEquals(List.of("next 1 " + SLOW), zones);
	}

	@Test
	void growsForDeepNesting() {
		for (int i = 0; i < 100; i++) {
			recorder.push("z");
		}
		now += SLOW;
		for (int i = 0; i < 100; i++) {
			recorder.pop();
		}
		assertEquals(100, zones.size());
	}
}
