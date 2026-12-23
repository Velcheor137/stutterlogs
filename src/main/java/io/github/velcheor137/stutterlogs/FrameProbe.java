package io.github.velcheor137.stutterlogs;

import com.sun.management.ThreadMXBean;
import java.lang.management.ManagementFactory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

/** State of the current frame. Render thread only. */
public final class FrameProbe {
	private static final ThreadMXBean THREADS = (ThreadMXBean) ManagementFactory.getThreadMXBean();

	/** Hooks add their times here; never null, because buffers can be swapped before the first frame. */
	public static Events.Frame current = new Events.Frame();
	public static long lastGpuTime;
	private static long frames;

	private FrameProbe() {
	}

	public static void run(Runnable frame) {
		Events.Frame outer = current;
		Events.Frame event = new Events.Frame();
		current = event;
		long watch = StallWatcher.RENDER.enter();
		long cpu = THREADS.getCurrentThreadCpuTime();
		long allocated = THREADS.getCurrentThreadAllocatedBytes();
		event.begin();
		try {
			frame.run();
		} finally {
			event.end();
			StallWatcher.RENDER.exit(watch);
			current = outer;
			event.frame = frames++;
			event.gpuTime = lastGpuTime;
			event.cpuTime = THREADS.getCurrentThreadCpuTime() - cpu;
			event.allocated = THREADS.getCurrentThreadAllocatedBytes() - allocated;
			event.heapUsed = Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory();
			event.commit();
		}
	}

	public static void tick(Minecraft minecraft, Runnable tick) {
		Events.ClientTick event = new Events.ClientTick();
		long start = System.nanoTime();
		event.begin();
		tick.run();
		event.end();
		current.tickTime += System.nanoTime() - start;

		event.screen = minecraft.screen == null ? null : minecraft.screen.getClass().getName();
		event.paused = minecraft.isPaused();
		event.fps = minecraft.getFps();
		LocalPlayer player = minecraft.player;
		if (player != null && minecraft.level != null) {
			Vec3 velocity = player.getDeltaMovement();
			event.x = player.getX();
			event.y = player.getY();
			event.z = player.getZ();
			event.velocityX = velocity.x;
			event.velocityY = velocity.y;
			event.velocityZ = velocity.z;
			event.yaw = player.getYRot();
			event.pitch = player.getXRot();
			event.dimension = minecraft.level.dimension().identifier().toString();
			event.entities = minecraft.level.getEntityCount();
			event.particles = Integer.parseInt(minecraft.particleEngine.countParticles());
			event.loadedChunks = minecraft.level.getChunkSource().getLoadedChunksCount();
			event.sections = minecraft.levelRenderer.getSectionStatistics();
			PlayerInfo info = player.connection.getPlayerInfo(player.getUUID());
			event.ping = info == null ? -1 : info.getLatency();
		}
		event.commit();
	}

	public static void change(String kind, Object value) {
		Events.Change event = new Events.Change();
		event.kind = kind;
		event.value = value == null ? null : value.getClass().getName();
		event.commit();
	}
}
