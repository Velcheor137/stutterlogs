package io.github.velcheor137.stutterlogs;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.LockSupport;

/** Samples the stack of the render and server threads, but only while their frame or tick is stuck. */
public final class StallWatcher {
	public static final Slot RENDER = new Slot(30);
	public static final Slot SERVER = new Slot(50);

	private static final long SAMPLE_NANOS = TimeUnit.MILLISECONDS.toNanos(5);
	/** Long loading screens do not need 200 stacks per second. */
	private static final long LONG_STALL_NANOS = TimeUnit.SECONDS.toNanos(1);
	private static final long LONG_STALL_SAMPLE_NANOS = TimeUnit.MILLISECONDS.toNanos(100);
	private static final int MAX_STACK = 128;

	private StallWatcher() {
	}

	static void start() {
		Thread thread = new Thread(StallWatcher::run, "StutterLogs Watcher");
		thread.setDaemon(true);
		thread.setPriority(Thread.MAX_PRIORITY);
		thread.start();
	}

	private static void run() {
		while (true) {
			LockSupport.parkNanos(SAMPLE_NANOS);
			RENDER.sample();
			SERVER.sample();
		}
	}

	public static final class Slot {
		private final long thresholdNanos;
		private volatile Thread thread;
		/** 0 while idle. */
		private volatile long start;
		private long lastSample;

		private Slot(long thresholdMillis) {
			this.thresholdNanos = TimeUnit.MILLISECONDS.toNanos(thresholdMillis);
		}

		/** Returns the previous state for {@link #exit}: frames can be nested while a world loads. */
		public long enter() {
			long previous = start;
			thread = Thread.currentThread();
			start = System.nanoTime();
			return previous;
		}

		public void exit(long previous) {
			start = previous;
		}

		private void sample() {
			long startedAt = start;
			long now = System.nanoTime();
			long elapsed = now - startedAt;
			if (startedAt == 0 || elapsed < thresholdNanos || elapsed > LONG_STALL_NANOS && now - lastSample < LONG_STALL_SAMPLE_NANOS) {
				return;
			}
			lastSample = now;
			Thread target = thread;
			StackTraceElement[] stack = target.getStackTrace();
			if (start != startedAt) {
				return; // finished meanwhile, the stack belongs to something else
			}
			Events.StallSample event = new Events.StallSample();
			event.thread = target.getName();
			event.state = target.getState().name();
			event.elapsed = elapsed;
			event.stack = format(stack);
			event.commit();
		}
	}

	static String format(StackTraceElement[] stack) {
		StringBuilder text = new StringBuilder();
		for (int i = 0; i < Math.min(stack.length, MAX_STACK); i++) {
			StackTraceElement frame = stack[i];
			text.append(frame.getClassName()).append('.').append(frame.getMethodName()).append(':').append(frame.getLineNumber()).append('\n');
		}
		return text.toString();
	}
}
