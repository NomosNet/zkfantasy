package com.zkjoin;

import com.zkjoin.config.ZkjoinConfig;
import com.zkjoin.freeze.JoinFreeze;
import com.zkjoin.gate.JoinGate;
import com.zkjoin.op.OpChallenge;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Zkjoin implements ModInitializer {
	public static final String MOD_ID = "zkjoin";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		ServerLifecycleEvents.SERVER_STARTING.register(server -> ZkjoinConfig.load());
		JoinFreeze.register();
		JoinGate.register();
		OpChallenge.register();
	}
}
