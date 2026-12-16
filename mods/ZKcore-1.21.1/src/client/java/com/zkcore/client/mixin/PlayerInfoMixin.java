package com.zkcore.client.mixin;

import com.mojang.authlib.GameProfile;
import com.zkcore.client.skin.ClientSkinManager;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerInfo.class)
public abstract class PlayerInfoMixin {
	@Shadow
	public abstract GameProfile getProfile();

	@Inject(method = "getSkin", at = @At("HEAD"), cancellable = true)
	private void zkcore$getSkin(CallbackInfoReturnable<PlayerSkin> cir) {
		PlayerSkin custom = ClientSkinManager.get(this.getProfile().getId());
		if (custom != null) {
			cir.setReturnValue(custom);
		}
	}
}
