package io.github.velcheor137.stutterlogs;

import jdk.jfr.Category;
import jdk.jfr.DataAmount;
import jdk.jfr.Event;
import jdk.jfr.Name;
import jdk.jfr.Period;
import jdk.jfr.StackTrace;
import jdk.jfr.Threshold;
import jdk.jfr.Timespan;

/** Everything the mod adds to the recording. Times without a unit suffix are nanoseconds. */
public final class Events {
	private Events() {
	}

	@Name("stutterlogs.Frame")
	@Category("StutterLogs")
	@StackTrace(false)
	public static final class Frame extends Event {
		public long frame;
		@Timespan public long tickTime;
		@Timespan public long renderTime;
		/** glfwSwapBuffers: waiting for vsync, the driver or the GPU. */
		@Timespan public long swapTime;
		@Timespan public long pollEventsTime;
		/** Deliberate sleep of the FPS limiter. */
		@Timespan public long limiterTime;
		/** Latest finished GPU measurement; lags a few frames behind. */
		@Timespan public long gpuTime;
		/** CPU time of the render thread; on Windows its resolution is about 15 ms. */
		@Timespan public long cpuTime;
		@DataAmount public long allocated;
		@DataAmount public long heapUsed;
	}

	@Name("stutterlogs.ClientTick")
	@Category("StutterLogs")
	@StackTrace(false)
	public static final class ClientTick extends Event {
		public double x;
		public double y;
		public double z;
		public double velocityX;
		public double velocityY;
		public double velocityZ;
		public float yaw;
		public float pitch;
		public String dimension;
		public String screen;
		public boolean paused;
		public int fps;
		public int entities;
		public int particles;
		public int loadedChunks;
		public String sections;
		public int ping;
	}

	@Name("stutterlogs.ServerTick")
	@Category("StutterLogs")
	@StackTrace(false)
	public static final class ServerTick extends Event {
		public int tick;
		public int players;
		public int loadedChunks;
	}

	/** A finished section of Minecraft's own profiler; it started `time` before the event's timestamp. */
	@Name("stutterlogs.Zone")
	@Category("StutterLogs")
	@StackTrace(false)
	public static final class Zone extends Event {
		public String path;
		public int depth;
		@Timespan public long time;
	}

	@Name("stutterlogs.Task")
	@Category("StutterLogs")
	@StackTrace(false)
	@Threshold("100 us")
	public static final class Task extends Event {
		public String loop;
		public String task;
	}

	@Name("stutterlogs.PacketHandled")
	@Category("StutterLogs")
	@StackTrace(false)
	@Threshold("50 us")
	public static final class PacketHandled extends Event {
		public String packet;
	}

	@Name("stutterlogs.GpuOperation")
	@Category("StutterLogs")
	@Threshold("100 us")
	public static final class GpuOperation extends Event {
		public String operation;
		public String target;
		@DataAmount public long size;
	}

	@Name("stutterlogs.SectionCompile")
	@Category("StutterLogs")
	@StackTrace(false)
	public static final class SectionCompile extends Event {
		public int x;
		public int y;
		public int z;
	}

	@Name("stutterlogs.ClientChunk")
	@Category("StutterLogs")
	@StackTrace(false)
	public static final class ClientChunk extends Event {
		public int x;
		public int z;
		public boolean loaded;
	}

	@Name("stutterlogs.ResourceReload")
	@Category("StutterLogs")
	public static final class ResourceReload extends Event {
	}

	/** Rare state changes: opened screens, joined and left worlds. */
	@Name("stutterlogs.Change")
	@Category("StutterLogs")
	public static final class Change extends Event {
		public String kind;
		public String value;
	}

	/** Stack of a thread taken while its frame or tick is already taking too long. */
	@Name("stutterlogs.StallSample")
	@Category("StutterLogs")
	@StackTrace(false)
	public static final class StallSample extends Event {
		public String thread;
		public String state;
		@Timespan public long elapsed;
		public String stack;
	}

	/** Written at both ends of every chunk: survives dropping old chunks and includes what was learned meanwhile. */
	@Name("stutterlogs.Info")
	@Category("StutterLogs")
	@StackTrace(false)
	@Period("everyChunk")
	public static final class Info extends Event {
		public String category;
		public String key;
		public String value;
	}
}
