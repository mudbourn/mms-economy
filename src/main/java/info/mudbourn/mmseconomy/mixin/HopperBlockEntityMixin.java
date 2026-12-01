package info.mudbourn.mmseconomy.mixin;

import info.mudbourn.mmseconomy.display.BoundDisplays;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Stops hoppers and hopper minecarts pulling items out of a locked shop display.
@Mixin(HopperBlockEntity.class)
public abstract class HopperBlockEntityMixin {

    @Inject(method = "canTakeItemFromContainer", at = @At("HEAD"), cancellable = true)
    private static void mmsEconomy$guardDisplays(
        Container target,
        Container source,
        ItemStack stack,
        int slot,
        Direction direction,
        CallbackInfoReturnable<Boolean> cir
    ) {
        if (source instanceof BlockEntity blockEntity
            && blockEntity.getLevel() instanceof ServerLevel level
            && BoundDisplays.get(level).isBound(level, blockEntity.getBlockPos())) {
            cir.setReturnValue(false);
        }
    }
}
