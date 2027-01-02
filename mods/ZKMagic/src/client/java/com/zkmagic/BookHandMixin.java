package com.zkmagic.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandRenderer.class)
abstract class BookHandMixin {
    @Shadow private ItemStack offHandItem;

    // Rune and pose updates replace the client stack. Keep the hand raised during the cast.
    @Inject(method="tick",at=@At("HEAD"))
    private void zk$refreshBook(CallbackInfo ci){
        var player=Minecraft.getInstance().player;
        if(player==null||offHandItem.isEmpty())return;
        var stack=player.getOffhandItem();
        if(stack==offHandItem||!stack.is(offHandItem.getItem()))return;
        var key=BuiltInRegistries.ITEM.getKey(stack.getItem());
        if(key.getNamespace().equals("zkmagic")&&key.getPath().endsWith("_book"))offHandItem=stack;
    }
}
