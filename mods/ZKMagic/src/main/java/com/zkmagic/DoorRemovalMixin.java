package com.zkmagic.mixin;
import com.zkmagic.WorldMagic;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BlockBehaviour.class)
abstract class DoorRemovalMixin {
    @Inject(method="onRemove",at=@At("HEAD"))
    private void zk$remove(BlockState before,Level level,BlockPos pos,BlockState after,boolean moved,CallbackInfo ci){
        if(before.getBlock() instanceof DoorBlock&&!after.is(before.getBlock())&&level instanceof ServerLevel w)
            WorldMagic.remove(w,pos);
    }
}
