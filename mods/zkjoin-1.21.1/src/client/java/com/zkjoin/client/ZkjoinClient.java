package com.zkjoin.client;

import com.zkjoin.Zkjoin;
import com.zkjoin.network.ZkjoinNetworking;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientLoginNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.network.PacketByteBuf;

import java.util.concurrent.CompletableFuture;

public class ZkjoinClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ClientLoginNetworking.registerGlobalReceiver(ZkjoinNetworking.CHANNEL, (client, handler, buf, callbacks) -> {
			String ticket = "";
			try {
				ticket = JoinTicketSender.readAndDelete();
			} catch (RuntimeException e) {
				Zkjoin.LOGGER.warn("Could not read join ticket file");
			}
			PacketByteBuf response = PacketByteBufs.create();
			response.writeString(ticket);
			return CompletableFuture.completedFuture(response);
		});
	}
}
