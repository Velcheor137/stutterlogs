package io.github.velcheor137.stutterlogs;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class SessionInfoTest {
	@Test
	void keepsOnlyTuningArgs() {
		assertEquals(
			List.of("-Xmx4G", "-XX:+UseZGC"),
			SessionInfo.tuningArgs(List.of("-Xmx4G", "-Dlauncher.token=secret", "-XX:+UseZGC", "-javaagent:agent.jar=secret"))
		);
	}

	@Test
	void dropsPersonalAndMalformedOptions() {
		assertEquals(
			List.of("renderDistance:12", "resourcePacks:[\"vanilla\"]"),
			SessionInfo.graphicsOptions(List.of(
				"renderDistance:12", "lastServer:my.server.example", "key_key.jump:key.keyboard.space",
				"soundCategory_master:1.0", "soundDevice:\"Headphones\"", "resourcePacks:[\"vanilla\"]", "broken line", ""
			))
		);
	}
}
