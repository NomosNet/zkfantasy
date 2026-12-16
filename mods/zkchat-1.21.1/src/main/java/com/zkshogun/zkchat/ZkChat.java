package com.zkshogun.zkchat;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

import com.zkshogun.zkchat.chat.ChatGate;
import com.zkshogun.zkchat.filter.BadWords;
import com.zkshogun.zkchat.filter.ProfanityFilter;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.fabricmc.loader.api.FabricLoader;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ZkChat implements ModInitializer {
	public static final String MOD_ID = "zkchat";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		reloadWords();
		ServerLifecycleEvents.SERVER_STARTING.register(server -> reloadWords());
		ServerMessageEvents.ALLOW_CHAT_MESSAGE.register(ChatGate::allow);
		LOGGER.info("Local chat radius 100, global prefix !");
	}

	private static void reloadWords() {
		Path config = FabricLoader.getInstance().getConfigDir().resolve("zkchat").resolve("badwords.txt");
		try (InputStream bundled = ZkChat.class.getResourceAsStream("/data/zkchat/badwords.txt");
			 InputStream extra = Files.isRegularFile(config) ? Files.newInputStream(config) : null) {
			if (bundled == null) {
				LOGGER.warn("Bundled profanity list is missing");
			}
			ProfanityFilter loaded = ProfanityFilter.load(bundled, extra);
			BadWords.replace(loaded);
			LOGGER.info("Profanity stems loaded: {}", loaded.size());
		} catch (IOException e) {
			LOGGER.warn("Could not read profanity lists from {}", config);
		}
	}
}
