package io.github.velcheor137.stutterlogs;

import java.util.Arrays;
import java.util.function.LongSupplier;
import java.util.function.Supplier;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.util.profiling.metrics.MetricCategory;

/**
 * Receives the sections of Minecraft's profiler and reports only the noticeable ones,
 * so the thousands of tiny ones cost no more than a clock read. One instance per thread.
 */
public final class ZoneRecorder implements ProfilerFiller {
	static final long THRESHOLD_NANOS = 200_000;

	interface Sink {
		void zone(String path, int depth, long nanos);
	}

	private final LongSupplier clock;
	private final Sink sink;
	/** String or Supplier: names are resolved only for reported sections. */
	private Object[] names = new Object[32];
	private long[] starts = new long[32];
	private int depth;

	public ZoneRecorder() {
		this(System::nanoTime, ZoneRecorder::commit);
	}

	ZoneRecorder(LongSupplier clock, Sink sink) {
		this.clock = clock;
		this.sink = sink;
	}

	private static void commit(String path, int depth, long nanos) {
		Events.Zone event = new Events.Zone();
		event.path = path;
		event.depth = depth;
		event.time = nanos;
		event.commit();
	}

	@Override
	public void startTick() {
		Arrays.fill(names, 0, depth, null);
		depth = 0;
	}

	@Override
	public void endTick() {
		startTick();
	}

	@Override
	public void push(String name) {
		begin(name);
	}

	@Override
	public void push(Supplier<String> name) {
		begin(name);
	}

	@Override
	public void pop() {
		if (depth == 0) {
			return; // unbalanced pop in some mod
		}
		long nanos = clock.getAsLong() - starts[depth - 1];
		if (nanos >= THRESHOLD_NANOS) {
			sink.zone(path(), depth, nanos);
		}
		names[--depth] = null;
	}

	@Override
	public void popPush(String name) {
		pop();
		begin(name);
	}

	@Override
	public void popPush(Supplier<String> name) {
		pop();
		begin(name);
	}

	@Override
	public void markForCharting(MetricCategory category) {
	}

	@Override
	public void incrementCounter(String name, int amount) {
	}

	@Override
	public void incrementCounter(Supplier<String> name, int amount) {
	}

	private void begin(Object name) {
		if (depth == names.length) {
			names = Arrays.copyOf(names, depth * 2);
			starts = Arrays.copyOf(starts, depth * 2);
		}
		names[depth] = name;
		starts[depth++] = clock.getAsLong();
	}

	private String path() {
		StringBuilder path = new StringBuilder();
		for (int i = 0; i < depth; i++) {
			if (names[i] instanceof Supplier<?> supplier) {
				names[i] = supplier.get();
			}
			if (i > 0) {
				path.append('/');
			}
			path.append(names[i]);
		}
		return path.toString();
	}
}
