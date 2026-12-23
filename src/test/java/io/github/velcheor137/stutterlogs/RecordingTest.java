package io.github.velcheor137.stutterlogs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.List;
import jdk.jfr.Recording;
import jdk.jfr.consumer.RecordedEvent;
import jdk.jfr.consumer.RecordingFile;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class RecordingTest {
	@TempDir
	Path dir;

	private List<RecordedEvent> record(Runnable action) throws Exception {
		Path file = dir.resolve("test.jfr");
		try (Recording recording = new Recording(StutterLogs.settings())) {
			recording.start();
			action.run();
			recording.stop();
			recording.dump(file);
		}
		return RecordingFile.readAllEvents(file);
	}

	@Test
	void writesModEventsAndNoSensitiveOnes() throws Exception {
		List<RecordedEvent> events = record(() -> GpuProbe.time("compilePipeline", "test:pipeline", 42, () -> {
			sleep(5);
			return null;
		}));

		RecordedEvent gpu = events.stream().filter(e -> e.getEventType().getName().equals("stutterlogs.GpuOperation")).findFirst().orElseThrow();
		assertEquals("test:pipeline", gpu.getString("target"));
		assertEquals(42, gpu.getLong("size"));
		assertTrue(gpu.getDuration().toMillis() >= 4);
		assertTrue(events.stream().anyMatch(e -> e.getEventType().getName().equals("jdk.GCConfiguration")), "built-in events are recorded");
		for (String name : StutterLogs.SENSITIVE_EVENTS) {
			assertFalse(events.stream().anyMatch(e -> e.getEventType().getName().equals(name)), name);
		}
	}

	@Test
	void recordsFailedGpuCallsAndSkipsFastOnes() throws Exception {
		List<RecordedEvent> events = record(() -> {
			GpuProbe.time("fast", null, 0, () -> null);
			try {
				GpuProbe.time("failed", null, 0, () -> {
					sleep(5);
					throw new IllegalStateException("driver error");
				});
			} catch (IllegalStateException expected) {
				// must reach the game unchanged
			}
		});
		assertEquals(
			List.of("failed"),
			events.stream().filter(e -> e.getEventType().getName().equals("stutterlogs.GpuOperation")).map(e -> e.getString("operation")).toList()
		);
	}

	private static void sleep(long millis) {
		try {
			Thread.sleep(millis);
		} catch (InterruptedException e) {
			throw new IllegalStateException(e);
		}
	}
}
