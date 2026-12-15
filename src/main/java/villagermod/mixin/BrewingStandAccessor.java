package villagermod.mixin; // Đổi nếu package của ông tên khác

import net.minecraft.block.entity.BrewingStandBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(BrewingStandBlockEntity.class)
public interface BrewingStandAccessor {
    // Lấy thông số năng lượng
    @Accessor("fuel")
    int getFuel();

    // Sửa đổi thông số năng lượng
    @Accessor("fuel")
    void setFuel(int fuel);
}