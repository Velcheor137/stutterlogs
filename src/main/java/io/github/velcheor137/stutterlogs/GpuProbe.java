package io.github.velcheor137.stutterlogs;

import java.util.function.Supplier;

/** Times calls into the graphics driver that can block the render thread. */
public final class GpuProbe {
	private GpuProbe() {
	}

	public static <T> T time(String operation, Object target, long size, Supplier<T> call) {
		Events.GpuOperation event = new Events.GpuOperation();
		event.begin();
		try {
			return call.get();
		} finally {
			event.end();
			if (event.shouldCommit()) {
				event.operation = operation;
				event.target = String.valueOf(target);
				event.size = size;
				event.commit();
			}
		}
	}
}
