package villagermod.mixin;

import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.HeightLimitView;
import net.minecraft.world.poi.PointOfInterestSet;
import net.minecraft.world.poi.PointOfInterestStorage;
import net.minecraft.world.poi.PointOfInterestType;
import net.minecraft.world.storage.SerializingRegionBasedStorage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import villagermod.manager.WaxedJobSiteManager;

import java.util.Optional;
import java.util.function.Predicate;

@Mixin(PointOfInterestStorage.class)
public abstract class PointOfInterestStorageMixin extends SerializingRegionBasedStorage<PointOfInterestSet> {

    public PointOfInterestStorageMixin() {
        super(null, null, null, null, null, null);
    }

    @Inject(method = "add", at = @At("HEAD"), cancellable = true)
    private void villagervjp$preventAddingWaxedPoi(BlockPos pos, RegistryEntry<PointOfInterestType> type, CallbackInfo ci) {
        if (this.world instanceof ServerWorld sw && WaxedJobSiteManager.get(sw).isWaxed(pos)) {
            ci.cancel();
        }
    }

    @Inject(method = "getType", at = @At("HEAD"), cancellable = true)
    private void villagervjp$maskWaxedType(BlockPos pos, CallbackInfoReturnable<Optional<RegistryEntry<PointOfInterestType>>> cir) {
        if (this.world instanceof ServerWorld sw && WaxedJobSiteManager.get(sw).isWaxed(pos)) {
            cir.setReturnValue(Optional.empty());
        }
    }

    @Inject(method = "hasTypeAt", at = @At("HEAD"), cancellable = true)
    private void villagervjp$maskWaxedHasTypeAt(RegistryKey<PointOfInterestType> key, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (this.world instanceof ServerWorld sw && WaxedJobSiteManager.get(sw).isWaxed(pos)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "test", at = @At("HEAD"), cancellable = true)
    private void villagervjp$maskWaxedTest(BlockPos pos, Predicate<RegistryEntry<PointOfInterestType>> predicate, CallbackInfoReturnable<Boolean> cir) {
        if (this.world instanceof ServerWorld sw && WaxedJobSiteManager.get(sw).isWaxed(pos)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "getFreeTickets", at = @At("HEAD"), cancellable = true)
    private void villagervjp$maskWaxedFreeTickets(BlockPos pos, CallbackInfoReturnable<Integer> cir) {
        if (this.world instanceof ServerWorld sw && WaxedJobSiteManager.get(sw).isWaxed(pos)) {
            cir.setReturnValue(0);
        }
    }
}
