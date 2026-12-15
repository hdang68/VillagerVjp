package villagermod.mixin;

import net.minecraft.block.BlockState;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import villagermod.manager.WaxedJobSiteManager;

@Mixin(ServerWorld.class)
public abstract class ServerWorldMixin {

    @Inject(method = "onBlockChanged", at = @At("HEAD"))
    private void villagervjp$onBlockChanged(BlockPos pos, BlockState oldBlock, BlockState newBlock, CallbackInfo ci) {
        if (!oldBlock.isOf(newBlock.getBlock())) {
            ServerWorld world = (ServerWorld) (Object) this;
            WaxedJobSiteManager manager = WaxedJobSiteManager.get(world);
            if (manager.isWaxed(pos)) {
                if (newBlock.isAir() || !WaxedJobSiteManager.isJobSite(newBlock)) {
                    manager.removeWaxed(pos);
                }
            }
        }
    }
}
