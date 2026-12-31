package com.zkmagic.mixin;
import com.zkmagic.WorldMagic;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DoorBlock.class)
abstract class DoorMixin {
    @Inject(method="setPlacedBy",at=@At("TAIL"))
    private void zk$place(Level level,BlockPos pos,BlockState state,LivingEntity owner,ItemStack item,CallbackInfo ci){
        if(level instanceof ServerLevel w)WorldMagic.place(w,pos,item,owner);
    }
}
