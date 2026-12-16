package com.zkjoin.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.zkjoin.Zkjoin;
import net.minecraft.client.MinecraftClient;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class JoinTicketSender {
	private static final String FILE_NAME = "zk-join-ticket.json";

	private JoinTicketSender() {
	}

	public static String readAndDelete() {
		MinecraftClient client = MinecraftClient.getInstance();
		if (client == null || client.runDirectory == null) {
			return "";
		}
		Path file = client.runDirectory.toPath().resolve(FILE_NAME);
		if (!Files.isRegularFile(file)) {
			return "";
		}

		byte[] bytes;
		try {
			bytes = Files.readAllBytes(file);
		} catch (IOException e) {
			Zkjoin.LOGGER.warn("Could not read join ticket file");
			return "";
		}
		try {
			Files.deleteIfExists(file);
		} catch (IOException e) {
			Zkjoin.LOGGER.warn("Could not delete join ticket file");
		}

		String ticket = parseTicket(bytes);
		if (ticket == null || ticket.isBlank()) {
			return "";
		}
		return ticket;
	}

	private static String parseTicket(byte[] bytes) {
		try {
			JsonElement root = JsonParser.parseString(new String(bytes, StandardCharsets.UTF_8));
			if (!root.isJsonObject()) {
				return null;
			}
			JsonObject object = root.getAsJsonObject();
			if (!object.has("ticket") || object.get("ticket").isJsonNull()) {
				return null;
			}
			return object.get("ticket").getAsString();
		} catch (Exception e) {
			return null;
		}
	}
}
