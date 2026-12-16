package com.zkstats;

import com.zkstats.collect.StatsCollector;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Zkstats implements ModInitializer {
	public static final String MOD_ID = "zkstats";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		ServerLifecycleEvents.SERVER_STARTED.register(StatsCollector::start);
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> StatsCollector.stop());
	}
}
